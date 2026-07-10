package com.zzyl.common.ai;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

/**
 * DeepSeek 大模型调用工具类
 * 使用 DeepSeek API（兼容 OpenAI 格式）进行对话
 *
 * @author alexis
 * @date 2026-07-10
 */
@Component
public class DeepSeekInvoker {

    private static final Logger log = LoggerFactory.getLogger(DeepSeekInvoker.class);

    @Autowired
    private DeepSeekProperties deepSeekProperties;

    /**
     * 调用大模型进行对话
     *
     * @param systemPrompt 系统提示词（角色设定）
     * @param userPrompt   用户输入
     * @return 模型返回的文本内容
     */
    public String chat(String systemPrompt, String userPrompt) {
        try {
            String apiKey = resolveApiKey();
            if (apiKey == null || apiKey.isEmpty()) {
                log.error("DeepSeek API Key 未配置，请设置环境变量 DEEPSEEK_API_KEY 或 deepseek.api-key");
                return "{\"error\": \"API Key 未配置\"}";
            }

            String requestBody = buildRequestBody(systemPrompt, userPrompt);
            String response = doHttpPost(deepSeekProperties.getApiUrl(), apiKey, requestBody);
            return parseResponse(response);
        } catch (Exception e) {
            log.error("调用 DeepSeek API 失败", e);
            return "{\"error\": \"调用AI服务失败: " + e.getMessage() + "\"}";
        }
    }

    /**
     * 简单单轮对话（无系统提示词）
     */
    public String chat(String userPrompt) {
        return chat("", userPrompt);
    }

    /**
     * 解析 API Key：优先从配置读取，否则从环境变量读取
     */
    private String resolveApiKey() {
        String key = deepSeekProperties.getApiKey();
        if (key != null && !key.isEmpty()) {
            return key;
        }
        return System.getenv("DEEPSEEK_API_KEY");
    }

    /**
     * 构建请求体 JSON
     */
    private String buildRequestBody(String systemPrompt, String userPrompt) {
        JSONObject body = new JSONObject();
        body.put("model", deepSeekProperties.getModel());
        body.put("temperature", deepSeekProperties.getTemperature());
        body.put("max_tokens", deepSeekProperties.getMaxTokens());

        JSONArray messages = new JSONArray();

        // 添加系统提示词
        if (systemPrompt != null && !systemPrompt.isEmpty()) {
            JSONObject systemMsg = new JSONObject();
            systemMsg.put("role", "system");
            systemMsg.put("content", systemPrompt);
            messages.add(systemMsg);
        }

        // 添加用户消息
        JSONObject userMsg = new JSONObject();
        userMsg.put("role", "user");
        userMsg.put("content", userPrompt);
        messages.add(userMsg);

        body.put("messages", messages);
        return body.toJSONString();
    }

    /**
     * 执行 HTTP POST 请求
     */
    private String doHttpPost(String apiUrl, String apiKey, String requestBody) throws Exception {
        URL url = new URL(apiUrl);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod("POST");
        connection.setRequestProperty("Content-Type", "application/json");
        connection.setRequestProperty("Authorization", "Bearer " + apiKey);
        connection.setConnectTimeout(deepSeekProperties.getTimeout());
        connection.setReadTimeout(deepSeekProperties.getTimeout());
        connection.setDoOutput(true);

        try {
            // 写入请求体
            try (OutputStream os = connection.getOutputStream()) {
                byte[] input = requestBody.getBytes(StandardCharsets.UTF_8);
                os.write(input, 0, input.length);
            }

            // 读取响应
            int status = connection.getResponseCode();
            if (status == 200) {
                try (Scanner scanner = new Scanner(connection.getInputStream(), StandardCharsets.UTF_8.name())) {
                    scanner.useDelimiter("\\A");
                    return scanner.hasNext() ? scanner.next() : "";
                }
            } else {
                String errorBody;
                try (Scanner scanner = new Scanner(connection.getErrorStream(), StandardCharsets.UTF_8.name())) {
                    scanner.useDelimiter("\\A");
                    errorBody = scanner.hasNext() ? scanner.next() : "";
                }
                log.error("DeepSeek API 返回错误: status={}, body={}", status, errorBody);
                throw new RuntimeException("DeepSeek API 错误: " + status + " - " + errorBody);
            }
        } finally {
            connection.disconnect();
        }
    }

    /**
     * 解析 DeepSeek API 返回的 JSON 响应
     */
    private String parseResponse(String responseJson) {
        try {
            JSONObject json = JSON.parseObject(responseJson);
            JSONArray choices = json.getJSONArray("choices");
            if (choices != null && !choices.isEmpty()) {
                JSONObject choice = choices.getJSONObject(0);
                JSONObject message = choice.getJSONObject("message");
                if (message != null) {
                    return message.getString("content");
                }
            }
            log.warn("DeepSeek 响应中未找到 choices 内容: {}", responseJson);
            return responseJson;
        } catch (Exception e) {
            log.error("解析 DeepSeek 响应失败", e);
            return responseJson;
        }
    }
}
