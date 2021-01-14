package com.navi.akkaload.model;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * @author tanliang
 * @description
 * @date 2019-05-09 16:19
 */
@Data
@AllArgsConstructor
public class MsgResponse {

    private String loadType;
    private String actorName;
    private String queueName;
}
