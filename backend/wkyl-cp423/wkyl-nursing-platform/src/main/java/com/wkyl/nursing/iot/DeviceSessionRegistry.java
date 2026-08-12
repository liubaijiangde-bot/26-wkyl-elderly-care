package com.wkyl.nursing.iot;

import io.netty.channel.Channel;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * TCP 设备在线会话登记表（deviceId -> Channel），用于在线状态统计与状态接口展示。
 *
 * @author alexis
 * @date 2026-08-12
 */
@Component
public class DeviceSessionRegistry {

    private final Map<String, Channel> sessions = new ConcurrentHashMap<>();

    public void register(String deviceId, Channel channel) {
        if (deviceId != null && channel != null) {
            sessions.put(deviceId, channel);
        }
    }

    public void unregister(Channel channel) {
        if (channel != null) {
            sessions.entrySet().removeIf(entry -> entry.getValue() == channel);
        }
    }

    public boolean isOnline(String deviceId) {
        return deviceId != null && sessions.containsKey(deviceId);
    }

    public int onlineCount() {
        return sessions.size();
    }

    public List<String> onlineDeviceIds() {
        return new ArrayList<>(sessions.keySet());
    }
}