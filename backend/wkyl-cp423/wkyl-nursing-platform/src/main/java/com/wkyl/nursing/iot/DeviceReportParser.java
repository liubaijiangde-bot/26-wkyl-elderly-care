package com.wkyl.nursing.iot;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.wkyl.nursing.dto.IotMsgHeader;
import com.wkyl.nursing.dto.IotMsgNotifyData;
import com.wkyl.nursing.dto.IotMsgService;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 设备上报报文解析器。
 * <p>
 * 支持两种格式：
 * <ol>
 *   <li>华为云 IoTDA 全量格式：{@code notify_data.header + notify_data.body.services}</li>
 *   <li>本地网关简化格式：{@code {deviceId, productId, services:[{serviceId, properties, eventTime}]}}</li>
 * </ol>
 * 解析结果统一为 {@link IotMsgNotifyData}，直接复用现有 {@code batchInsertDeviceData} 持久化链路。
 *
 * @author alexis
 * @date 2026-08-12
 */
@Component
public class DeviceReportParser {

    /** 紧凑 UTC 格式：20260714T142908Z */
    private static final DateTimeFormatter COMPACT_UTC = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'");
    private static final DateTimeFormatter COMMON = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final ZoneId SHANGHAI = ZoneId.of("Asia/Shanghai");

    /** 心跳关键字 */
    private static final String[] HEARTBEAT_TYPES = {"ping", "heartbeat", "heart"};

    /**
     * 判断是否为心跳报文（TCP 长连接保活 / MQTT 测试消息）。
     */
    public boolean isHeartbeat(String raw) {
        if (StrUtil.isBlank(raw)) {
            return false;
        }
        String trimmed = raw.trim();
        for (String type : HEARTBEAT_TYPES) {
            if (type.equalsIgnoreCase(trimmed)) {
                return true;
            }
        }
        try {
            JSONObject json = JSONUtil.parseObj(trimmed);
            if (json == null) {
                return false;
            }
            String type = json.getStr("type");
            return type != null && java.util.Arrays.asList(HEARTBEAT_TYPES).contains(type.toLowerCase());
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 从报文中提取设备ID（用于在线设备登记）。
     */
    public String extractDeviceId(String raw) {
        if (StrUtil.isBlank(raw)) {
            return null;
        }
        try {
            JSONObject json = JSONUtil.parseObj(raw);
            if (json == null) {
                return null;
            }
            JSONObject notifyData = json.getJSONObject("notify_data");
            if (notifyData != null && notifyData.getJSONObject("header") != null) {
                return notifyData.getJSONObject("header").getStr("device_id");
            }
            return firstNotBlank(json.getStr("deviceId"), json.getStr("device_id"));
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 解析设备上报报文为统一的 {@link IotMsgNotifyData}；非数据报文（心跳/非法报文）返回 null。
     */
    public IotMsgNotifyData parse(String raw) {
        if (StrUtil.isBlank(raw)) {
            return null;
        }
        JSONObject json;
        try {
            json = JSONUtil.parseObj(raw);
        } catch (Exception e) {
            return null;
        }
        if (json == null) {
            return null;
        }
        // 1. 华为云 IoTDA 全量格式
        JSONObject notifyData = json.getJSONObject("notify_data");
        if (notifyData != null) {
            try {
                IotMsgNotifyData data = JSONUtil.toBean(notifyData, IotMsgNotifyData.class);
                return isValid(data) ? data : null;
            } catch (Exception e) {
                return null;
            }
        }
        // 2. 本地网关简化格式
        return parseSimplified(json);
    }

    private IotMsgNotifyData parseSimplified(JSONObject json) {
        String deviceId = firstNotBlank(json.getStr("deviceId"), json.getStr("device_id"));
        if (StrUtil.isBlank(deviceId)) {
            return null;
        }
        JSONArray servicesArray = json.getJSONArray("services");
        if (servicesArray == null || servicesArray.isEmpty()) {
            return null;
        }
        List<JSONObject> services = JSONUtil.toList(servicesArray, JSONObject.class);
        IotMsgNotifyData data = new IotMsgNotifyData();
        IotMsgHeader header = new IotMsgHeader();
        header.setDeviceId(deviceId);
        header.setProductId(firstNotBlank(json.getStr("productId"), json.getStr("product_id"), json.getStr("productKey")));
        header.setNodeId(firstNotBlank(json.getStr("nodeId"), json.getStr("node_id")));
        data.setHeader(header);

        IotMsgNotifyData.NotifyBody body = new IotMsgNotifyData.NotifyBody();
        List<IotMsgService> serviceList = new ArrayList<>();
        for (JSONObject svc : services) {
            IotMsgService service = new IotMsgService();
            service.setServiceId(firstNotBlank(svc.getStr("serviceId"), svc.getStr("service_id")));
            Map<String, Object> properties = new HashMap<>();
            JSONObject props = svc.getJSONObject("properties");
            if (props != null) {
                props.forEach(properties::put);
            }
            service.setProperties(properties);
            service.setEventTime(normalizeEventTime(firstNotBlank(svc.getStr("eventTime"), svc.getStr("event_time"))));
            serviceList.add(service);
        }
        body.setServices(serviceList);
        data.setBody(body);
        return data;
    }

    private boolean isValid(IotMsgNotifyData data) {
        return data != null && data.getHeader() != null && StrUtil.isNotBlank(data.getHeader().getDeviceId())
                && data.getBody() != null && data.getBody().getServices() != null
                && !data.getBody().getServices().isEmpty();
    }

    /**
     * 归一化为紧凑 UTC 格式（yyyyMMdd'T'HHmmss'Z'），供现有入库链路按 UTC 转 Asia/Shanghai。
     * <p>
     * 带 Z 的按 UTC 解析；带偏移的按偏移解析；其余按 Asia/Shanghai 本地时间解析后转 UTC。
     */
    private String normalizeEventTime(String raw) {
        if (StrUtil.isBlank(raw)) {
            return LocalDateTime.now(ZoneOffset.UTC).format(COMPACT_UTC);
        }
        String t = raw.trim();
        if (t.length() == 17 && t.endsWith("Z")) {
            return t;
        }
        try {
            if (t.endsWith("Z") || t.endsWith("z")) {
                LocalDateTime ldt = LocalDateTime.parse(trimMillis(t.substring(0, t.length() - 1)).replace('T', ' ').trim(), COMMON);
                return ldt.atZone(ZoneOffset.UTC).format(COMPACT_UTC);
            }
            if (t.indexOf('+') > 8) {
                OffsetDateTime odt = OffsetDateTime.parse(t);
                return odt.withOffsetSameInstant(ZoneOffset.UTC).format(COMPACT_UTC);
            }
            String base = trimMillis(t).replace('T', ' ').trim();
            if (base.contains("+")) {
                base = base.substring(0, base.indexOf('+'));
            }
            LocalDateTime ldt = LocalDateTime.parse(base, COMMON);
            return ldt.atZone(SHANGHAI).withZoneSameInstant(ZoneOffset.UTC).format(COMPACT_UTC);
        } catch (Exception e) {
            return LocalDateTime.now(ZoneOffset.UTC).format(COMPACT_UTC);
        }
    }

    private String trimMillis(String t) {
        int dot = t.indexOf('.');
        return dot >= 0 ? t.substring(0, dot) : t;
    }

    private String firstNotBlank(String... values) {
        for (String v : values) {
            if (StrUtil.isNotBlank(v)) {
                return v;
            }
        }
        return null;
    }
}