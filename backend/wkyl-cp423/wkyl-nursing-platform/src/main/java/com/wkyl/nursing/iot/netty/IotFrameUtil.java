package com.wkyl.nursing.iot.netty;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

import java.nio.charset.StandardCharsets;

/**
 * IoT TCP 帧编解码工具：4 字节大端长度头 + UTF-8 JSON 负载。
 * <p>
 * 与 {@code LengthFieldBasedFrameDecoder(maxFrameLength, 0, 4, 0, 4)} 配合，
 * 解决 TCP 粘包/半包问题。
 *
 * @author alexis
 * @date 2026-08-12
 */
public final class IotFrameUtil {

    /** 单帧最大长度：1MB */
    public static final int MAX_FRAME_LENGTH = 1024 * 1024;

    private IotFrameUtil() {
    }

    /**
     * 编码：长度头(4字节大端) + 负载
     */
    public static ByteBuf encode(String payload) {
        byte[] bytes = payload.getBytes(StandardCharsets.UTF_8);
        ByteBuf buf = Unpooled.buffer(4 + bytes.length);
        buf.writeInt(bytes.length);
        buf.writeBytes(bytes);
        return buf;
    }

    /**
     * 解码：读取帧内容为字符串（测试/工具方法）
     */
    public static String decode(ByteBuf buf) {
        if (buf.readableBytes() < 4) {
            return "";
        }
        buf.readInt();
        byte[] bytes = new byte[buf.readableBytes()];
        buf.readBytes(bytes);
        return new String(bytes, StandardCharsets.UTF_8);
    }
}