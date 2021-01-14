package com.navi.akkaload.service.unqtime;

import akka.actor.AbstractActor;
import akka.actor.Props;
import com.navi.akkaload.exception.LoadMainException;
import com.navi.akkaload.model.MsgResponse;
import com.navi.akkaload.util.LoadHisUtil;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.GetResponse;
import com.navi.akkaload.config.SpringContextHolder;
import com.navi.akkaload.history.LoadMainForUnqService;
import com.navi.akkaload.service.AkkaMessageDTO;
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

import static com.navi.akkaload.define.CommDefine.PPTHIS_TYPE;
import static com.navi.akkaload.define.CommDefine.UNQTIME_TYPE;

/**
 * @Author: TanLiang
 * @Description:
 * @Date: Created in 13:58 2018-11-08
 */
@Slf4j
public class UnqTimeQueueSonHandle extends AbstractActor {

    TableConfigUtil tableConfigUtil = SpringContextHolder.getBean(TableConfigUtil.class);
    LoadMainForUnqService loadMainForUnqService = SpringContextHolder.getBean(LoadMainForUnqService.class);
    LoadHisUtil loadHisUtil = SpringContextHolder.getBean(LoadHisUtil.class);
    DataSource dataSource = SpringContextHolder.getBean(DataSource.class);
    DBUtil dBUtil = SpringContextHolder.getBean(DBUtil.class);

    private final String queueName;
    private final String tableName;
    private PreparedStatement updatePstmt = null;
    private Connection conn = null;

    public UnqTimeQueueSonHandle(String tableName, String queueName) {
        this.tableName = tableName;
        this.queueName = queueName;
    }

    public static Props props(String tableName, String queueName) {
        return Props.create(UnqTimeQueueSonHandle.class, tableName,queueName);
    }

    @Override
    public void preStart() throws Exception {
//        initDB();

    }

    private void initDB() throws SQLException, LoadMainException {
        conn = dataSource.getConnection();
        TableConfig tableConfig = tableConfigUtil.getConfig(this.tableName);
        String tableName = null;
        if (this.tableName.startsWith("HIS")) {
            tableName = tableConfig.getHisTableName();
        } else {
            tableName = tableConfig.getPptTableName();
        }
        if (StringUtils.isNotBlank(tableName)) {
            final Table table = dBUtil.getColumn(tableName,conn);
            StringBuilder sqlUpdate = new StringBuilder();
            sqlUpdate.append("update ");
            sqlUpdate.append(table.getSchema());
            sqlUpdate.append(".");
            sqlUpdate.append(table.getTableName());
            sqlUpdate.append(" set ");
            sqlUpdate.append("END_TIME_D");
            sqlUpdate.append("=?");
            sqlUpdate.append(" where ");
            sqlUpdate.append("UNQ_SEQ_ID");
            sqlUpdate.append("=?");
            updatePstmt = conn.prepareStatement(sqlUpdate.toString());
        }

        log.info("我是{}初始化了jdbc",getSelf());
    }

    @Override
    public Receive createReceive() {
        return receiveBuilder()
                .match(UnqTimeMessageDTO.class, this::dealQueue)
                .build();
    }

    private void dealQueue(UnqTimeMessageDTO unqTimeMessageDTO) {

        String queueName = unqTimeMessageDTO.getQueueName();
        Channel channel = unqTimeMessageDTO.getChannel();
        Map<GetResponse, List<Element>> mqAckMessageElem = unqTimeMessageDTO.getMqAckMessageElem();

        try {
            initDB();
            TableConfig tableConfig = tableConfigUtil.getConfig(this.tableName);
            AkkaMessageDTO akkaMessageDTO = new AkkaMessageDTO(mqAckMessageElem,conn,channel);
            loadMainForUnqService.subMainProc(akkaMessageDTO,tableConfig,updatePstmt,queueName);
        } catch (Exception e) {
            // 特殊处理逻辑 若此处捕捉到异常则表示属于不受控范围内，直接将这笔消息消费到当前Q即可
            for (Map.Entry<GetResponse, List<Element>> entry : mqAckMessageElem.entrySet()) {
                GetResponse getResponse = entry.getKey();
                List<Element> elementList = entry.getValue();
                loadHisUtil.send2CurrentQ(channel,elementList,null,getResponse,queueName);
            }
            log.error("调用loadMainForUnqService失败",e);
        } finally {
            if (updatePstmt != null) {
                try {
                    updatePstmt.close();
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
        sender().tell(new MsgResponse(UNQTIME_TYPE,"unqtime-table-"+ this.tableName,this.queueName),getSelf());

        //log.info("{}正在处理,NAME:{}",getSelf(),this.tableName);


    }


}
