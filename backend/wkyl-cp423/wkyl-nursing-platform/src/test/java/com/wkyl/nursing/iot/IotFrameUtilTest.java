package com.wkyl.nursing.iot;

import com.wkyl.nursing.iot.netty.IotFrameUtil;
import io.netty.buffer.ByteBuf;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * TCP 帧编解码工具单元测试：4 字节大端长度头 + UTF-8 负载。
 */
class IotFrameUtilTest {

    @Test
    void encodeProducesLengthPrefixedFrame() {
        ByteBuf buf = IotFrameUtil.encode("hello");
        assertEquals(4 + 5, buf.readableBytes());
        assertEquals(5, buf.readInt());
        assertEquals("hello", buf.toString(StandardCharsets.UTF_8));
    }

    @Test
    void decodeRoundTrip() {
        String payload = "{\"type\":\"ack\"}";
        assertEquals(payload, IotFrameUtil.decode(IotFrameUtil.encode(payload)));
    }
}