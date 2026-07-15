package com.zzyl.nursing.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;

/**
 * IoT消息通知数据
 * <p>
 * 包含消息头部和业务数据体
 *
 * @author alexis
 * @date 2026-07-14
 */
@Data
public class IotMsgNotifyData {

    /**
     * 消息头部（设备元信息）
     */
    @JsonProperty("header")
    private IotMsgHeader header;

    /**
     * 消息体（包含物模型服务列表）
     */
    @JsonProperty("body")
    private NotifyBody body;

    /**
     * 通知消息体内部结构
     */
    @Data
    public static class NotifyBody {

        /**
         * 物模型服务列表，一次上报可能包含多个服务的多个属性
         */
        @JsonProperty("services")
        private List<IotMsgService> services;
    }
}
