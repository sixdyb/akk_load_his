package com.navi.akkaload.service;

import akka.actor.AbstractActor;
import akka.actor.ActorRef;
import akka.actor.Props;
import akka.actor.Terminated;
import com.google.common.collect.Lists;
import com.navi.akkaload.config.SpringContextHolder;
import com.navi.akkaload.history.ReadMessageService;
import com.navi.akkaload.service.error.ErrorQueueHandle;
import com.navi.akkaload.service.his.HisQueueHandle;
import com.navi.akkaload.service.ppt.PptQueueHandle;
import com.navi.akkaload.service.ppthis.PptHisQueueHandle;
import com.navi.akkaload.model.MsgResponse;
import com.navi.akkaload.service.unqtime.UnqTimeQueueHandle;
import lombok.extern.slf4j.Slf4j;

import java.util.*;


/**
 * @Author: TanLiang
 * @Description:
 * @Date: Created in 10:09 2018-10-23
 */
@Slf4j
public class QueueGroup extends AbstractActor {

    final String groupId;

    ReadMessageService messageService = SpringContextHolder.getBean(ReadMessageService.class);

    public QueueGroup(String groupId) {
        this.groupId = groupId;
    }

    public static Props props(String groupId) {
        return Props.create(QueueGroup.class, groupId);
    }
    //#device-group-register
    //#device-group-remove

    public static final class RequestDeviceList {
        final long requestId;

        public RequestDeviceList(long requestId) {
            this.requestId = requestId;
        }
    }

    public static final class ReplyDeviceList {
        final long requestId;
        final Set<String> ids;

        public ReplyDeviceList(long requestId, Set<String> ids) {
            this.requestId = requestId;
            this.ids = ids;
        }
    }
    final Map<String, ActorRef> deviceIdToActor = new HashMap<>();
    final Map<ActorRef, String> actorToDeviceId = new HashMap<>();

    @Override
    public void preStart() {
        log.info("DeviceGroup {} started", groupId);
    }

    @Override
    public void postStop() {
        log.info("DeviceGroup {} stopped", groupId);
    }

    private void onTrackQueue(QueueManager.RequestTrackQueue trackMsg) {
        //String message = "<transaction><trans_cnt>1</trans_cnt><table><operation>UPDATE</operation><ope_tbl_name>test_info</ope_tbl_name><unq_seq_id>sfdfsd</unq_seq_id><sta_time_d>2018516</sta_time_d><name>tanliang1111</name><id>1</id></table></transaction>";
        if (this.groupId.equals(trackMsg.groupId)) {
            if ("PPT".equals(trackMsg.groupId)) {
                List<String> queueList = messageService.getPptQueueList();
                for (String queueName : queueList) {
                    loadHisMain("PPT", queueName);
                }

            } else if ("PPTHIS".equals(trackMsg.groupId)) {
                List<String> queueList = messageService.getPptHisQueueList();
                for (String queueName : queueList) {
                    loadHisMain("PPTHIS", queueName);
                }

            } else if ("HIS".equals(trackMsg.groupId)) {
                List<String> queueList = messageService.getHisQueueList();
                for (String queueName : queueList) {
                    loadHisMain("HIS", queueName);
                }

            } else if ("ERROR".equals(trackMsg.groupId)) {
                List<String> queueList = Lists.newArrayList(messageService.getErrorqueue());
                for (String queueName : queueList) {
                    loadHisMain("ERROR", queueName);
                }

            } else if ("UNQTIME".equals(trackMsg.groupId)) {
                List<String> queueList = Lists.newArrayList(messageService.getUnqtimequeue());
                for (String queueName : queueList) {
                    loadHisMain("UNQTIME", queueName);
                }
            }
        } else {
            log.warn(
                    "Ignoring TrackDevice request for {}. This actor is responsible for {}.",
                    groupId, this.groupId
            );
        }
    }


    private void loadHisMain(String actorFlg, String queueName) {
        String messageType = messageService.getLoadHisMessageType();
        int messageCount = messageService.getMessageCount();
        // 扫描PPT配置档 存在则取 不存在则创建
            final String pptQueueActorName = "ppt-queue-" + queueName;
            final String hisQueueActorName = "his-queue-" + queueName;
            final String errorQueueActorName = "error-queue-" + queueName;
            final String ppthisQueueActorName = "ppthis-queue-" + queueName;
            final String unqtimeQueueActorName = "unqtime-queue-" + queueName;
            if ("PPT".equals(actorFlg)) {
                ActorRef deviceActor = deviceIdToActor.get(pptQueueActorName);
                if (deviceActor != null) {
                    deviceActor.tell(new QueueGroupDTO(messageType,messageCount,queueName), self());
                } else {
                    deviceActor = getContext().actorOf(PptQueueHandle.props(queueName), pptQueueActorName);
                    //#device-group-register
                    getContext().watch(deviceActor);
                    actorToDeviceId.put(deviceActor, pptQueueActorName);
                    //#device-group-register
                    deviceIdToActor.put(pptQueueActorName, deviceActor);
                    deviceActor.tell(new QueueGroupDTO(messageType,messageCount,queueName), self());
                }
            } else if ("HIS".equals(actorFlg)) {
                ActorRef deviceActor = deviceIdToActor.get(hisQueueActorName);
                if (deviceActor != null) {
                    deviceActor.tell(new QueueGroupDTO(messageType,messageCount,queueName), self());
                } else {
                    deviceActor = getContext().actorOf(HisQueueHandle.props(queueName), hisQueueActorName);
                    //#device-group-register
                    getContext().watch(deviceActor);
                    actorToDeviceId.put(deviceActor, hisQueueActorName);
                    //#device-group-register
                    deviceIdToActor.put(hisQueueActorName, deviceActor);
                    deviceActor.tell(new QueueGroupDTO(messageType,messageCount,queueName), self());
                }
            } else if ("PPTHIS".equals(actorFlg)) {
                ActorRef deviceActor = deviceIdToActor.get(ppthisQueueActorName);
                if (deviceActor != null) {
                    deviceActor.tell(new QueueGroupDTO(messageType,messageCount,queueName), self());
                } else {
                    deviceActor = getContext().actorOf(PptHisQueueHandle.props(queueName), ppthisQueueActorName);
                    //#device-group-register
                    getContext().watch(deviceActor);
                    actorToDeviceId.put(deviceActor, ppthisQueueActorName);
                    //#device-group-register
                    deviceIdToActor.put(ppthisQueueActorName, deviceActor);
                    deviceActor.tell(new QueueGroupDTO(messageType,messageCount,queueName), self());
                }
            } else if ("ERROR".equals(actorFlg)) {
                ActorRef deviceActor = deviceIdToActor.get(errorQueueActorName);
                if (deviceActor != null) {
                    deviceActor.tell(new QueueGroupDTO(messageType,1,queueName), self());
                } else {
                    deviceActor = getContext().actorOf(ErrorQueueHandle.props(queueName), errorQueueActorName);
                    //#device-group-register
                    getContext().watch(deviceActor);
                    actorToDeviceId.put(deviceActor, errorQueueActorName);
                    //#device-group-register
                    deviceIdToActor.put(errorQueueActorName, deviceActor);
                    deviceActor.tell(new QueueGroupDTO(messageType,1,queueName), self());
                }
            } else if ("UNQTIME".equals(actorFlg)) {
                ActorRef deviceActor = deviceIdToActor.get(unqtimeQueueActorName);
                if (deviceActor != null) {
                    deviceActor.tell(new QueueGroupDTO(messageType,1,queueName), self());
                } else {
                    deviceActor = getContext().actorOf(UnqTimeQueueHandle.props(queueName), unqtimeQueueActorName);
                    //#device-group-register
                    getContext().watch(deviceActor);
                    actorToDeviceId.put(deviceActor, unqtimeQueueActorName);
                    //#device-group-register
                    deviceIdToActor.put(unqtimeQueueActorName, deviceActor);
                    deviceActor.tell(new QueueGroupDTO(messageType,1,queueName), self());
                }
            } else {
                throw new RuntimeException("没有找到对应actor");
            }
    }

    private void onDeviceList(RequestDeviceList r) {
        getSender().tell(new ReplyDeviceList(r.requestId, deviceIdToActor.keySet()), getSelf());
    }
    //#device-group-remove

    private void onTerminated(Terminated t) {
        ActorRef deviceActor = t.getActor();
        String queueId = actorToDeviceId.get(deviceActor);
        log.info("Device actor for {} has been terminated", queueId);
        actorToDeviceId.remove(deviceActor);
        deviceIdToActor.remove(queueId);
    }
    //#device-group-register
    private void ackQueueOk(MsgResponse msgResponse) {
        String queueName = msgResponse.getQueueName();
        String loadType = msgResponse.getLoadType();
        loadHisMain(loadType,queueName);
    }

    @Override
    public Receive createReceive() {
        return receiveBuilder()
                .match(QueueManager.RequestTrackQueue.class, this::onTrackQueue)
                //#device-group-register
                //#device-group-remove
                .match(RequestDeviceList.class, this::onDeviceList)
                //#device-group-remove
                .match(Terminated.class, this::onTerminated)
                .match(MsgResponse.class, this::ackQueueOk)
                //#device-group-register
                .build();
    }

}

