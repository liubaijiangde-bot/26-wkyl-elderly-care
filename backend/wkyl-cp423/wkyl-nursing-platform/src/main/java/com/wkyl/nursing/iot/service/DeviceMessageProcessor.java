package com.wkyl.nursing.iot.service;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import com.wkyl.nursing.dto.IotMsgNotifyData;
import com.wkyl.nursing.iot.DeviceReportParser;
import com.wkyl.nursing.service.IDeviceDataService;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.concurrent.atomic.AtomicLong;

/**
 * 设备上报统一处理服务：解析 → 复用 batchInsertDeviceData 入库（含报警规则联动）→ 返回 ACK。
 * <p>
 * Netty TCP 与 MQTT 两个接入通道共用此处理器，保证两条链路行为一致。
 *
 * @author alexis
 * @date 2026-08-12
 */
@Slf4j
@Service
public class DeviceMessageProcessor {

    @Getter
    public static class DeviceReportResult {
        private final String reply;
        private final String deviceId;

        public DeviceReportResult(String reply, String deviceId) {
            this.reply = reply;
            this.deviceId = deviceId;
        }
    }

    private final DeviceReportParser parser;
    private final IDeviceDataService deviceDataService;
    private final AtomicLong receivedCount = new AtomicLong();
    private final AtomicLong savedCount = new AtomicLong();

    public DeviceMessageProcessor(DeviceReportParser parser, IDeviceDataService deviceDataService) {
        this.parser = parser;
        this.deviceDataService = deviceDataService;
    }

    /**
     * 处理一条设备上报报文。
     *
     * @param raw    原始报文（JSON 字符串）
     * @param source 来源通道：tcp / mqtt
     * @return 处理结果（含 ACK 报文与设备ID）；心跳返回 pong，非法报文返回 null
     */
    public DeviceReportResult process(String raw, String source) {
        receivedCount.incrementAndGet();
        if (parser.isHeartbeat(raw)) {
            return new DeviceReportResult(buildReply("pong", null), null);
        }
        IotMsgNotifyData data;
        try {
            data = parser.parse(raw);
        } catch (Exception e) {
            log.error("解析设备上报失败 source={} raw={}", source, raw, e);
            return null;
        }
        if (data == null || data.getHeader() == null || StrUtil.isBlank(data.getHeader().getDeviceId())) {
            log.warn("设备上报缺少有效数据 source={} raw={}", source, raw);
            return null;
        }
        try {
            deviceDataService.batchInsertDeviceData(data);
            savedCount.incrementAndGet();
        } catch (Exception e) {
            log.error("设备数据入库失败 deviceId={} source={}", data.getHeader().getDeviceId(), source, e);
            return null;
        }
        return new DeviceReportResult(buildReply("ack", data.getHeader().getDeviceId()), data.getHeader().getDeviceId());
    }

    private String buildReply(String type, String deviceId) {
        JSONObject json = new JSONObject();
        json.set("type", type);
        json.set("time", System.currentTimeMillis());
        if (StrUtil.isNotBlank(deviceId)) {
            json.set("deviceId", deviceId);
        }
        return json.toString();
    }

    public long getReceivedCount() {
        return receivedCount.get();
    }

    public long getSavedCount() {
        return savedCount.get();
    }
}