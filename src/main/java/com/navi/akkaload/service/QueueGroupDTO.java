package com.navi.akkaload.service;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * @Author: TanLiang
 * @Description:
 * @Date: Created in 12:48 2018-11-08
 */
@Data
@AllArgsConstructor
public class QueueGroupDTO {
    private String messageType;
    private int loadCnt;
    private String queueName;
}
