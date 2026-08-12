package com.wkyl.nursing.iot.netty;

import com.wkyl.nursing.iot.DeviceReportParser;
import com.wkyl.nursing.iot.DeviceSessionRegistry;
import com.wkyl.nursing.iot.service.DeviceMessageProcessor;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.timeout.IdleStateEvent;
import lombok.extern.slf4j.Slf4j;

/**
 * 设备 TCP 业务处理器：上报入库、ACK 回写、心跳保活（读空闲超时断开）、在线登记。
 *
 * @author alexis
 * @date 2026-08-12
 */
@Slf4j
public class DeviceChannelHandler extends SimpleChannelInboundHandler<String> {

    private final DeviceMessageProcessor processor;
    private final DeviceSessionRegistry registry;
    private final DeviceReportParser parser;

    public DeviceChannelHandler(DeviceMessageProcessor processor, DeviceSessionRegistry registry,
                                DeviceReportParser parser) {
        this.processor = processor;
        this.registry = registry;
        this.parser = parser;
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, String msg) {
        DeviceMessageProcessor.DeviceReportResult result = processor.process(msg, "tcp");
        if (result == null) {
            return;
        }
        if (result.getReply() != null) {
            ctx.writeAndFlush(IotFrameUtil.encode(result.getReply()));
        }
        String deviceId = result.getDeviceId() != null ? result.getDeviceId() : parser.extractDeviceId(msg);
        if (deviceId != null) {
            registry.register(deviceId, ctx.channel());
        }
    }

    @Override
    public void userEventTriggered(ChannelHandlerContext ctx, Object evt) throws Exception {
        if (evt instanceof IdleStateEvent) {
            log.info("设备连接读空闲超时，断开 remote={}", ctx.channel().remoteAddress());
            ctx.close();
        } else {
            super.userEventTriggered(ctx, evt);
        }
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        registry.unregister(ctx.channel());
        super.channelInactive(ctx);
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        log.error("TCP 链路异常 remote={}", ctx.channel().remoteAddress(), cause);
        ctx.close();
    }
}