package com.wkyl.nursing.iot.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * IoT 本地接入网关配置（Netty TCP + MQTT）
 *
 * @author alexis
 * @date 2026-08-12
 */
@Data
@Component
@ConfigurationProperties(prefix = "iot.gateway")
public class IotGatewayProperties {

    /** 总开关 */
    private boolean enabled = true;

    /** Netty TCP 接入开关 */
    private boolean tcpEnabled = true;

    /** TCP 监听端口 */
    private int tcpPort = 18888;

    /** boss 线程数 */
    private int tcpBossThreads = 1;

    /** worker 线程数（0 表示 2 * CPU 核数） */
    private int tcpWorkerThreads = 0;

    /** 读空闲秒数，超时断开设备连接（配合心跳保活） */
    private int readerIdleSeconds = 120;

    /** MQTT 接入开关 */
    private boolean mqttEnabled = true;

    /** MQTT broker 地址 */
    private String mqttBroker = "tcp://127.0.0.1:1883";

    /** MQTT clientId（留空自动生成） */
    private String mqttClientId = "";

    /** MQTT 用户名（留空表示匿名） */
    private String mqttUsername = "";

    /** MQTT 密码（留空表示匿名） */
    private String mqttPassword = "";

    /** MQTT QoS */
    private int mqttQos = 1;

    /** 订阅主题（逗号分隔，支持 + / # 通配符） */
    private String mqttTopics = "wkyl/device/data,wkyl/device/+/report";

    /** ACK 回复主题 */
    private String mqttAckTopic = "wkyl/device/ack";

    /** MQTT 连接超时（秒） */
    private int mqttConnectTimeoutSeconds = 10;
}