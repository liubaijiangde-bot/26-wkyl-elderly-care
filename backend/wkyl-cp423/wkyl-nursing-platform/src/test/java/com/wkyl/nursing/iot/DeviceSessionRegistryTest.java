package com.wkyl.nursing.iot;

import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 在线设备登记表单元测试：注册、注销、在线判断与数量统计。
 */
class DeviceSessionRegistryTest {

    @Test
    void registerUnregisterAndCount() {
        DeviceSessionRegistry registry = new DeviceSessionRegistry();
        EmbeddedChannel ch1 = new EmbeddedChannel();
        EmbeddedChannel ch2 = new EmbeddedChannel();

        registry.register("bed_a", ch1);
        registry.register("bed_b", ch2);
        assertEquals(2, registry.onlineCount());
        assertTrue(registry.isOnline("bed_a"));
        assertTrue(registry.isOnline("bed_b"));

        registry.unregister(ch1);
        assertEquals(1, registry.onlineCount());
        assertFalse(registry.isOnline("bed_a"));
        assertTrue(registry.isOnline("bed_b"));
        assertEquals(1, registry.onlineDeviceIds().size());
    }

    @Test
    void registerNullIsIgnored() {
        DeviceSessionRegistry registry = new DeviceSessionRegistry();
        registry.register(null, new EmbeddedChannel());
        registry.register("bed_c", null);
        assertEquals(0, registry.onlineCount());
    }
}