package com.navi.akkaload.history;

import com.navi.akkaload.service.AkkaMessageDTO;
import com.navi.akkaload.table.TableConfig;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.GetResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.dom4j.Element;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.sql.PreparedStatement;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class LoadMainForUnqService{

    @Autowired
    private ReadMessageService readMessageService;

    public void subMainProc(AkkaMessageDTO message, TableConfig tableConfig, PreparedStatement pptUpdatePstmt, String queueName) {


        Channel channel = message.getChannel();
        Map<GetResponse, List<Element>> messageElem = message.getMqAckMessageElem();
        for (Map.Entry<GetResponse, List<Element>> messageMap : messageElem.entrySet()) {
            GetResponse ack = messageMap.getKey();
            List<Element> messageList = messageMap.getValue();
            //只有一条
            Element element = messageList.get(0);
            String sta_time_d = element.elementText("sta_time_d");
            String pv_unq_seq_id = element.elementText("pv_unq_seq_id");
            if (StringUtils.isBlank(pv_unq_seq_id) || StringUtils.isBlank(sta_time_d)) {
                try {
                    log.info("pv_unq_seq_id或sta_time_d为空，直接消费");
                    channel.basicAck(ack.getEnvelope().getDeliveryTag(),false);
                    continue;
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
            if (pptUpdatePstmt != null) {
                try {
                    pptUpdatePstmt.setDouble(1,Double.valueOf(sta_time_d));
                    pptUpdatePstmt.setString(2,pv_unq_seq_id);
                    int updateRow = pptUpdatePstmt.executeUpdate();
                    if (updateRow <= 0) {
                        //log.info("更新{}失败，未找到已存在{}，放回队列",pptTableName,pv_unq_seq_id);
                        resend2Queue(channel,element,queueName);
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    resend2Queue(channel,element,queueName);
                }
            }
            try {
                channel.basicAck(ack.getEnvelope().getDeliveryTag(),false);
            } catch (IOException e) {
                e.printStackTrace();
            }

        }

    }


    private void resend2Queue(Channel channel, Element updateElem, String queueName) {
        try {
            String xml = updateElem.asXML();
            StringBuffer sb = new StringBuffer("<?xml version='1.0' encoding='UTF-8'?><transaction><trans_cnt>1</trans_cnt>");
            sb.append(xml).append("</transaction>");
            channel.basicPublish(readMessageService.getExchange(), queueName, null, sb.toString().getBytes());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

}
