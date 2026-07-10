package com.zzyl.common.ai;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * DeepSeek 大模型配置属性类
 *
 * @author alexis
 * @date 2026-07-10
 */
@Data
@Component
@ConfigurationProperties(prefix = "deepseek")
public class DeepSeekProperties {

    /** API 地址 */
    private String apiUrl = "https://api.deepseek.com/v1/chat/completions";

    /** API Key（可从环境变量 DEEPSEEK_API_KEY 获取） */
    private String apiKey;

    /** 模型名称 */
    private String model = "deepseek-chat";

    /** 温度参数 (0-2)，建议 0.7 */
    private double temperature = 0.7;

    /** 最大输出 tokens */
    private int maxTokens = 4096;

    /** 请求超时时间（毫秒） */
    private int timeout = 60000;
}
