package com.wkyl.nursing.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * IoT设备上报消息体（AMQP消息最外层结构）
 * <p>
 * 对应华为云IoTDA设备属性上报的完整JSON结构
 *
 * @author alexis
 * @date 2026-07-14
 */
@Data
public class IotMsgBody {

    /**
     * 资源类型，如 "device.property"
     */
    @JsonProperty("resource")
    private String resource;

    /**
     * 事件类型，如 "report"
     */
    @JsonProperty("event")
    private String event;

    /**
     * 事件时间（紧凑格式），如 "20260714T142908Z"
     */
    @JsonProperty("event_time")
    private String eventTime;

    /**
     * 事件时间（毫秒格式），如 "2026-07-14T14:29:08.925Z"
     */
    @JsonProperty("event_time_ms")
    private String eventTimeMs;

    /**
     * 请求ID
     */
    @JsonProperty("request_id")
    private String requestId;

    /**
     * 通知数据（包含header和body）
     */
    @JsonProperty("notify_data")
    private IotMsgNotifyData notifyData;
}
