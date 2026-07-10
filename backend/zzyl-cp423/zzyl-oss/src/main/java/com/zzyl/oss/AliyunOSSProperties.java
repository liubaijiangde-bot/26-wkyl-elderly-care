package com.zzyl.oss;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "aliyun.oss")
public class AliyunOSSProperties {
    private String endpoint;
    private String bucketName;
    /** AccessKey ID（可选，不配置则从环境变量 OSS_ACCESS_KEY_ID 读取） */
    private String accessKeyId;
    /** AccessKey Secret（可选，不配置则从环境变量 OSS_ACCESS_KEY_SECRET 读取） */
    private String accessKeySecret;
}
