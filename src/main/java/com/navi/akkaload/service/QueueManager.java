package com.navi.akkaload.service;

import akka.actor.AbstractActor;
import akka.actor.ActorRef;
import akka.actor.Props;
import akka.actor.Terminated;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.Map;

/**
 * @Author: TanLiang
 * @Description:
 * @Date: Created in 09:45 2018-10-24
 */
@Slf4j
public class QueueManager extends AbstractActor {
    public static Props props() {
        return Props.create(QueueManager.class);
    }


    public static final class RequestTrackQueue {
        public final String groupId;

        public RequestTrackQueue(String groupId) {
            this.groupId = groupId;
        }
    }
    public static final class DeviceRegistered {
    }

    //#device-manager-msgs
    final Map<String, ActorRef> groupIdToActor = new HashMap<>();
    final Map<ActorRef, String> actorToGroupId = new HashMap<>();

    @Override
    public void preStart() {
        log.info("QueueManager started");
    }

    @Override
    public void postStop() {
        log.info("QueueManager stopped");
    }

    private void onTrackQueue(RequestTrackQueue trackMsg) {
        String groupId = trackMsg.groupId;
        ActorRef ref = groupIdToActor.get(groupId);
        if (ref != null) {
            ref.forward(trackMsg, getContext());
        } else {
            log.info("Creating queue group actor for {}", groupId);
            ActorRef groupActor = getContext().actorOf(QueueGroup.props(groupId), "group-" + groupId);
            getContext().watch(groupActor);
            groupActor.forward(trackMsg, getContext());
            groupIdToActor.put(groupId, groupActor);
            actorToGroupId.put(groupActor, groupId);
        }
    }

    private void onTerminated(Terminated t) {
        ActorRef groupActor = t.getActor();
        String groupId = actorToGroupId.get(groupActor);
        log.info("Queue Manager actor for {} has been terminated", groupId);
        actorToGroupId.remove(groupActor);
        groupIdToActor.remove(groupId);
    }

    @Override
    public Receive createReceive() {
        return receiveBuilder()
                .match(RequestTrackQueue.class, this::onTrackQueue)
                .match(Terminated.class, this::onTerminated)
                .build();
    }

}
