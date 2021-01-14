package com.navi.akkaload.service.unqtime;

import com.rabbitmq.client.Channel;
import com.rabbitmq.client.GetResponse;
import lombok.AllArgsConstructor;
import lombok.Data;
import org.dom4j.Element;
import org.springframework.amqp.rabbit.connection.Connection;

import java.util.List;
import java.util.Map;

/**
 * @Author: TanLiang
 * @Description:
 * @Date: Created in 14:17 2018-11-08
 */
@Data
@AllArgsConstructor
public class UnqTimeMessageDTO {

    private String queueName;
    private Connection connection;
    private Channel channel;
    private Map<GetResponse, List<Element>> mqAckMessageElem;

}
