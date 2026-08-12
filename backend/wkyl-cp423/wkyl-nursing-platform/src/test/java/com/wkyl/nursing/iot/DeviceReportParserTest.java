package com.wkyl.nursing.iot;

import com.wkyl.nursing.dto.IotMsgNotifyData;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 设备上报解析器单元测试：华为云格式、本地简化格式、心跳、非法报文、时间归一化。
 */
class DeviceReportParserTest {

    private final DeviceReportParser parser = new DeviceReportParser();

    private static final String HUAWEI_JSON = "{\"resource\":\"device.property\",\"event\":\"report\","
            + "\"notify_data\":{\"header\":{\"device_id\":\"bed_001\",\"product_id\":\"pk_wkyl\"},"
            + "\"body\":{\"services\":[{\"service_id\":\"bed_services\","
            + "\"properties\":{\"HeartRate\":72,\"BodyTemp\":36.5},\"event_time\":\"20260714T142908Z\"}]}}}";

    private static final String SIMPLE_JSON = "{\"type\":\"report\",\"deviceId\":\"bed_002\",\"productId\":\"pk_wkyl\","
            + "\"services\":[{\"serviceId\":\"bed_services\","
            + "\"properties\":{\"HeartRate\":88},\"eventTime\":\"2026-08-12T10:30:00\"}]}";

    @Test
    void parseHuaweiStyleMessage() {
        IotMsgNotifyData data = parser.parse(HUAWEI_JSON);
        assertNotNull(data);
        assertEquals("bed_001", data.getHeader().getDeviceId());
        assertEquals("pk_wkyl", data.getHeader().getProductId());
        assertEquals(1, data.getBody().getServices().size());
        assertEquals(72, data.getBody().getServices().get(0).getProperties().get("HeartRate"));
        assertEquals("20260714T142908Z", data.getBody().getServices().get(0).getEventTime());
    }

    @Test
    void parseSimplifiedMessage() {
        IotMsgNotifyData data = parser.parse(SIMPLE_JSON);
        assertNotNull(data);
        assertEquals("bed_002", data.getHeader().getDeviceId());
        assertEquals(1, data.getBody().getServices().size());
        assertEquals(88, data.getBody().getServices().get(0).getProperties().get("HeartRate"));
    }

    @Test
    void simplifiedEventTimeConvertedToUtcCompact() {
        IotMsgNotifyData data = parser.parse(SIMPLE_JSON);
        // Asia/Shanghai 10:30 -> UTC 02:30，格式 yyyyMMdd'T'HHmmss'Z'
        assertEquals("20260812T023000Z", data.getBody().getServices().get(0).getEventTime());
    }

    @Test
    void isoWithOffsetParsedAsUtc() {
        String json = "{\"type\":\"report\",\"deviceId\":\"bed_004\","
                + "\"services\":[{\"serviceId\":\"s\",\"properties\":{\"HeartRate\":60},"
                + "\"eventTime\":\"2026-08-12T10:30:00+08:00\"}]}";
        IotMsgNotifyData data = parser.parse(json);
        assertNotNull(data);
        assertEquals("20260812T023000Z", data.getBody().getServices().get(0).getEventTime());
    }

    @Test
    void invalidJsonReturnsNull() {
        assertNull(parser.parse("{not-json"));
        assertNull(parser.parse(""));
        assertNull(parser.parse(null));
    }

    @Test
    void heartbeatPayloadReturnsNullData() {
        assertNull(parser.parse("{\"type\":\"heartbeat\"}"));
        assertNull(parser.parse("{\"type\":\"ping\"}"));
    }

    @Test
    void missingServicesReturnsNull() {
        assertNull(parser.parse("{\"type\":\"report\",\"deviceId\":\"bed_005\"}"));
    }

    @Test
    void isHeartbeatDetection() {
        assertTrue(parser.isHeartbeat("{\"type\":\"ping\"}"));
        assertTrue(parser.isHeartbeat("ping"));
        assertTrue(parser.isHeartbeat("heartbeat"));
        assertFalse(parser.isHeartbeat(SIMPLE_JSON));
        assertFalse(parser.isHeartbeat(null));
    }

    @Test
    void extractDeviceIdWorks() {
        assertEquals("bed_001", parser.extractDeviceId(HUAWEI_JSON));
        assertEquals("bed_002", parser.extractDeviceId(SIMPLE_JSON));
        assertNull(parser.extractDeviceId("{\"type\":\"ping\"}"));
        assertNull(parser.extractDeviceId(null));
    }
}