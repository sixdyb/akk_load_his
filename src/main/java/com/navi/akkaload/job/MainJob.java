package com.navi.akkaload.job;

import akka.actor.ActorRef;
import akka.actor.ActorSystem;
import akka.actor.Props;
import com.navi.akkaload.service.QueueManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.time.Duration;

/**
 * @Author: TanLiang
 * @Description:
 * @Date: Created in 09:53 2018-10-23
 */
@Service
@DependsOn("springContextHolder")
public class MainJob {

    //@Autowired
    private ActorSystem actorSystem;


    @PostConstruct
    public void main() {
//        SpringContextHolder.getBean(DBUtil.class);
        ActorSystem actorSystem = ActorSystem.create("ActorSystem");
        ActorRef actorRef = actorSystem.actorOf(Props.create(QueueManager.class), "loadhisAct");
        actorRef.tell(new QueueManager.RequestTrackQueue("PPTHIS"),actorRef);
//        actorRef.tell(new QueueManager.RequestTrackQueue("PPT"),actorRef);
//        actorRef.tell(new QueueManager.RequestTrackQueue("HIS"),actorRef);
        actorRef.tell(new QueueManager.RequestTrackQueue("ERROR"),actorRef);
        //actorRef.tell(new QueueManager.RequestTrackQueue("UNQTIME"),actorRef);

//        actorSystem.scheduler().schedule(Duration.ZERO,
//                Duration.ofMillis(2000), actorRef, new QueueManager.RequestTrackQueue("PPT"),
//                actorSystem.dispatcher(), null);
//        actorSystem.scheduler().schedule(Duration.ZERO,
//                Duration.ofMillis(1000), actorRef, new QueueManager.RequestTrackQueue("HIS"),
//                actorSystem.dispatcher(), null);
//        actorSystem.scheduler().schedule(Duration.ZERO,
//                Duration.ofMillis(2000), actorRef, new QueueManager.RequestTrackQueue("PPTHIS"),
//                actorSystem.dispatcher(), null);
//        actorSystem.scheduler().schedule(Duration.ZERO,
//                Duration.ofMillis(1000), actorRef, new QueueManager.RequestTrackQueue("ERROR"),
//                actorSystem.dispatcher(), null);
//        actorSystem.scheduler().schedule(Duration.ZERO,
//                Duration.ofMillis(1000), actorRef, new QueueManager.RequestTrackQueue("UNQTIME"),
//                actorSystem.dispatcher(), null);
//        actorRef.tell(new QueueManager.RequestTrackQueue("ppthis"),ActorRef.noSender());
//        actorRef.tell(new QueueManager.RequestTrackQueue("ERROR"),ActorRef.noSender());
//        actorRef.tell(new QueueManager.RequestTrackQueue("his"),ActorRef.noSender());
//        actorRef.tell(new QueueManager.RequestTrackQueue("PPT"),ActorRef.noSender());

    }
}
