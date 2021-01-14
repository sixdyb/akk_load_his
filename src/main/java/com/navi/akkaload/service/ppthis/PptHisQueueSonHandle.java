package com.navi.akkaload.service.ppthis;

import akka.actor.AbstractActor;
import akka.actor.Props;
import com.navi.akkaload.config.SpringContextHolder;
import com.navi.akkaload.exception.LoadMainException;
import com.navi.akkaload.history.LoadMainService;
import com.navi.akkaload.model.MsgResponse;
import com.navi.akkaload.service.AkkaMessageDTO;
import com.navi.akkaload.table.Column;
import com.navi.akkaload.table.Table;
import com.navi.akkaload.table.TableConfig;
import com.navi.akkaload.util.DBUtil;
import com.navi.akkaload.util.LoadHisUtil;
import com.navi.akkaload.util.TableConfigUtil;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.GetResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.dom4j.Element;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

import static com.navi.akkaload.define.CommDefine.PPTHIS_TYPE;

/**
 * @Author: TanLiang
 * @Description:
 * @Date: Created in 10:37 2018-10-23
 */
@Slf4j
public class PptHisQueueSonHandle extends AbstractActor {

    private final String pptTableName;
    private final String hisTableName;
    private final String queueName;
    private PreparedStatement pptInsertPstmt = null;
    private PreparedStatement pptUpdatePstmt = null;
    private PreparedStatement hisInsertPstmt = null;
    private Connection conn = null;

    private TableConfigUtil tableConfigUtil = SpringContextHolder.getBean(TableConfigUtil.class);
    private LoadHisUtil loadHisUtil = SpringContextHolder.getBean(LoadHisUtil.class);
    private DataSource dataSource = SpringContextHolder.getBean(DataSource.class);
    private DBUtil dBUtil = SpringContextHolder.getBean(DBUtil.class);



    public PptHisQueueSonHandle(String pptTableName, String hisTableName, String queueName) {
        this.pptTableName = pptTableName;
        this.hisTableName = hisTableName;
        this.queueName = queueName;

    }

    public static Props props(String tableName, String hisTableName, String queueName) {
        return Props.create(PptHisQueueSonHandle.class, tableName, hisTableName, queueName);
    }

    @Override
    public void preStart() throws Exception {
//        initDB();
    }

    private void initDB() throws SQLException, LoadMainException {
        conn = dataSource.getConnection();
        TableConfig tableConfig = tableConfigUtil.getConfig(this.pptTableName);
        if (!StringUtils.equalsIgnoreCase(tableConfig.getPptTableName(), "null")) {
            final Table table = dBUtil.getColumn(tableConfig.getPptTableName(), conn);
            StringBuilder sql = new StringBuilder();
            StringBuilder sb1 = new StringBuilder();
            StringBuilder sb2 = new StringBuilder();
            List<Column> columns = table.getColumnList();
            sql.append("insert into ");
            sql.append(table.getSchema());
            sql.append(".");
            sql.append(table.getTableName());
            for (int i = 0; i < columns.size(); i++) {
                Column column = columns.get(i);
                sb1.append(column.getColumnName()).append(",");
                sb2.append("?,");
            }
            sb1.deleteCharAt(sb1.length() - 1);
            sb2.deleteCharAt(sb2.length() - 1);
            sql.append(" (");
            sql.append(sb1);
            sql.append(") values (");
            sql.append(sb2);
            sql.append(")");


            StringBuilder sqlUpdate = new StringBuilder();
            String _and = " and ";
            List<Column> keyList = table.getKeyColumnList();
            sqlUpdate.append("update ");
            sqlUpdate.append(table.getSchema());
            sqlUpdate.append(".");
            sqlUpdate.append(table.getTableName());
            sqlUpdate.append(" set ");
            for (int i = 0; i < columns.size(); i++) {
                Column column = columns.get(i);
                sqlUpdate.append(column.getColumnName());
                sqlUpdate.append("=?,");
            }
            sqlUpdate.deleteCharAt(sqlUpdate.length() - 1);
            if (keyList != null && keyList.size() > 0) {
                sqlUpdate.append(" where ");
            }

            for (int i = 0; i < keyList.size(); i++) {
                Column column = keyList.get(i);
                sqlUpdate.append(column.getColumnName());
                sqlUpdate.append("=?");
                if (i != keyList.size() - 1) {
                    sqlUpdate.append(_and);
                }

            }
            pptUpdatePstmt = conn.prepareStatement(sqlUpdate.toString());
            pptInsertPstmt = conn.prepareStatement(sql.toString());

        }

        if (!StringUtils.equalsIgnoreCase(this.hisTableName, "null")) {
            TableConfig hisTableConfig = tableConfigUtil.getConfig(this.hisTableName);
            final Table hisTable = dBUtil.getColumn(hisTableConfig.getHisTableName(), conn);
            StringBuilder hissql = new StringBuilder();
            StringBuilder hissb1 = new StringBuilder();
            StringBuilder hissb2 = new StringBuilder();
            List<Column> hiscolumns = hisTable.getColumnList();
            hissql.append("insert into ");
            hissql.append(hisTable.getSchema());
            hissql.append(".");
            hissql.append(hisTable.getTableName());
            for (int i = 0; i < hiscolumns.size(); i++) {
                Column column = hiscolumns.get(i);
                hissb1.append(column.getColumnName()).append(",");
                hissb2.append("?,");
            }
            hissb1.deleteCharAt(hissb1.length() - 1);
            hissb2.deleteCharAt(hissb2.length() - 1);
            hissql.append(" (");
            hissql.append(hissb1);
            hissql.append(") values (");
            hissql.append(hissb2);
            hissql.append(")");
            hisInsertPstmt = conn.prepareStatement(hissql.toString());
        }

        log.info("我是{}初始化了jdbc", getSelf());
    }

    @Override
    public Receive createReceive() {
        return receiveBuilder()
                .match(PptHisMessageDTO.class, this::dealQueue)
                .build();

    }

    private void dealQueue(PptHisMessageDTO pptHisMessageDTO) {



        Channel channel = pptHisMessageDTO.getChannel();
        //存储重复的所有消息
        Map<GetResponse, List<Element>> mqAckMessageElem = pptHisMessageDTO.getMqAckMessageElem();
        try {
            initDB();
            //获取主键 排除主键相同时间旧的
            TableConfig tableConfig = tableConfigUtil.getConfig(this.pptTableName);
            //获取模式
            int transactionMode = tableConfig.getTransactionMode();
            AkkaMessageDTO akkaMessageDTO = new AkkaMessageDTO(mqAckMessageElem, conn, channel);
            LoadMainService loadMainService = SpringContextHolder.getBean(LoadMainService.class);
            loadMainService.SubMainProc2(akkaMessageDTO, transactionMode, tableConfig, this.pptInsertPstmt, this.pptUpdatePstmt, this.hisInsertPstmt);
        } catch (Exception e) {
            // 若此处捕捉到异常则表示属于不受控范围内，直接将这笔消息消费到error即可
            for (Map.Entry<GetResponse, List<Element>> entry : mqAckMessageElem.entrySet()) {
                GetResponse getResponse = entry.getKey();
                List<Element> elementList = entry.getValue();
                loadHisUtil.send2ErrorQ(channel,elementList,null,getResponse);
            }
            log.error("调用submainproc2失败",e);
        } finally {
            if (pptInsertPstmt != null) {
                try {
                    pptInsertPstmt.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
            if (pptUpdatePstmt != null) {
                try {
                    pptUpdatePstmt.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
            if (hisInsertPstmt != null) {
                try {
                    hisInsertPstmt.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
            if (conn != null) {
                try {
                    conn.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
        }
        sender().tell(new MsgResponse(PPTHIS_TYPE,"ppthis-table-"+this.pptTableName+"&"+this.hisTableName,this.queueName),getSelf());
    }


}
