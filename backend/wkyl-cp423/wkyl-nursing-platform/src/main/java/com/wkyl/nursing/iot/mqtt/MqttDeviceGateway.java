package com.wkyl.nursing.iot.mqtt;

import cn.hutool.core.util.StrUtil;
import com.wkyl.nursing.iot.config.IotGatewayProperties;
import com.wkyl.nursing.iot.service.DeviceMessageProcessor;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.IMqttToken;
import org.eclipse.paho.client.mqttv3.MqttAsyncClient;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * MQTT 设备接入网关（Eclipse Paho）。
 * <p>
 * 订阅配置中的主题，收到设备上报后与 Netty TCP 走同一套 {@link DeviceMessageProcessor}，
 * 处理完成后向 ACK 主题回发处理结果。
 *
 * @author alexis
 * @date 2026-08-12
 */
@Slf4j
@Component
public class MqttDeviceGateway implements ApplicationRunner {

    private final IotGatewayProperties properties;
    private final DeviceMessageProcessor processor;

    private volatile MqttAsyncClient client;
    private volatile boolean connected;

    public MqttDeviceGateway(IotGatewayProperties properties, DeviceMessageProcessor processor) {
        this.properties = properties;
        this.processor = processor;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!properties.isMqttEnabled()) {
            log.info("MQTT 网关未启用（iot.gateway.mqtt-enabled=false）");
            return;
        }
        start();
    }

    public synchronized void start() {
        try {
            String clientId = StrUtil.isNotBlank(properties.getMqttClientId())
                    ? properties.getMqttClientId()
                    : "wkyl-iot-gateway-" + UUID.randomUUID().toString().substring(0, 8);
            MqttAsyncClient mqttClient = new MqttAsyncClient(properties.getMqttBroker(), clientId);
            mqttClient.setCallback(new MqttCallback() {
                @Override
                public void connectionLost(Throwable cause) {
                    connected = false;
                    log.error("MQTT 连接断开 broker={}", properties.getMqttBroker(), cause);
                }

                @Override
                public void messageArrived(String topic, MqttMessage message) {
                    String payload = new String(message.getPayload(), StandardCharsets.UTF_8);
                    DeviceMessageProcessor.DeviceReportResult result = processor.process(payload, "mqtt");
                    if (result != null && result.getReply() != null && StrUtil.isNotBlank(properties.getMqttAckTopic())) {
                        publish(properties.getMqttAckTopic(), result.getReply());
                    }
                }

                @Override
                public void deliveryComplete(IMqttDeliveryToken token) {
                }
            });

            MqttConnectOptions options = new MqttConnectOptions();
            options.setAutomaticReconnect(true);
            options.setCleanSession(true);
            options.setConnectionTimeout(properties.getMqttConnectTimeoutSeconds());
            if (StrUtil.isNotBlank(properties.getMqttUsername())) {
                options.setUserName(properties.getMqttUsername());
            }
            if (StrUtil.isNotBlank(properties.getMqttPassword())) {
                options.setPassword(properties.getMqttPassword().toCharArray());
            }

            client = mqttClient;
            IMqttToken token = mqttClient.connect(options);
            token.waitForCompletion(properties.getMqttConnectTimeoutSeconds() * 1000L);
            connected = mqttClient.isConnected();
            subscribe();
            log.info("MQTT 网关启动成功 broker={} topics={}", properties.getMqttBroker(), properties.getMqttTopics());
        } catch (Exception e) {
            log.error("MQTT 网关启动失败 broker={}，请检查 EMQX/Mosquitto 是否可用", properties.getMqttBroker(), e);
        }
    }

    private void subscribe() throws MqttException {
        if (client == null || !client.isConnected()) {
            return;
        }
        List<String> topicList = StrUtil.split(properties.getMqttTopics(), ',');
        String[] topics = topicList.toArray(new String[0]);
        int[] qos = new int[topics.length];
        Arrays.fill(qos, properties.getMqttQos());
        client.subscribe(topics, qos);
    }

    private void publish(String topic, String payload) {
        try {
            if (client != null && client.isConnected()) {
                client.publish(topic, payload.getBytes(StandardCharsets.UTF_8), properties.getMqttQos(), false);
            }
        } catch (MqttException e) {
            log.warn("MQTT ACK 发布失败 topic={}", topic, e);
        }
    }

    public boolean isConnected() {
        return connected;
    }
}