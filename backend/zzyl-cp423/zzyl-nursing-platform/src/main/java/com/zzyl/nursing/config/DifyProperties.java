package com.zzyl.nursing.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Dify AI 大模型配置属性
 *
 * @author alexis
 * @date 2026-07-28
 */
@Data
@Component
@ConfigurationProperties(prefix = "dify")
public class DifyProperties {

    /** API Key */
    private String apiKey;

    /** API 地址 */
    private String apiUrl;

    /** 请求超时（毫秒） */
    private int timeout = 60000;
}
