package com.navi.akkaload.service.error;

import akka.actor.AbstractActor;
import akka.actor.ActorRef;
import akka.actor.Props;
import akka.actor.Terminated;
import com.google.common.collect.Sets;
import com.navi.akkaload.config.SpringContextHolder;
import com.navi.akkaload.history.ReadMessageService;
import com.navi.akkaload.model.MsgResponse;
import com.navi.akkaload.service.QueueGroupDTO;
import com.navi.akkaload.table.TableConfig;
import com.navi.akkaload.util.DBUtil;
import com.navi.akkaload.util.TableConfigUtil;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.GetResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.dom4j.Document;
import org.dom4j.DocumentHelper;
import org.dom4j.Element;
import org.springframework.amqp.rabbit.connection.Connection;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import static com.navi.akkaload.define.CommDefine.*;

/**
 * @Author: TanLiang
 * @Description:
 * @Date: Created in 10:37 2018-10-23
 */
@Slf4j
public class ErrorQueueHandle extends AbstractActor {

    DBUtil dbUtil = SpringContextHolder.getBean(DBUtil.class);
    ReadMessageService mqConfigUtil = SpringContextHolder.getBean(ReadMessageService.class);
    TableConfigUtil tableConfigUtil = SpringContextHolder.getBean(TableConfigUtil.class);
    ConnectionFactory connectionFactory = SpringContextHolder.getBean(ConnectionFactory.class);

    private final Map<String, ActorRef> deviceIdToActor = new HashMap<>();
    private final Map<ActorRef, String> actorToDeviceId = new HashMap<>();
    private final Map<String, Boolean> actorOk = new HashMap<>();


    private Connection connection = null;
    private Channel channel = null;
    private String queueName = null;

    public ErrorQueueHandle(String queueName) {
        this.queueName = queueName;
    }

    @Override
    public void preStart() throws Exception {
        connection = connectionFactory.createConnection();
        channel = connection.createChannel(false);
        channel.exchangeDeclare(mqConfigUtil.getExchange(), "topic", true);
        channel.queueDeclare(queueName,true,false,false,null);
        channel.queueBind(queueName,mqConfigUtil.getExchange(),queueName);
        channel.basicQos(1);
    }

    public static Props props(String queueName) {
        return Props.create(ErrorQueueHandle.class,queueName);
    }

    @Override
    public Receive createReceive() {
        return receiveBuilder()
                .match(Terminated.class,this::onTerminated)
                .match(QueueGroupDTO.class, this::dealQueue)
                .match(MsgResponse.class,this::ackQueueOk)
                .build();
    }

    private void ackQueueOk(MsgResponse msgResponse) {
        String actorName = msgResponse.getActorName();
        actorOk.put(actorName,true);

    }

    private void onTerminated(Terminated t) {
        ActorRef deviceActor = t.getActor();
        String queueId = actorToDeviceId.get(deviceActor);
        log.info("Device actor for {} has been terminated", queueId);
        actorToDeviceId.remove(deviceActor);
        deviceIdToActor.remove(queueId);
    }


    private void dealQueue(QueueGroupDTO queueGroupDTO) {
        String exchange = mqConfigUtil.getExchange();
        String errordie = mqConfigUtil.getErrordie();
        String queueName = queueGroupDTO.getQueueName();
        int loadCnt = queueGroupDTO.getLoadCnt();
        String tableName = null;
        String tempMsg= null;
        //存储重复的所有消息
        Map<GetResponse, List<Element>> mqAckMessageElem = new ConcurrentHashMap<>();
        try {
            for (int i = 0; i < loadCnt; i++) {
                final GetResponse getResponse = channel.basicGet(queueName, false);
                if (getResponse != null) {
                    String message = new String(getResponse.getBody(), "utf-8");
                    tempMsg = message;
                    List<Element> messageList = null;
                    try {
                        Document doc = DocumentHelper.parseText(message);
                        Element root = doc.getRootElement();
                        messageList = root.elements(XML_NODE_TABLE);
                        tableName = messageList.get(0).elementText(dbUtil.lineToHump(XML_NODE_OPE_TBL_NAME));
                    } catch (Exception e) {
                        log.error("捞取数据时解析失败:{}",e.getMessage());
                        channel.basicPublish(exchange, errordie, null, message.getBytes());
                        channel.basicAck(getResponse.getEnvelope().getDeliveryTag(),false);
                        continue;
                    }
                    TableConfig tableConfig = tableConfigUtil.getConfig(tableName);
                    if (4 == tableConfig.getTransactionMode()) {
                        log.error("未找到相关配置:{}",tableName);
                        channel.basicPublish(exchange, errordie, null, message.getBytes());
                        channel.basicAck(getResponse.getEnvelope().getDeliveryTag(),false);
                        continue;
                    }
                    //存储总消息
                    mqAckMessageElem.put(getResponse, messageList);
                } else {
                    if (mqAckMessageElem.size() > 0) {
                        break;
                    }
                    Thread.sleep(2000);
                }
            }

            if (mqAckMessageElem.size() <= 0) {
                throw new RuntimeException("当前队列为空");
            }
            TableConfig tableConfig = tableConfigUtil.getConfig(tableName);
            String hisTableName = tableConfig.getHisTableName();
            if (StringUtils.isNotBlank(hisTableName)) {
                hisTableName = hisTableName.split("\\.")[1];
            }
            final String errorQueueActorName = "error-table-"+ tableName+"&"+hisTableName;
            if (!actorOk.getOrDefault(errorQueueActorName,true)) {
                // 如果当前的actor还没有完成任务，则放弃消息
                channel.basicPublish(exchange, queueName, null, tempMsg.getBytes());
                channel.basicAck(mqAckMessageElem.keySet().toArray(new GetResponse[]{})[0].getEnvelope().getDeliveryTag(),false);
                throw new RuntimeException("当前actor上个任务还未完成");
            }
            ActorRef deviceActor = deviceIdToActor.get(errorQueueActorName);
            if (deviceActor != null) {
                actorOk.put(errorQueueActorName,false);
                deviceActor.tell(new ErrorMessageDTO(connection,channel,mqAckMessageElem), self());
            } else {
                deviceActor = getContext().actorOf(ErrorQueueSonHandle.props(tableName,hisTableName,queueName), errorQueueActorName);
                //#device-group-register
                getContext().watch(deviceActor);
                actorToDeviceId.put(deviceActor, errorQueueActorName);
                //#device-group-register
                deviceIdToActor.put(errorQueueActorName, deviceActor);
                actorOk.put(errorQueueActorName,false);
                deviceActor.tell(new ErrorMessageDTO(connection,channel,mqAckMessageElem), self());
            }
        } catch (RuntimeException e) {

        } catch (Exception e) {
            log.error("捞取消息失败",e);
        }
        sender().tell(new MsgResponse(ERROR_TYPE,null,queueName),self());

    }
}
