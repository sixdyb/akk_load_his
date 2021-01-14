package com.navi.akkaload.service;

import com.rabbitmq.client.Channel;
import com.rabbitmq.client.GetResponse;
import org.dom4j.Element;

import java.io.Serializable;
import java.sql.Connection;
import java.util.List;
import java.util.Map;

/**
 * @Author: TanLiang
 * @Description:
 * @Date: Created in 10:30 2018-11-01
 */
public class AkkaMessageDTO implements Serializable {
    private Map<GetResponse, List<Element>> mqAckMessageElem;
    private Connection connection;
    private Channel channel;

    public AkkaMessageDTO(Map<GetResponse, List<Element>> mqAckMessageElem, Connection connection, Channel channel) {
        this.mqAckMessageElem = mqAckMessageElem;
        this.connection = connection;
        this.channel = channel;
    }

    public Map<GetResponse, List<Element>> getMqAckMessageElem() {
        return mqAckMessageElem;
    }

    public void setMqAckMessageElem(Map<GetResponse, List<Element>> mqAckMessageElem) {
        this.mqAckMessageElem = mqAckMessageElem;
    }

    public Channel getChannel() {
        return channel;
    }

    public void setChannel(Channel channel) {
        this.channel = channel;
    }

    public Connection getConnection() {
        return connection;
    }

    public void setConnection(Connection connection) {
        this.connection = connection;
    }
}
