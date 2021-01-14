package com.navi.akkaload.service.his;

import akka.actor.AbstractActor;
import akka.actor.Props;
import com.navi.akkaload.exception.LoadMainException;
import com.navi.akkaload.model.MsgResponse;
import com.navi.akkaload.util.LoadHisUtil;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.GetResponse;
import com.navi.akkaload.config.SpringContextHolder;
import com.navi.akkaload.history.LoadMainService;
import com.navi.akkaload.service.AkkaMessageDTO;
import com.navi.akkaload.table.Column;
import com.navi.akkaload.table.Table;
import com.navi.akkaload.table.TableConfig;
import com.navi.akkaload.util.DBUtil;
import com.navi.akkaload.util.TableConfigUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.dom4j.Element;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

import static com.navi.akkaload.define.CommDefine.HIS_TYPE;
import static com.navi.akkaload.define.CommDefine.PPT_TYPE;

/**
 * @Author: TanLiang
 * @Description:
 * @Date: Created in 09:34 2018-10-24
 */
@Slf4j
public class HisQueueSonHandle extends AbstractActor {



    private final String tableName;
    private final String queueName;
    private PreparedStatement pstmt = null;
    private Connection conn = null;
    private TableConfigUtil tableConfigUtil = SpringContextHolder.getBean(TableConfigUtil.class);
    private LoadHisUtil loadHisUtil = SpringContextHolder.getBean(LoadHisUtil.class);
    private DataSource dataSource = SpringContextHolder.getBean(DataSource.class);
    private DBUtil dBUtil = SpringContextHolder.getBean(DBUtil.class);


    public HisQueueSonHandle(String tableName,String queueName) {
        this.tableName = tableName;
        this.queueName = queueName;

    }

    public static Props props(String tableName, String queueName) {
        return Props.create(HisQueueSonHandle.class, tableName,queueName);
    }

    @Override
    public void preStart() throws Exception {
//        initDb();

    }

    private void initDb() throws SQLException, LoadMainException {
        conn = dataSource.getConnection();
        TableConfig tableConfig = tableConfigUtil.getConfig(this.tableName);
        if (StringUtils.isNotBlank(tableConfig.getHisTableName())) {
            final Table table = dBUtil.getColumn(tableConfig.getHisTableName(),conn);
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
            // log.info(sql.toString());
            log.info("我是{}初始化了jdbc",getSelf());


            pstmt = conn.prepareStatement(sql.toString());
        }
    }

    @Override
    public Receive createReceive() {
        return receiveBuilder()
                .match(HisMessageDTO.class, this::dealQueue)
                .build();
    }

    private void dealQueue(HisMessageDTO hisMessageDTO) {
        Channel channel = hisMessageDTO.getChannel();
        Map<GetResponse, List<Element>> mqAckMessageElem = hisMessageDTO.getMqAckMessageElem();
        try {
            initDb();
            //获取主键 排除主键相同时间旧的
            TableConfig tableConfig = tableConfigUtil.getConfig(this.tableName);
            //获取模式
            int transactionMode = tableConfig.getTransactionMode();
            AkkaMessageDTO akkaMessageDTO = new AkkaMessageDTO(mqAckMessageElem, conn, channel);
            LoadMainService loadMainService = SpringContextHolder.getBean(LoadMainService.class);
            loadMainService.SubMainProc2(akkaMessageDTO, transactionMode, tableConfig, null, null, this.pstmt);
        } catch (Exception e) {
            // 若此处捕捉到异常则表示属于不受控范围内，直接将这笔消息消费到error即可
            for (Map.Entry<GetResponse, List<Element>> entry : mqAckMessageElem.entrySet()) {
                GetResponse getResponse = entry.getKey();
                List<Element> elementList = entry.getValue();
                loadHisUtil.send2ErrorQ(channel,elementList,null,getResponse);
            }
            log.error("调用submainproc2失败",e);
        } finally {
            if (pstmt != null) {
                try {
                    pstmt.close();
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
        sender().tell(new MsgResponse(HIS_TYPE,"his-table-"+this.tableName,this.queueName),getSelf());

    }

}
