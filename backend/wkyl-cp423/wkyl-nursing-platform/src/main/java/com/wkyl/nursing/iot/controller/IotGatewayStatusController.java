package com.wkyl.nursing.iot.controller;

import cn.hutool.core.util.StrUtil;
import com.wkyl.nursing.iot.DeviceSessionRegistry;
import com.wkyl.nursing.iot.config.IotGatewayProperties;
import com.wkyl.nursing.iot.mqtt.MqttDeviceGateway;
import com.wkyl.nursing.iot.service.DeviceMessageProcessor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * IoT 接入网关运行状态接口。
 *
 * @author alexis
 * @date 2026-08-12
 */
@RestController
@RequestMapping("/iot/gateway")
public class IotGatewayStatusController {

    private final IotGatewayProperties properties;
    private final DeviceSessionRegistry registry;
    private final DeviceMessageProcessor processor;
    private final MqttDeviceGateway mqttGateway;

    public IotGatewayStatusController(IotGatewayProperties properties, DeviceSessionRegistry registry,
                                      DeviceMessageProcessor processor, MqttDeviceGateway mqttGateway) {
        this.properties = properties;
        this.registry = registry;
        this.processor = processor;
        this.mqttGateway = mqttGateway;
    }

    @GetMapping("/status")
    public Map<String, Object> status() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("enabled", properties.isEnabled());
        m.put("tcpPort", properties.getTcpPort());
        m.put("tcpOnlineCount", registry.onlineCount());
        m.put("tcpOnlineDevices", registry.onlineDeviceIds());
        m.put("mqttConnected", mqttGateway.isConnected());
        m.put("mqttBroker", properties.getMqttBroker());
        m.put("mqttTopics", StrUtil.split(properties.getMqttTopics(), ','));
        m.put("receivedCount", processor.getReceivedCount());
        m.put("savedCount", processor.getSavedCount());
        return m;
    }
}