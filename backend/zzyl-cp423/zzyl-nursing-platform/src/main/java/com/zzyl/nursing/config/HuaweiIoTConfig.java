//package com.zzyl.nursing.config;
//
//import com.huaweicloud.sdk.core.auth.BasicCredentials;
//import com.huaweicloud.sdk.core.auth.ICredential;
//import com.huaweicloud.sdk.core.region.Region;
//import com.huaweicloud.sdk.iotda.v5.IoTDAClient;
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
///**
// * 华为云IoT客户端配置
// */
//@Configuration
//public class HuaweiIoTConfig {
//
//    @Value("${huaweicloud.iot.ak:}")
//    private String ak;
//
//    @Value("${huaweicloud.iot.sk:}")
//    private String sk;
//
//    @Value("${huaweicloud.iot.project-id:}")
//    private String projectId;
//
//    @Value("${huaweicloud.iot.region-id:cn-north-4}")
//    private String regionId;
//
//    @Value("${huaweicloud.iot.endpoint:}")
//    private String endpoint;
//
//    @Bean
//    public IoTDAClient ioTDAClient() {
//        // 1. 创建认证
//        ICredential auth = new BasicCredentials()
//                .withAk(ak)
//                .withSk(sk)
//                // 标准版/企业版需要衍生算法，基础版请删除下一行
//                .withDerivedPredicate(BasicCredentials.DEFAULT_DERIVED_PREDICATE)
//                .withProjectId(projectId);
//
//        // 2. 创建IoTDAClient
//        return IoTDAClient.newBuilder()
//                .withCredential(auth)
//                .withRegion(new Region(regionId, endpoint))
//                .build();
//    }
//}
