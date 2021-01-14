package com.navi.akkaload.util;

import com.rabbitmq.client.Channel;
import com.rabbitmq.client.GetResponse;
import lombok.extern.slf4j.Slf4j;
import org.dom4j.Element;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.Serializable;
import java.util.List;

import static com.navi.akkaload.define.CommDefine.XML_NODE_OPE_TBL_NAME;

/**
 * @author tanliang
 * @description
 * @date 2019-05-08 15:35
 */
@Slf4j
@Service
public class LoadHisUtil implements Serializable {

    @Value("${loadhis.message.useunqupdate}")
    private String useUnqUpdate;
    @Value("${loadhis.exchange}")
    private String exchange;
    @Value("${loadhis.errorqueue}")
    private String errorqueue;
    @Value("${loadhis.errordiequeue}")
    private String errordie;
    @Autowired
    private DBUtil dbUtil;

    public void send2ErrorQ(Channel channel, List<Element> insertElem, String replaceTblName, GetResponse ack) {
        for (Element element : insertElem) {
            //送error先检查是否是已经从error捞取的，如果是则扔到[无法挽救]的[error queue]
            Integer error_cnt = 0;
            Element elem_error = element.element("error_cnt");
            if (elem_error == null) {
                Element elem_err = element.addElement("error_cnt");
                elem_err.addText(error_cnt + "");
            } else {
                String error_cnt_str = elem_error.getTextTrim();
                error_cnt = Integer.valueOf(error_cnt_str);
                error_cnt = error_cnt + 1;
                element.remove(elem_error);
                element.addElement("error_cnt").addText(error_cnt+"");
            }
            StringBuffer sb = new StringBuffer("<?xml version='1.0' encoding='UTF-8'?><transaction><trans_cnt>1</trans_cnt>");
            if (replaceTblName != null) {
                Element ope_tbl_name = element.element(dbUtil.lineToHump(XML_NODE_OPE_TBL_NAME));
                element.remove(ope_tbl_name);
                element.addElement(dbUtil.lineToHump(XML_NODE_OPE_TBL_NAME)).addText(replaceTblName);
            }
            String xml = element.asXML();
            sb.append(xml)
                    .append("</transaction>");
            try {
                if (error_cnt >= 1) {
                    channel.basicPublish(exchange, errordie, null, sb.toString().getBytes());
                } else {
                    channel.basicPublish(exchange, errorqueue, null, sb.toString().getBytes());
                }
            } catch (IOException e1) {
                log.error(e1.getMessage());
            }
            if (ack != null) {
                try {
                    channel.basicAck(ack.getEnvelope().getDeliveryTag(),false);
                } catch (IOException e) {
                    log.error(e.getMessage());
                }
            }

        }
    }

    public void send2CurrentQ(Channel channel, List<Element> insertElem, String replaceTblName, GetResponse ack, String currentQ) {
        for (Element element : insertElem) {
            //送error先检查是否是已经从error捞取的，如果是则扔到[无法挽救]的[error queue]

            StringBuffer sb = new StringBuffer("<?xml version='1.0' encoding='UTF-8'?><transaction><trans_cnt>1</trans_cnt>");
            if (replaceTblName != null) {
                Element ope_tbl_name = element.element(dbUtil.lineToHump(XML_NODE_OPE_TBL_NAME));
                element.remove(ope_tbl_name);
                element.addElement(dbUtil.lineToHump(XML_NODE_OPE_TBL_NAME)).addText(replaceTblName);
            }
            String xml = element.asXML();
            sb.append(xml)
                    .append("</transaction>");
            try {
                channel.basicPublish(exchange, currentQ, null, sb.toString().getBytes());
            } catch (IOException e1) {
                log.error(e1.getMessage());
            }
            if (ack != null) {
                try {
                    channel.basicAck(ack.getEnvelope().getDeliveryTag(),false);
                } catch (IOException e) {
                    log.error(e.getMessage());
                }
            }

        }
    }


    public void send2UnqTimeQPpt(Channel channel, List<Element> insertElem) {
        if ("true".equalsIgnoreCase(useUnqUpdate)) {
            for (Element element : insertElem) {
                String ope_tbl_name = element.elementText(dbUtil.lineToHump("ope_tbl_name"));
                String sta_time_d = element.elementText(dbUtil.lineToHump("sta_time_d"));
                String pv_unq_seq_id = element.elementText(dbUtil.lineToHump("pv_unq_seq_id"));
                if (org.apache.commons.lang3.StringUtils.isNotBlank(ope_tbl_name) &&
                        org.apache.commons.lang3.StringUtils.isNotBlank(sta_time_d) &&
                        org.apache.commons.lang3.StringUtils.isNotBlank(pv_unq_seq_id)) {
                    StringBuffer sb = new StringBuffer("<?xml version='1.0' encoding='UTF-8'?><transaction><trans_cnt>1</trans_cnt>");
                    sb.append("<table>").append(dbUtil.lineToHump("<ope_tbl_name>")).append(ope_tbl_name).append(dbUtil.lineToHump("</ope_tbl_name>"))
                            .append(dbUtil.lineToHump("<sta_time_d>")).append(sta_time_d).append(dbUtil.lineToHump("</sta_time_d>"))
                            .append(dbUtil.lineToHump("<pv_unq_seq_id>")).append(pv_unq_seq_id).append(dbUtil.lineToHump("</pv_unq_seq_id>"))
                            .append("</table>").append("</transaction>");
                    try {
                        channel.basicPublish(exchange, "UNQTIMEUPDATEPPT", null, sb.toString().getBytes());
                    } catch (IOException e) {
                        log.error(e.getMessage());
                    }

                } else {
                    log.warn("开启了送UNQPPT,但是该表{}缺少关键字段,ope_tbl_name:{},sta_time_d:{},pv_unq_seq_id:{}",ope_tbl_name,ope_tbl_name,sta_time_d,pv_unq_seq_id);

                }

            }
        }

    }

    public void send2UnqTimeQHis(Channel channel, List<Element> insertElem, String hisTableName) {
        if ("true".equalsIgnoreCase(useUnqUpdate)) {
            for (Element element : insertElem) {
                String ope_tbl_name = element.elementText(dbUtil.lineToHump("ope_tbl_name"));
                String sta_time_d = element.elementText(dbUtil.lineToHump("sta_time_d"));
                String pv_unq_seq_id = element.elementText(dbUtil.lineToHump("pv_unq_seq_id"));
                if (org.apache.commons.lang3.StringUtils.isNotBlank(ope_tbl_name) &&
                        org.apache.commons.lang3.StringUtils.isNotBlank(sta_time_d) &&
                        org.apache.commons.lang3.StringUtils.isNotBlank(pv_unq_seq_id) &&
                        org.apache.commons.lang3.StringUtils.isNotBlank(hisTableName)) {
                    StringBuffer sb = new StringBuffer("<?xml version='1.0' encoding='UTF-8'?><transaction><trans_cnt>1</trans_cnt>");
                    sb.append("<table>").append(dbUtil.lineToHump("<ope_tbl_name>")).append(hisTableName).append(dbUtil.lineToHump("</ope_tbl_name>"))
                            .append(dbUtil.lineToHump("<sta_time_d>")).append(sta_time_d).append(dbUtil.lineToHump("</sta_time_d>"))
                            .append(dbUtil.lineToHump("<pv_unq_seq_id>")).append(pv_unq_seq_id).append(dbUtil.lineToHump("</pv_unq_seq_id>"))
                            .append("</table>").append("</transaction>");
                    try {
                        channel.basicPublish(exchange, "UNQTIMEUPDATEHIS", null, sb.toString().getBytes());
                    } catch (IOException e) {
                        log.error(e.getMessage());
                    }
                } else {
                    log.warn("开启了送UNQHIS,但是该表{}缺少关键字段,ope_tbl_name:{},sta_time_d:{},pv_unq_seq_id:{}",hisTableName,ope_tbl_name,sta_time_d,pv_unq_seq_id);
                }

            }
        }

    }

}
