package com.zzyl.nursing;

import com.huaweicloud.sdk.iotda.v5.IoTDAClient;
import com.huaweicloud.sdk.iotda.v5.model.ListProductsRequest;
import com.huaweicloud.sdk.iotda.v5.model.ListProductsResponse;
import com.zzyl.RuoYilApplication;  // ⚠️ 导入 admin 模块的启动类
import com.zzyl.nursing.config.HuaweiIoTConfig;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Slf4j
@SpringBootTest(classes = RuoYiApplication.class)  // ⚠️ 指定启动类
@Import(HuaweiIoTConfig.class)                    // 手动导入配置类
public class IoTClientTest {

    @Autowired
    private IoTDAClient client;

    @Test
    public void testListProducts() {
        ListProductsRequest request = new ListProductsRequest()
                .withLimit(10);

        ListProductsResponse response = client.listProducts(request);
        log.info("状态码：{}", response.getHttpStatusCode());
        log.info("产品数：{}", response.getProducts().size());
    }
}