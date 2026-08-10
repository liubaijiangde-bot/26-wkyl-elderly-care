package com.wkyl.nursing.service.ai;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.wkyl.common.constant.CacheConstants;
import com.wkyl.common.ai.DeepSeekProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 基于大模型 Function Calling 的本地数据查询服务
 * <p>
 * 当 Dify 知识库不可用时，使用 DeepSeek 的 Function Calling 能力替代原先的关键词规则匹配：
 * 由大模型自主决定调用哪个本地查询函数（老人信息 / 健康评估 / 报警数据 / 数据概览），
 * 服务端执行函数拿到真实数据后回填给模型，再由模型生成自然语言回答，形成完整 Agent 闭环。
 * <p>
 * 特性：
 * - 流式输出（SSE）：模型 token 增量透传给前端，实现打字机效果
 * - 会话持久化：消息历史存 Redis List（无状态化，支持多实例水平扩展，重启不丢失）
 * <p>
 * 交互流程：
 * user → LLM 判断意图 → 返回 tool_calls → 服务端执行本地函数 → 返回 tool 结果
 *      → LLM 组织回答（流式） → 返回给用户
 *
 * @author alexis
 * @date 2026-07-28
 */
@Service
public class DeepSeekFunctionCallService {

    private static final Logger log = LoggerFactory.getLogger(DeepSeekFunctionCallService.class);

    /** 单轮对话中最多允许的连续工具调用轮数（防止死循环） */
    private static final int MAX_TOOL_CALL_ROUNDS = 5;

    /** 每个会话在 Redis 中保留的最大消息条数 */
    private static final int MAX_HISTORY_MESSAGES = 30;

    /** 会话历史过期时间（小时） */
    private static final long HISTORY_EXPIRE_HOURS = 24;

    /** 系统提示词 */
    private static final String SYSTEM_PROMPT = "你是一个养老院智能助手「万科养老助手」，负责回答关于养老院内部数据的问题。\n\n" +
            "你可以调用以下工具查询养老院数据库：\n" +
            "- query_dashboard_summary：查询养老院数据概览（老人总数、入住人数、健康评估、高风险老人等）\n" +
            "- query_elder_info：查询老人基本信息\n" +
            "- query_health_assessment：查询老人健康评估信息\n" +
            "- query_device_alert：查询智能设备报警数据\n\n" +
            "使用规则：\n" +
            "1. 当用户的问题涉及上述数据时，必须先调用对应工具获取真实数据，再根据工具返回结果组织回答，禁止凭空编造数据。\n" +
            "2. 如果用户查询老人信息但未提供姓名或身份证号，先礼貌询问，不要猜测。\n" +
            "3. 如果工具返回“未查询到”，如实告知用户，并建议补充更准确的信息。\n" +
            "4. 回答使用简洁的中文，条理清晰，可以适当使用 emoji 和列表，语气友好专业。\n" +
            "5. 如果问题与养老院数据无关（例如日常闲聊），直接自然回答即可。";

    @Autowired(required = false)
    private DeepSeekProperties deepSeekProperties;

    @Autowired
    private AiDataService aiDataService;

    @Autowired(required = false)
    private RedisTemplate<String, String> redisTemplate;

    /**
     * 非流式对话（兼容旧接口，内部通过流式回调聚合）
     *
     * @return 完整回答；未配置或调用失败时返回 null（由上层继续降级）
     */
    public String chat(String sessionId, String userMessage) {
        StringBuilder sb = new StringBuilder();
        boolean ok = chatStream(sessionId, userMessage, new AiStreamCallback() {
            @Override
            public void onDelta(String content) {
                sb.append(content);
            }

            @Override
            public void onStatus(String text) {
                // 非流式模式下忽略状态提示
            }

            @Override
            public void onError(String message) {
                // 失败时由上层降级处理
            }

            @Override
            public void onDone() {
            }
        });
        return ok && sb.length() > 0 ? sb.toString() : null;
    }

    /**
     * 流式对话：通过回调逐段推送模型输出（含工具调用闭环）
     *
     * @return true 表示本轮已产生回答；false 表示未配置或调用失败（上层继续降级）
     */
    public boolean chatStream(String sessionId, String userMessage, AiStreamCallback callback) {
        if (userMessage == null || userMessage.trim().isEmpty()) {
            return false;
        }
        if (!isConfigured()) {
            log.warn("DeepSeek 未配置，跳过 Function Calling [sessionId={}]", sessionId);
            return false;
        }
        String msg = userMessage.trim();
        List<Map<String, Object>> messages = loadHistory(sessionId);
        messages.add(message("user", msg));
        try {
            boolean answered = doStreamLoop(messages, callback);
            if (answered) {
                saveHistory(sessionId, messages);
            }
            log.info("Function Calling 回答完成 [sessionId={}, answered={}]", sessionId, answered);
            return answered;
        } catch (Exception e) {
            // 失败时不保存本轮消息，避免污染下轮上下文
            log.error("Function Calling 调用失败 [sessionId={}]", sessionId, e);
            return false;
        }
    }

    /**
     * 获取会话历史（仅用户与助手消息，过滤工具中间消息）
     */
    public List<Map<String, String>> getHistory(String sessionId) {
        List<Map<String, Object>> messages = loadHistory(sessionId);
        List<Map<String, String>> history = new ArrayList<>();
        for (Map<String, Object> msg : messages) {
            String role = String.valueOf(msg.get("role"));
            if ("tool".equals(role) || "system".equals(role) || msg.containsKey("tool_calls")) {
                continue;
            }
            Map<String, String> item = new LinkedHashMap<>();
            item.put("role", role);
            Object content = msg.get("content");
            item.put("content", content == null ? "[调用工具查询数据]" : String.valueOf(content));
            history.add(item);
        }
        return history;
    }

    /**
     * 清空指定会话（新建对话时调用）
     */
    public void clearSession(String sessionId) {
        try {
            if (redisTemplate != null) {
                redisTemplate.delete(messageHistoryKey(sessionId));
            }
            log.info("清空AI助手会话历史 [sessionId={}]", sessionId);
        } catch (Exception e) {
            log.warn("清空AI助手会话历史失败 [sessionId={}]", sessionId, e);
        }
    }

    // ==================== 对话主循环 ====================

    private boolean doStreamLoop(List<Map<String, Object>> messages, AiStreamCallback callback) throws Exception {
        for (int round = 0; round < MAX_TOOL_CALL_ROUNDS; round++) {
            StreamResult result = streamChatCompletions(messages, callback);

            // 模型未要求调用工具，直接返回内容
            if (result.answered) {
                if (result.content == null || result.content.isEmpty()) {
                    return false;
                }
                messages.add(message("assistant", result.content));
                return true;
            }

            // 把带 tool_calls 的 assistant 消息完整加入历史（后续请求需要）
            JSONObject assistantMsg = new JSONObject();
            assistantMsg.put("role", "assistant");
            assistantMsg.put("content", (Object) null);
            assistantMsg.put("tool_calls", buildToolCallsJson(result.toolCalls));
            messages.add(assistantMsg);

            // 执行工具并回填结果
            callback.onStatus("🔍 正在查询养老院数据，请稍候...");
            for (JSONObject toolCall : result.toolCalls) {
                String callId = toolCall.getString("id");
                String functionName = toolCall.getString("name");
                String arguments = toolCall.getString("arguments");
                log.info("执行工具 [name={}, args={}]", functionName, arguments);
                String toolResult = executeTool(functionName, arguments);
                messages.add(toolMessage(callId, toolResult));
            }
        }
        callback.onError("抱歉，查询过程有些复杂，请换个方式描述您的问题。");
        return false;
    }

    // ==================== DeepSeek 流式调用 ====================

    /**
     * 调用 DeepSeek Chat Completions API（OpenAI 兼容协议，stream=true）
     * <p>
     * 逐行解析 SSE 流：
     * - delta.content → 回调 onDelta（打字机效果）
     * - delta.tool_calls → 按 index 累加工具调用参数
     */
    private StreamResult streamChatCompletions(List<Map<String, Object>> messages, AiStreamCallback callback) throws Exception {
        List<Map<String, Object>> fullMessages = new ArrayList<>();
        fullMessages.add(message("system", SYSTEM_PROMPT));
        fullMessages.addAll(messages);

        JSONObject body = new JSONObject();
        body.put("model", deepSeekProperties.getModel());
        body.put("messages", fullMessages);
        body.put("tools", buildTools());
        body.put("tool_choice", "auto");
        body.put("temperature", deepSeekProperties.getTemperature());
        body.put("max_tokens", deepSeekProperties.getMaxTokens());
        body.put("stream", true);

        String url = deepSeekProperties.getApiUrl();
        String requestJson = JSON.toJSONString(body);
        log.debug("DeepSeek 流式请求 [url={}, body={}]", url, requestJson);

        HttpResponse response = HttpRequest.post(url)
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + deepSeekProperties.getApiKey())
                .header("Accept", "text/event-stream")
                .timeout(deepSeekProperties.getTimeout())
                .body(requestJson)
                .execute();

        if (response.getStatus() != 200) {
            String errorBody = response.body();
            response.close();
            log.error("DeepSeek HTTP {}: {}", response.getStatus(), errorBody);
            throw new RuntimeException("DeepSeek HTTP " + response.getStatus() + ": " + errorBody);
        }

        StringBuilder content = new StringBuilder();
        List<JSONObject> toolCalls = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(response.bodyStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.startsWith("data:")) {
                    continue;
                }
                String data = line.substring(5).trim();
                if (data.isEmpty() || "[DONE]".equals(data)) {
                    continue;
                }
                JSONObject chunk;
                try {
                    chunk = JSON.parseObject(data);
                } catch (Exception e) {
                    log.warn("SSE 解析失败: {}", line, e);
                    continue;
                }
                JSONObject error = chunk.getJSONObject("error");
                if (error != null) {
                    throw new RuntimeException("DeepSeek 流错误: " + error);
                }
                JSONArray choices = chunk.getJSONArray("choices");
                if (choices == null || choices.isEmpty()) {
                    continue;
                }
                JSONObject delta = choices.getJSONObject(0).getJSONObject("delta");
                if (delta == null) {
                    continue;
                }
                String deltaContent = delta.getString("content");
                if (deltaContent != null && !deltaContent.isEmpty()) {
                    content.append(deltaContent);
                    callback.onDelta(deltaContent);
                }
                JSONArray deltaToolCalls = delta.getJSONArray("tool_calls");
                if (deltaToolCalls != null) {
                    accumulateToolCalls(toolCalls, deltaToolCalls);
                }
            }
        } finally {
            response.close();
        }

        if (!toolCalls.isEmpty()) {
            return new StreamResult(false, null, toolCalls);
        }
        return new StreamResult(true, content.toString(), toolCalls);
    }

    /**
     * 累加流式 tool_calls 增量（按 index 合并 id/name/arguments）
     */
    private void accumulateToolCalls(List<JSONObject> toolCalls, JSONArray chunks) {
        for (int i = 0; i < chunks.size(); i++) {
            JSONObject chunk = chunks.getJSONObject(i);
            int index = chunk.getIntValue("index");
            while (toolCalls.size() <= index) {
                toolCalls.add(new JSONObject());
            }
            JSONObject target = toolCalls.get(index);
            if (chunk.getString("id") != null) {
                target.put("id", chunk.getString("id"));
            }
            if (chunk.getString("type") != null) {
                target.put("type", chunk.getString("type"));
            }
            JSONObject function = chunk.getJSONObject("function");
            if (function == null) {
                continue;
            }
            if (function.getString("name") != null) {
                target.put("name", function.getString("name"));
            }
            String arguments = function.getString("arguments");
            if (arguments != null) {
                String previous = target.getString("arguments");
                target.put("arguments", (previous == null ? "" : previous) + arguments);
            }
        }
    }

    /**
     * 将累加后的工具调用列表还原为 OpenAI 协议格式
     */
    private JSONArray buildToolCallsJson(List<JSONObject> toolCalls) {
        JSONArray array = new JSONArray();
        for (JSONObject toolCall : toolCalls) {
            JSONObject item = new JSONObject();
            item.put("id", toolCall.getString("id"));
            item.put("type", "function");
            JSONObject function = new JSONObject();
            function.put("name", toolCall.getString("name"));
            String arguments = toolCall.getString("arguments");
            function.put("arguments", arguments == null ? "{}" : arguments);
            item.put("function", function);
            array.add(item);
        }
        return array;
    }

    // ==================== Redis 会话历史 ====================

    private String messageHistoryKey(String sessionId) {
        return CacheConstants.AI_ASSISTANT_MESSAGE_HISTORY + sessionId;
    }

    /**
     * 从 Redis 加载会话历史，并清理损坏的 tool 消息序列
     */
    private List<Map<String, Object>> loadHistory(String sessionId) {
        List<Map<String, Object>> messages = new ArrayList<>();
        if (redisTemplate == null) {
            return messages;
        }
        try {
            List<String> jsons = redisTemplate.opsForList().range(messageHistoryKey(sessionId), 0, -1);
            if (jsons == null || jsons.isEmpty()) {
                return messages;
            }
            boolean allowTool = false;
            for (String json : jsons) {
                Map<String, Object> msg = JSON.parseObject(json);
                String role = String.valueOf(msg.get("role"));
                // 孤立 tool 消息（前置 assistant(tool_calls) 被裁剪）直接丢弃
                if ("tool".equals(role) && !allowTool) {
                    continue;
                }
                messages.add(msg);
                if ("assistant".equals(role) && msg.containsKey("tool_calls")) {
                    allowTool = true;
                } else if (!"tool".equals(role)) {
                    allowTool = false;
                }
            }
            // 丢弃没有 tool 回复的 assistant(tool_calls)（防止 API 校验失败）
            for (int i = 0; i < messages.size(); i++) {
                Map<String, Object> msg = messages.get(i);
                if ("assistant".equals(msg.get("role")) && msg.containsKey("tool_calls")) {
                    boolean hasToolReply = i + 1 < messages.size()
                            && "tool".equals(messages.get(i + 1).get("role"));
                    if (!hasToolReply) {
                        messages.remove(i);
                        i--;
                    }
                }
            }
            return messages;
        } catch (Exception e) {
            log.warn("读取 AI 会话历史失败 [sessionId={}]", sessionId, e);
            return new ArrayList<>();
        }
    }

    /**
     * 将会话历史保存到 Redis（List<JSON>，保留最近 N 条，TTL 24h）
     */
    private void saveHistory(String sessionId, List<Map<String, Object>> messages) {
        if (redisTemplate == null) {
            return;
        }
        try {
            List<String> jsons = messages.stream().map(JSON::toJSONString).collect(Collectors.toList());
            if (jsons.size() > MAX_HISTORY_MESSAGES) {
                jsons = new ArrayList<>(jsons.subList(jsons.size() - MAX_HISTORY_MESSAGES, jsons.size()));
            }
            String key = messageHistoryKey(sessionId);
            redisTemplate.delete(key);
            if (!jsons.isEmpty()) {
                redisTemplate.opsForList().rightPushAll(key, jsons);
                redisTemplate.expire(key, HISTORY_EXPIRE_HOURS, TimeUnit.HOURS);
            }
        } catch (Exception e) {
            log.warn("保存 AI 会话历史失败 [sessionId={}]", sessionId, e);
        }
    }

    // ==================== 工具定义与执行 ====================

    /**
     * 定义可供模型调用的工具（OpenAI function calling 协议）
     */
    private List<Map<String, Object>> buildTools() {
        List<Map<String, Object>> tools = new ArrayList<>();

        // 1. 数据概览
        tools.add(tool("query_dashboard_summary", "查询养老院数据概览：老人总数、入住中人数、健康评估记录数、高风险老人数。无需参数。",
                new JSONObject()));

        // 2. 老人基本信息
        JSONObject elderProps = new JSONObject();
        elderProps.put("name", stringProperty("老人姓名，例如：张三"));
        elderProps.put("idCardNo", stringProperty("老人身份证号"));
        tools.add(tool("query_elder_info", "按姓名或身份证号查询老人基本信息（姓名/性别/手机号/床位/入住状态）。name 与 idCardNo 至少填写一个。",
                elderProps));

        // 3. 健康评估信息
        JSONObject healthProps = new JSONObject();
        healthProps.put("elderName", stringProperty("老人姓名，例如：张三"));
        tools.add(tool("query_health_assessment", "按老人姓名查询健康评估信息（健康评分/风险等级/疾病风险/护理等级等）。",
                healthProps));

        // 4. 设备报警数据
        JSONObject alertProps = new JSONObject();
        alertProps.put("deviceName", stringProperty("设备名称或床位名称，例如：3号楼101床，不传则查询全部设备"));
        alertProps.put("functionId", stringProperty("功能标识，例如 HeartRate（心率）/ BodyTemperature（体温），不传则查询全部功能"));
        alertProps.put("status", new JSONObject().fluentPut("type", "integer")
                .fluentPut("description", "报警状态：0-待处理，1-已处理，不传则查询全部"));
        alertProps.put("limit", new JSONObject().fluentPut("type", "integer")
                .fluentPut("description", "返回条数，默认 5，最大 20"));
        tools.add(tool("query_device_alert", "查询智能床位/设备的报警记录（设备名称、报警原因、数据值、处理状态、时间等），用于回答设备报警相关问题。",
                alertProps));

        return tools;
    }

    private Map<String, Object> tool(String name, String description, JSONObject properties) {
        Map<String, Object> tool = new LinkedHashMap<>();
        tool.put("type", "function");
        Map<String, Object> function = new LinkedHashMap<>();
        function.put("name", name);
        function.put("description", description);
        JSONObject parameters = new JSONObject();
        parameters.put("type", "object");
        parameters.put("properties", properties);
        function.put("parameters", parameters);
        tool.put("function", function);
        return tool;
    }

    private JSONObject stringProperty(String description) {
        JSONObject property = new JSONObject();
        property.put("type", "string");
        property.put("description", description);
        return property;
    }

    /**
     * 执行模型选择的工具，返回查询结果文本
     */
    private String executeTool(String functionName, String arguments) {
        JSONObject args = (arguments == null || arguments.trim().isEmpty())
                ? new JSONObject()
                : JSON.parseObject(arguments);
        try {
            switch (functionName) {
                case "query_dashboard_summary":
                    return aiDataService.queryDashboardSummary();
                case "query_elder_info":
                    return aiDataService.queryElderBasicInfo(args.getString("name"), args.getString("idCardNo"));
                case "query_health_assessment":
                    return aiDataService.queryElderHealthInfo(args.getString("elderName"));
                case "query_device_alert":
                    return aiDataService.queryAlertData(args.getString("deviceName"), args.getString("functionId"),
                            args.getInteger("status"), args.getIntValue("limit", 5));
                default:
                    return "未知工具: " + functionName;
            }
        } catch (Exception e) {
            log.error("工具执行异常 [name={}, args={}]", functionName, arguments, e);
            return "工具执行失败: " + e.getMessage();
        }
    }

    // ==================== 工具方法 ====================

    private boolean isConfigured() {
        if (deepSeekProperties == null) {
            return false;
        }
        String apiKey = deepSeekProperties.getApiKey();
        String apiUrl = deepSeekProperties.getApiUrl();
        String model = deepSeekProperties.getModel();
        return apiKey != null && !apiKey.isEmpty()
                && apiUrl != null && !apiUrl.isEmpty()
                && model != null && !model.isEmpty();
    }

    private Map<String, Object> message(String role, String content) {
        Map<String, Object> msg = new LinkedHashMap<>();
        msg.put("role", role);
        msg.put("content", content);
        return msg;
    }

    private Map<String, Object> toolMessage(String toolCallId, String content) {
        Map<String, Object> msg = new LinkedHashMap<>();
        msg.put("role", "tool");
        msg.put("tool_call_id", toolCallId);
        msg.put("content", content);
        return msg;
    }

    /** 单轮流式响应结果 */
    private static class StreamResult {
        /** true=直接返回内容；false=需要执行工具 */
        final boolean answered;
        final String content;
        final List<JSONObject> toolCalls;

        StreamResult(boolean answered, String content, List<JSONObject> toolCalls) {
            this.answered = answered;
            this.content = content;
            this.toolCalls = toolCalls;
        }
    }
}