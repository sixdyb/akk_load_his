package com.navi.akkaload.history;

import com.google.common.collect.Lists;
import com.rabbitmq.client.*;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeoutException;

/**
 * @Author: TanLiang
 * @Description:
 * @Date: Created in 12:47 2018-10-30
 */
@Service
public class ReadMessageService {

    @Value("${loadhis.pptqueues}")
    private String pptqueues;

    //    @Value("${loadhis.hisqueues}.split(',')")
    @Value("${loadhis.hisqueues}")
    private String hisqueues;

    //    @Value("${loadhis.ppthisqueues}.split(',')")
    @Value("${loadhis.ppthisqueues}")
    private String ppthisqueues;


    @Value("${loadhis.errorqueue}")
    private String errorqueue;

    @Value("${loadhis.unqtimequeue}")
    private String unqtimequeue;

    @Value("${loadhis.errordiequeue}")
    private String errordie;

    @Value("${loadhis.message.type}")
    private String loadMessageType;

    @Value("${loadhis.message.format}")
    private String loadMessageFormat;

    @Value("${loadhis.exchange}")
    private String exchange;

    @Value("${loadhis.tableconfig.ignoreCompareField}")
    private String ignoreCompareField;

    @Value("${loadhis.speed}")
    private Integer speed;

    @Value(("${loadhis.message.count}"))
    private Integer mesCount;



    public List<String> getPptQueueList() {
        return StringUtils.isNotBlank(pptqueues)? Arrays.asList(pptqueues.split(",")):new ArrayList<>();
    }

    public List<String> getHisQueueList() {
        return StringUtils.isNotBlank(hisqueues)? Arrays.asList(hisqueues.split(",")):new ArrayList<>();

    }

    public List<String> getPptHisQueueList() {
        return StringUtils.isNotBlank(ppthisqueues)? Arrays.asList(ppthisqueues.split(",")):new ArrayList<>();

    }

    public List<String> getUnqtimequeue() {
        return StringUtils.isNotBlank(unqtimequeue)? Arrays.asList(unqtimequeue.split(",")):new ArrayList<>();

    }

    public List<String> getIgnoreCompareFields() {
        return StringUtils.isNotBlank(ignoreCompareField)? Arrays.asList(ignoreCompareField.split(",")):new ArrayList<>();

    }

    public String getLoadMessageFormat() {
        return loadMessageFormat;
    }

    public void setLoadMessageFormat(String loadMessageFormat) {
        this.loadMessageFormat = loadMessageFormat;
    }

    public String getErrorqueue() {
        return errorqueue;
    }

    public String getErrordie() {
        return errordie;
    }

    public String getExchange() {
        return exchange;
    }

    public String getLoadHisMessageType() {
        return loadMessageType;
    }

    public int getLoadSpeed() {
        return speed == null ? 5 : speed;
    }

    public int getMessageCount() {
        return mesCount == null ? 300 : mesCount;
    }

}
