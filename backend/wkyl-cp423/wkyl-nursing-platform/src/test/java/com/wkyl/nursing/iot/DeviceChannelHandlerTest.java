package com.wkyl.nursing.iot;

import com.wkyl.nursing.iot.netty.DeviceChannelHandler;
import com.wkyl.nursing.iot.netty.IotFrameUtil;
import com.wkyl.nursing.iot.service.DeviceMessageProcessor;
import com.wkyl.nursing.service.IDeviceDataService;
import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.handler.codec.LengthFieldBasedFrameDecoder;
import io.netty.handler.codec.string.StringDecoder;
import io.netty.handler.timeout.IdleState;
import io.netty.handler.timeout.IdleStateEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

/**
 * Netty TCP 链路单元测试：使用 EmbeddedChannel 验证「长度头拆包 + 上报 ACK + 在线登记 + 心跳 + 空闲断开」。
 */
class DeviceChannelHandlerTest {

    private final IDeviceDataService deviceDataService = mock(IDeviceDataService.class);
    private final DeviceMessageProcessor processor =
            new DeviceMessageProcessor(new DeviceReportParser(), deviceDataService);
    private final DeviceSessionRegistry registry = new DeviceSessionRegistry();
    private EmbeddedChannel channel;

    @BeforeEach
    void setUp() {
        channel = new EmbeddedChannel(
                new LengthFieldBasedFrameDecoder(IotFrameUtil.MAX_FRAME_LENGTH, 0, 4, 0, 4),
                new StringDecoder(StandardCharsets.UTF_8),
                new DeviceChannelHandler(processor, registry, new DeviceReportParser()));
    }

    @Test
    void reportFrameRespondsWithAckAndRegistersDevice() {
        String report = "{\"type\":\"report\",\"deviceId\":\"bed_003\",\"productId\":\"pk_wkyl\","
                + "\"services\":[{\"serviceId\":\"bed_services\","
                + "\"properties\":{\"HeartRate\":80},\"eventTime\":\"2026-08-12T10:30:00\"}]}";
        channel.writeInbound(IotFrameUtil.encode(report));
        ByteBuf out = channel.readOutbound();
        assertNotNull(out);
        String reply = IotFrameUtil.decode(out);
        assertTrue(reply.contains("\"type\":\"ack\""));
        assertTrue(reply.contains("bed_003"));
        assertTrue(registry.isOnline("bed_003"));
    }

    @Test
    void heartbeatFrameRespondsWithPong() {
        channel.writeInbound(IotFrameUtil.encode("{\"type\":\"ping\"}"));
        ByteBuf out = channel.readOutbound();
        assertNotNull(out);
        assertTrue(IotFrameUtil.decode(out).contains("\"type\":\"pong\""));
    }

    @Test
    void idleEventClosesChannel() {
        channel.pipeline().fireUserEventTriggered(new TestIdleStateEvent(IdleState.READER_IDLE, true));
        assertFalse(channel.isActive());
    }

    @Test
    void invalidFrameIgnoredWithoutReply() {
        channel.writeInbound(IotFrameUtil.encode("not-json"));
        assertNull(channel.readOutbound());
    }

    /** IdleStateEvent 构造器为 protected，测试通过子类暴露 */
    private static final class TestIdleStateEvent extends IdleStateEvent {
        TestIdleStateEvent(IdleState state, boolean first) {
            super(state, first);
        }
    }

    @Test
    void twoFramesInOneWriteAreSplitByLengthPrefix() {
        // 模拟粘包：一次写入两帧，解码器应正确拆分为两条消息
        String report = "{\"type\":\"report\",\"deviceId\":\"bed_006\",\"productId\":\"pk_wkyl\","
                + "\"services\":[{\"serviceId\":\"bed_services\","
                + "\"properties\":{\"HeartRate\":75},\"eventTime\":\"2026-08-12T10:30:00\"}]}";
        ByteBuf combined = channel.alloc().buffer();
        combined.writeBytes(IotFrameUtil.encode(report));
        combined.writeBytes(IotFrameUtil.encode("{\"type\":\"ping\"}"));
        channel.writeInbound(combined);
        ByteBuf first = channel.readOutbound();
        ByteBuf second = channel.readOutbound();
        assertNotNull(first);
        assertNotNull(second);
        assertTrue(IotFrameUtil.decode(first).contains("\"type\":\"ack\""));
        assertTrue(IotFrameUtil.decode(second).contains("\"type\":\"pong\""));
    }
}