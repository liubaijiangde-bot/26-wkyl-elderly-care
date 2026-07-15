package com.zzyl.nursing.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.Map;

/**
 * IoT物模型服务数据
 * <p>
 * 对应一次设备上报中的一个service，包含该service下所有物模型属性的键值对。
 * 一个设备一次上报可包含多个IotMsgService，每个service的properties中的每个key
 * 对应device_data表中的一条记录。
 *
 * @author alexis
 * @date 2026-07-14
 */
@Data
public class IotMsgService {

    /**
     * 服务ID，如 "watch_services"
     */
    @JsonProperty("service_id")
    private String serviceId;

    /**
     * 物模型属性键值对
     * <p>
     * key: 属性标识符（如 BodyTemp, HeartRate, xueyang, BatteryPercentage）
     * value: 属性值（类型可能是 Number、String 等）
     */
    @JsonProperty("properties")
    private Map<String, Object> properties;

    /**
     * 事件时间（紧凑格式），如 "20260714T142908Z"
     */
    @JsonProperty("event_time")
    private String eventTime;
}
