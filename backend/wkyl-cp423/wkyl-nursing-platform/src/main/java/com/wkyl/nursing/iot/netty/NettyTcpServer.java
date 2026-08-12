package com.wkyl.nursing.iot.netty;

import com.wkyl.nursing.iot.DeviceReportParser;
import com.wkyl.nursing.iot.DeviceSessionRegistry;
import com.wkyl.nursing.iot.config.IotGatewayProperties;
import com.wkyl.nursing.iot.service.DeviceMessageProcessor;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.handler.codec.LengthFieldBasedFrameDecoder;
import io.netty.handler.codec.string.StringDecoder;
import io.netty.handler.timeout.IdleStateHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

/**
 * Netty TCP 设备接入网关。
 * <p>
 * 协议：4 字节大端长度头 + JSON 负载；内置粘包拆包（LengthFieldBasedFrameDecoder）、
 * 读空闲心跳检测（IdleStateHandler）、设备在线会话登记。
 *
 * @author alexis
 * @date 2026-08-12
 */
@Slf4j
@Component
public class NettyTcpServer implements ApplicationRunner {

    private final IotGatewayProperties properties;
    private final DeviceMessageProcessor processor;
    private final DeviceSessionRegistry registry;
    private final DeviceReportParser parser;

    private EventLoopGroup bossGroup;
    private EventLoopGroup workerGroup;
    private volatile Channel serverChannel;

    public NettyTcpServer(IotGatewayProperties properties, DeviceMessageProcessor processor,
                          DeviceSessionRegistry registry, DeviceReportParser parser) {
        this.properties = properties;
        this.processor = processor;
        this.registry = registry;
        this.parser = parser;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!properties.isTcpEnabled()) {
            log.info("Netty TCP 网关未启用（iot.gateway.tcp-enabled=false）");
            return;
        }
        start();
    }

    public synchronized void start() {
        bossGroup = new NioEventLoopGroup(properties.getTcpBossThreads());
        workerGroup = new NioEventLoopGroup(properties.getTcpWorkerThreads());
        try {
            ServerBootstrap bootstrap = new ServerBootstrap();
            bootstrap.group(bossGroup, workerGroup)
                    .channel(NioServerSocketChannel.class)
                    .option(ChannelOption.SO_BACKLOG, 128)
                    .childOption(ChannelOption.SO_KEEPALIVE, true)
                    .childOption(ChannelOption.TCP_NODELAY, true)
                    .childHandler(new ChannelInitializer<SocketChannel>() {
                        @Override
                        protected void initChannel(SocketChannel ch) {
                            ch.pipeline()
                                    .addLast(new IdleStateHandler(properties.getReaderIdleSeconds(), 0, 0, TimeUnit.SECONDS))
                                    .addLast(new LengthFieldBasedFrameDecoder(
                                            IotFrameUtil.MAX_FRAME_LENGTH, 0, 4, 0, 4))
                                    .addLast(new StringDecoder(StandardCharsets.UTF_8))
                                    .addLast(new DeviceChannelHandler(processor, registry, parser));
                        }
                    });
            ChannelFuture future = bootstrap.bind(properties.getTcpPort()).sync();
            serverChannel = future.channel();
            log.info("Netty IoT TCP 网关启动成功，监听端口={}，读空闲断开={}s",
                    properties.getTcpPort(), properties.getReaderIdleSeconds());
            serverChannel.closeFuture().addListener(f -> log.info("Netty IoT TCP 网关已停止"));
        } catch (Exception e) {
            log.error("Netty TCP 网关启动失败，端口={}", properties.getTcpPort(), e);
            stop();
        }
    }

    public synchronized void stop() {
        if (serverChannel != null) {
            serverChannel.close();
            serverChannel = null;
        }
        if (bossGroup != null) {
            bossGroup.shutdownGracefully();
            bossGroup = null;
        }
        if (workerGroup != null) {
            workerGroup.shutdownGracefully();
            workerGroup = null;
        }
    }

    public boolean isRunning() {
        return serverChannel != null && serverChannel.isActive();
    }
}