package com.wkyl.nursing.iot;

import cn.hutool.json.JSONUtil;
import com.wkyl.nursing.iot.service.DeviceMessageProcessor;
import com.wkyl.nursing.service.IDeviceDataService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * 设备上报统一处理服务单元测试：入库联动、心跳 pong、非法报文忽略、计数。
 */
class DeviceMessageProcessorTest {

    private final IDeviceDataService deviceDataService = mock(IDeviceDataService.class);
    private final DeviceMessageProcessor processor =
            new DeviceMessageProcessor(new DeviceReportParser(), deviceDataService);

    private static final String SIMPLE_JSON = "{\"type\":\"report\",\"deviceId\":\"bed_002\",\"productId\":\"pk_wkyl\","
            + "\"services\":[{\"serviceId\":\"bed_services\","
            + "\"properties\":{\"HeartRate\":88},\"eventTime\":\"2026-08-12T10:30:00\"}]}";

    @Test
    void reportPersistsAndReturnsAck() {
        DeviceMessageProcessor.DeviceReportResult result = processor.process(SIMPLE_JSON, "tcp");
        assertNotNull(result);
        assertEquals("ack", JSONUtil.parseObj(result.getReply()).getStr("type"));
        assertEquals("bed_002", result.getDeviceId());
        verify(deviceDataService).batchInsertDeviceData(any());
    }

    @Test
    void heartbeatReturnsPongWithoutPersistence() {
        DeviceMessageProcessor.DeviceReportResult result = processor.process("{\"type\":\"ping\"}", "mqtt");
        assertNotNull(result);
        assertEquals("pong", JSONUtil.parseObj(result.getReply()).getStr("type"));
        assertNull(result.getDeviceId());
        verify(deviceDataService, never()).batchInsertDeviceData(any());
    }

    @Test
    void invalidPayloadReturnsNull() {
        assertNull(processor.process("not-json", "tcp"));
        verify(deviceDataService, never()).batchInsertDeviceData(any());
    }

    @Test
    void emptyPayloadReturnsNull() {
        assertNull(processor.process("", "tcp"));
        verify(deviceDataService, never()).batchInsertDeviceData(any());
    }

    @Test
    void countsReceivedAndSaved() {
        processor.process(SIMPLE_JSON, "tcp");
        processor.process(SIMPLE_JSON, "mqtt");
        processor.process("{\"type\":\"ping\"}", "tcp");
        assertEquals(3, processor.getReceivedCount());
        assertEquals(2, processor.getSavedCount());
    }
}