package com.zzyl.test;

import com.huaweicloud.sdk.core.exception.ConnectionException;
import com.huaweicloud.sdk.core.exception.RequestTimeoutException;
import com.huaweicloud.sdk.core.exception.ServiceResponseException;
import com.huaweicloud.sdk.iotda.v5.IoTDAClient;
import com.huaweicloud.sdk.iotda.v5.model.ListProductsRequest;
import com.huaweicloud.sdk.iotda.v5.model.ListProductsResponse;
import com.zzyl.RuoYiApplication;  // admin 模块的启动类
import com.zzyl.framework.config.IotClientConfig;
import com.zzyl.nursing.service.IDeviceService;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Slf4j
@SpringBootTest(classes = RuoYiApplication.class)
@Import(IotClientConfig.class)
public class IoTClientTest {

    @Autowired
    private IoTDAClient client;

    @Autowired
    private IDeviceService deviceService;

    @Test
    public void testListProducts() {
        ListProductsRequest request = new ListProductsRequest()
                .withLimit(10);

        try {
            ListProductsResponse response = client.listProducts(request);
            log.info("✅ 状态码：{}", response.getHttpStatusCode());
            log.info("✅ 产品数：{}", response.getProducts().size());
        } catch (ServiceResponseException e) {
            log.error("❌ API调用失败，状态码：{}，错误码：{}，错误信息：{}",
                    e.getHttpStatusCode(), e.getErrorCode(), e.getErrorMsg());
        } catch (ConnectionException e) {
            log.error("❌ 网络连接异常", e);
        } catch (RequestTimeoutException e) {
            log.error("❌ 请求超时", e);
        }
    }
    @Test
    public void testSyncProductList() {
        log.info("========== 开始测试同步产品列表 ==========");

        try {
            // 调用同步方法
            deviceService.syncProductList();
            log.info("✅ 产品列表同步成功！");

            // 可选：验证 Redis 中是否有数据
            // 如果你有 RedisCache 或 RedisTemplate，可以在这里查询验证

        } catch (Exception e) {
            log.error("❌ 产品列表同步失败", e);
        }

        log.info("========== 测试结束 ==========");
    }
}