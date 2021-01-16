package com.navi.akkaload.service.ppthis;

import akka.actor.AbstractActor;
import akka.actor.ActorRef;
import akka.actor.Props;
import akka.actor.Terminated;
import com.navi.akkaload.config.SpringContextHolder;
import com.navi.akkaload.history.ReadMessageService;
import com.navi.akkaload.model.MsgResponse;
import com.navi.akkaload.service.QueueGroupDTO;
import com.navi.akkaload.table.TableConfig;
import com.navi.akkaload.util.DBUtil;
import com.navi.akkaload.util.Json2XmlStrUtil;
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

import static com.navi.akkaload.define.CommDefine.*;

/**
 * @Author: TanLiang
 * @Description:
 * @Date: Created in 10:37 2018-10-23
 */
@Slf4j
public class PptHisQueueHandle extends AbstractActor {

    DBUtil dbUtil = SpringContextHolder.getBean(DBUtil.class);
    ReadMessageService mqConfigUtil = SpringContextHolder.getBean(ReadMessageService.class);
    TableConfigUtil tableConfigUtil = SpringContextHolder.getBean(TableConfigUtil.class);
    ConnectionFactory connectionFactory = SpringContextHolder.getBean(ConnectionFactory.class);
    ReadMessageService readMessageService = SpringContextHolder.getBean(ReadMessageService.class);

    private final Map<String, ActorRef> deviceIdToActor = new HashMap<>();
    private final Map<ActorRef, String> actorToDeviceId = new HashMap<>();
    private final Map<String, Boolean> actorOk = new HashMap<>();
    private Connection connection = null;
    private Channel channel = null;
    private String queueName = null;

    public PptHisQueueHandle(String queueName) {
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
        return Props.create(PptHisQueueHandle.class,queueName);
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
        String messageType = queueGroupDTO.getMessageType();
        int loadCnt = queueGroupDTO.getLoadCnt();
        int loadSpeed = readMessageService.getLoadSpeed();
        try {
            // 存储表名 -》数据
            Map<String, Map<GetResponse, List<Element>>> messageMap = new HashMap<>();
            for (int i = 0; i < loadCnt; i++) {
                Thread.sleep(loadSpeed);
                final GetResponse getResponse = channel.basicGet(queueName, false);
                if (getResponse != null) {
                    String message = new String(getResponse.getBody(), "utf-8");
//                    String tempMsg = message;
                    List<Element> messageList = null;
                    String pptTableName = null;
                    try {
                        if ("JSON".equals(messageType)) {
                            message = Json2XmlStrUtil.parseStr2Obj(message);
                        }
                        Document doc = DocumentHelper.parseText(message);
                        Element root = doc.getRootElement();
                        messageList = root.elements(XML_NODE_TABLE);
                        pptTableName = messageList.get(0).elementText(dbUtil.lineToHump(XML_NODE_OPE_TBL_NAME));
                    } catch (Exception e) {
                        log.error("捞取数据时解析失败:{}",e.getMessage());
                        channel.basicPublish(exchange, errordie, null, message.getBytes());
                        channel.basicAck(getResponse.getEnvelope().getDeliveryTag(),false);
                        continue;
                    }

                    TableConfig tableConfig = tableConfigUtil.getConfig(pptTableName);
                    if (4 == tableConfig.getTransactionMode()) {
                        log.error("未找到相关配置:{}",pptTableName);
                        channel.basicPublish(exchange, errordie, null, message.getBytes());
                        channel.basicAck(getResponse.getEnvelope().getDeliveryTag(),false);
                        continue;
                    }
                    String hisTableName = tableConfig.getHisTableName();
                    if (StringUtils.isNotBlank(hisTableName)) {
                        hisTableName = hisTableName.split("\\.")[1];
                    }
                    String tableName = pptTableName + "&" + hisTableName;
//                    final String ppthisTableActorName = "ppthis-table-"+ tableName;
//                    if (!actorOk.getOrDefault(ppthisTableActorName,true)) {
//                        // 如果当前的actor还没有完成任务，则放弃消息
//                        channel.basicPublish(exchange, queueName, null, tempMsg.getBytes());
//                        channel.basicAck(getResponse.getEnvelope().getDeliveryTag(),false);
//                        continue;
//                    }
                    if (messageMap.get(tableName) == null) {
                        HashMap<GetResponse, List<Element>> tempMap = new HashMap<>();
                        tempMap.put(getResponse,messageList);
                        messageMap.put(tableName,tempMap);
                    } else {
                        Map<GetResponse, List<Element>> tempMap = messageMap.get(tableName);
                        tempMap.put(getResponse,messageList);
                        messageMap.put(tableName,tempMap);
                    }
                } else {
                    if (messageMap.size() > 0) {
                        break;
                    }
                    Thread.sleep(2000);
                }
            }
            if (messageMap.size() <= 0) {
                throw new RuntimeException("当前队列为空");
            }
            messageMap.forEach((tableName,mqAckMessageElem) -> {
                String[] ppthisName = tableName.split("&");
                String pptName = ppthisName[0];
                String hisName = ppthisName[1];
                final String ppthisTableActorName = "ppthis-table-"+ tableName;
                ActorRef deviceActor = deviceIdToActor.get(ppthisTableActorName);
                if (deviceActor != null) {
                    actorOk.put(ppthisTableActorName,false);
                    deviceActor.tell(new PptHisMessageDTO(connection,channel,mqAckMessageElem), self());
                } else {
                    deviceActor = getContext().actorOf(PptHisQueueSonHandle.props(pptName,hisName,queueName), ppthisTableActorName);
                    //#device-group-register
                    getContext().watch(deviceActor);
                    actorToDeviceId.put(deviceActor, ppthisTableActorName);
                    //#device-group-register
                    deviceIdToActor.put(ppthisTableActorName, deviceActor);
                    actorOk.put(ppthisTableActorName,false);
                    deviceActor.tell(new PptHisMessageDTO(connection,channel,mqAckMessageElem), self());
                }
            });
        } catch (RuntimeException e) {

        } catch (Exception e) {
            log.error("捞取消息失败",e);
        }

        sender().tell(new MsgResponse(PPTHIS_TYPE,null,queueName),self());

    }
}
