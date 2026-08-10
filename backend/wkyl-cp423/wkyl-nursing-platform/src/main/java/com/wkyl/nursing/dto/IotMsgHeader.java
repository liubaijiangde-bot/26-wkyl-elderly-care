package com.wkyl.nursing.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * IoT消息头部信息
 * <p>
 * 包含设备标识、产品标识等元数据，用于定位设备
 *
 * @author alexis
 * @date 2026-07-14
 */
@Data
public class IotMsgHeader {

    /**
     * 应用ID
     */
    @JsonProperty("app_id")
    private String appId;

    /**
     * 设备ID（IoT平台唯一标识，格式: {productId}_{deviceName}）
     */
    @JsonProperty("device_id")
    private String deviceId;

    /**
     * 设备标识码（IMEI/MAC/SerialNo等）
     */
    @JsonProperty("node_id")
    private String nodeId;

    /**
     * 产品ID（ProductKey）
     */
    @JsonProperty("product_id")
    private String productId;

    /**
     * 网关ID（网关设备场景下使用）
     */
    @JsonProperty("gateway_id")
    private String gatewayId;
}
