package com.wkyl.nursing.service.ai;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.wkyl.common.constant.CacheConstants;
import com.wkyl.nursing.config.DifyProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.OutputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * AI助手服务实现
 * <p>
 * 三层问答架构（逐层降级，保证任何情况下都有可用回答）：
 * ┌───────────────────────────────────────────────────────┐
 * │ Layer 1: Dify API（知识库问答 + Agent 工具调用）         │
 * │ Layer 2: DeepSeek Function Calling（本地数据查询）       │
 * │ Layer 3: 关键词规则匹配（最终兜底）                       │
 * └───────────────────────────────────────────────────────┘
 * <p>
 * 流式输出：Dify / DeepSeek 的 SSE 增量通过回调透传给前端（打字机效果）。
 * 会话管理：Dify conversationId 与 Function Calling 消息历史均存 Redis，
 * 服务无状态化，支持多实例水平扩展、重启不丢失。
 * <p>
 * 安全设计：API Key 仅在后端配置，前端零感知。
 *
 * @author alexis
 * @date 2026-07-28
 */
@Service
public class AiAssistantServiceImpl implements AiAssistantService {

    private static final Logger log = LoggerFactory.getLogger(AiAssistantServiceImpl.class);

    /** Dify conversationId 过期时间（小时） */
    private static final long DIFY_CONV_EXPIRE_HOURS = 24;

    @Autowired(required = false)
    private DifyProperties difyProperties;

    @Autowired
    private AiDataService aiDataService;

    @Autowired(required = false)
    private DeepSeekFunctionCallService deepSeekFunctionCallService;

    @Autowired(required = false)
    private RedisTemplate<String, String> redisTemplate;

    @Override
    public String chat(String sessionId, String message) {
        if (message == null || message.trim().isEmpty()) {
            return "您好！我是万科养老助手，请问有什么可以帮助您的？";
        }

        log.info("AI助手收到消息 [sessionId={}]: {}", sessionId, message);
        String msg = message.trim();

        // =========================================================
        // Layer 1: Dify API（知识库问答 + Agent 工具调用）
        // =========================================================
        String difyReply = streamDifySafely(sessionId, msg, null);
        if (difyReply != null && !difyReply.isEmpty()) {
            log.info("Dify返回回复 [sessionId={}, len={}]", sessionId, difyReply.length());
            return difyReply;
        }

        // =========================================================
        // Layer 2: DeepSeek Function Calling（本地数据查询）
        // =========================================================
        String fcReply = callFunctionCallingSafely(sessionId, msg);
        if (fcReply != null && !fcReply.isEmpty()) {
            log.info("Function Calling 返回回复 [sessionId={}, len={}]", sessionId, fcReply.length());
            return fcReply;
        }

        // =========================================================
        // Layer 3: 关键词规则匹配（最终兜底）
        // =========================================================
        log.info("Dify 与 Function Calling 均不可用，使用关键词规则兜底 [sessionId={}]", sessionId);
        return localDataQuery(msg);
    }

    /**
     * 流式对话：逐层尝试，把增量透传给回调
     */
    @Override
    public void chatStream(String sessionId, String message, AiStreamCallback callback) {
        if (message == null || message.trim().isEmpty()) {
            callback.onDelta("您好！我是万科养老助手，请问有什么可以帮助您的？");
            callback.onDone();
            return;
        }

        log.info("AI助手流式对话 [sessionId={}]: {}", sessionId, message);
        String msg = message.trim();

        // Layer 1: Dify（透传 SSE）
        String difyReply = streamDifySafely(sessionId, msg, callback);
        if (difyReply != null && !difyReply.isEmpty()) {
            log.info("Dify 流式回复完成 [sessionId={}, len={}]", sessionId, difyReply.length());
            callback.onDone();
            return;
        }

        // Layer 2: DeepSeek Function Calling（流式）
        if (deepSeekFunctionCallService != null
                && deepSeekFunctionCallService.chatStream(sessionId, msg, callback)) {
            log.info("Function Calling 流式回复完成 [sessionId={}]", sessionId);
            callback.onDone();
            return;
        }

        // Layer 3: 关键词规则匹配兜底（一次性返回）
        log.info("Dify 与 Function Calling 均不可用，使用关键词规则兜底 [sessionId={}]", sessionId);
        callback.onDelta(localDataQuery(msg));
        callback.onDone();
    }

    @Override
    public String createSession() {
        String sessionId = UUID.randomUUID().toString().replace("-", "");
        clearDifyConvId(sessionId);
        if (deepSeekFunctionCallService != null) {
            deepSeekFunctionCallService.clearSession(sessionId);
        }
        log.info("创建AI助手新会话: {}", sessionId);
        return sessionId;
    }

    // ==================== Dify 流式调用 ====================

    /**
     * 安全调用 Dify（捕获所有异常，不中断流程）
     */
    private String streamDifySafely(String sessionId, String query, AiStreamCallback callback) {
        if (difyProperties == null) {
            log.warn("DifyProperties Bean 未初始化，跳过 Dify 调用");
            return null;
        }
        String apiKey = difyProperties.getApiKey();
        String apiUrl = difyProperties.getApiUrl();
        if (apiKey == null || apiKey.isEmpty() || apiUrl == null || apiUrl.isEmpty()) {
            log.warn("Dify API Key 或 URL 未配置，跳过 Dify 调用");
            return null;
        }
        try {
            return streamDify(sessionId, query, callback);
        } catch (Exception e) {
            log.error("Dify API 调用失败: {}", e.getMessage(), e);
            return null;
        }
    }

    /**
     * 调用 Dify Chat Messages API（流式模式，增量透传）
     * <p>
     * - Agent Chat App：agent_message 事件，answer 为增量片段
     * - 普通 Chat App：message 事件，answer 为累计完整文本（只发增量部分）
     * - message_end 事件：携带 conversation_id，存 Redis 支持多轮上下文
     *
     * @return 完整回答（未产生内容时返回 null）
     */
    private String streamDify(String sessionId, String query, AiStreamCallback callback) throws Exception {
        String apiUrl = difyProperties.getApiUrl();
        String apiKey = difyProperties.getApiKey();
        int timeout = difyProperties.getTimeout();

        String urlStr = apiUrl.replaceAll("/+$", "") + "/chat-messages";
        String conversationId = loadDifyConvId(sessionId);
        String user = sessionId.length() > 20 ? sessionId.substring(0, 20) : sessionId;

        JSONObject body = new JSONObject();
        body.put("inputs", new JSONObject());
        body.put("query", query);
        body.put("response_mode", "streaming");         // Agent 模式仅支持 streaming
        body.put("conversation_id", conversationId);
        body.put("user", user);
        String requestBody = body.toJSONString();

        log.info("Dify 请求: POST {} | query={} | convId={}", urlStr, query, conversationId);

        URL url = URI.create(urlStr).toURL();
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setRequestProperty("Authorization", "Bearer " + apiKey);
        conn.setRequestProperty("Accept", "text/event-stream");
        conn.setDoOutput(true);
        conn.setConnectTimeout(timeout);
        conn.setReadTimeout(timeout);

        try (OutputStream os = conn.getOutputStream()) {
            os.write(requestBody.getBytes(StandardCharsets.UTF_8));
        }

        int responseCode = conn.getResponseCode();
        if (responseCode != 200) {
            String errorBody;
            try (Scanner scanner = new Scanner(conn.getErrorStream(), StandardCharsets.UTF_8.name())) {
                scanner.useDelimiter("\\A");
                errorBody = scanner.hasNext() ? scanner.next() : "";
            }
            log.error("Dify API HTTP {}: {}", responseCode, errorBody);
            try {
                JSONObject errJson = JSON.parseObject(errorBody);
                String errMsg = errJson.getString("message");
                if (errMsg != null && !errMsg.isEmpty()) {
                    throw new RuntimeException("Dify 错误: " + errMsg);
                }
            } catch (RuntimeException e) {
                throw e;
            } catch (Exception ignored) {
            }
            return null;
        }

        // ----- 读取 SSE 流，增量透传 -----
        StringBuilder accumulated = new StringBuilder();
        String newConvId = null;

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.startsWith("data: ")) {
                    continue;
                }
                String jsonStr = line.substring(6).trim();
                if (jsonStr.isEmpty()) {
                    continue;
                }
                try {
                    JSONObject event = JSON.parseObject(jsonStr);
                    String eventType = event.getString("event");

                    if ("agent_message".equals(eventType)) {
                        // Agent 模式：answer 为增量片段
                        String answerPart = event.getString("answer");
                        if (answerPart != null && !answerPart.isEmpty()) {
                            accumulated.append(answerPart);
                            if (callback != null) {
                                callback.onDelta(answerPart);
                            }
                        }
                    } else if ("message".equals(eventType)) {
                        // 普通模式：answer 为累计完整文本，只透传增量
                        String answer = event.getString("answer");
                        if (answer != null && !answer.isEmpty()) {
                            String delta = accumulated.length() == 0 || !answer.startsWith(accumulated.toString())
                                    ? answer
                                    : answer.substring(accumulated.length());
                            accumulated.setLength(0);
                            accumulated.append(answer);
                            if (callback != null && !delta.isEmpty()) {
                                callback.onDelta(delta);
                            }
                        }
                    } else if ("message_end".equals(eventType)) {
                        String cid = event.getString("conversation_id");
                        if (cid != null && !cid.isEmpty()) {
                            newConvId = cid;
                        }
                        break;
                    } else if ("error".equals(eventType)) {
                        String errMsg = event.getString("message");
                        log.error("Dify 流错误: {}", errMsg);
                        throw new RuntimeException("Dify 流错误: " + errMsg);
                    }
                    // "ping", "agent_thought" 等事件忽略
                } catch (RuntimeException e) {
                    throw e;
                } catch (Exception e) {
                    log.warn("SSE 解析失败: {}", line, e);
                }
            }
        }

        if (newConvId != null && !newConvId.isEmpty()) {
            saveDifyConvId(sessionId, newConvId);
        }

        String answer = accumulated.toString();
        log.info("Dify 回复完成 [len={}, convId={}]", answer.length(), newConvId);
        return answer.isEmpty() ? null : answer;
    }

    // ==================== Dify conversationId 存 Redis ====================

    private String difyConvKey(String sessionId) {
        return CacheConstants.AI_ASSISTANT_DIFY_CONV + sessionId;
    }

    private String loadDifyConvId(String sessionId) {
        try {
            if (redisTemplate == null) {
                return "";
            }
            String convId = redisTemplate.opsForValue().get(difyConvKey(sessionId));
            return convId == null ? "" : convId;
        } catch (Exception e) {
            log.warn("读取 Dify 会话ID失败 [sessionId={}]", sessionId, e);
            return "";
        }
    }

    private void saveDifyConvId(String sessionId, String convId) {
        try {
            if (redisTemplate != null) {
                redisTemplate.opsForValue().set(difyConvKey(sessionId), convId, DIFY_CONV_EXPIRE_HOURS, TimeUnit.HOURS);
            }
        } catch (Exception e) {
            log.warn("保存 Dify 会话ID失败 [sessionId={}]", sessionId, e);
        }
    }

    private void clearDifyConvId(String sessionId) {
        try {
            if (redisTemplate != null) {
                redisTemplate.delete(difyConvKey(sessionId));
            }
        } catch (Exception e) {
            log.warn("清除 Dify 会话ID失败 [sessionId={}]", sessionId, e);
        }
    }

    // ==================== Function Calling 调用 ====================

    /**
     * 安全调用 DeepSeek Function Calling（捕获所有异常，不中断流程）
     */
    private String callFunctionCallingSafely(String sessionId, String message) {
        if (deepSeekFunctionCallService == null) {
            log.warn("DeepSeekFunctionCallService Bean 未初始化，跳过 Function Calling");
            return null;
        }
        try {
            return deepSeekFunctionCallService.chat(sessionId, message);
        } catch (Exception e) {
            log.error("Function Calling 调用失败: {}", e.getMessage(), e);
            return null;
        }
    }

    // ==================== 本地数据查询降级 ====================

    /**
     * 关键词规则匹配兜底方案
     * <p>
     * 当 Dify 与 Function Calling 均不可用时，通过关键词匹配意图查询数据库，作为最终兜底。
     */
    private String localDataQuery(String message) {
        String msg = message.toLowerCase();

        // 问候
        if (containsAny(msg, "你好", "您好", "hi", "hello", "在吗", "早上好", "下午好")) {
            return "您好！我是万科养老助手 🤖\n\n" +
                    "我可以帮您：\n" +
                    "  📊 查看养老院数据概览\n" +
                    "  👴 查询老人基本信息\n" +
                    "  🏥 查询老人健康评估信息\n" +
                    "  📖 内部知识问答（Dify AI）\n\n" +
                    "请问您需要什么帮助？";
        }

        // 数据概览
        if (containsAny(msg, "概览", "统计", "总数", "总共", "多少老人", "多少位", "数据概况")) {
            return aiDataService.queryDashboardSummary();
        }

        // 老人基本信息
        if (containsAny(msg, "老人信息", "基本信息", "查老人", "老人情况", "老人资料", "老人名单")) {
            String name = extractName(message);
            return aiDataService.queryElderBasicInfo(name, null);
        }

        // 健康信息
        if (containsAny(msg, "健康", "评估", "体检", "风险", "疾病", "评分", "护理等级")) {
            String name = extractName(message);
            return aiDataService.queryElderHealthInfo(name);
        }

        // 入住/床位
        if (containsAny(msg, "入住", "床位", "房间", "床位")) {
            return "关于入住和床位信息，建议您：\n" +
                    "1️⃣ 在左侧菜单「养老管理 → 入住管理」查看详细记录\n" +
                    "2️⃣ 在「养老管理 → 房间管理」查看入住情况\n" +
                    "3️⃣ 告诉我具体老人姓名，我可以帮您查询入住状态";
        }

        // 护理相关
        if (containsAny(msg, "护理", "照护", "护工", "护理计划", "护理任务")) {
            return "护理管理相关信息：\n" +
                    "1️⃣ 「养老管理 → 护理管理」制定个性化护理方案\n" +
                    "2️⃣ 「养老管理 → 护理任务」查看执行情况\n" +
                    "3️⃣ 告诉我老人姓名，我可以查其护理等级和健康评估";
        }

        return "感谢您的提问！为了更好地帮助您，请尝试以下指令：\n\n" +
                "  📊 「数据概览」- 查看养老院统计\n" +
                "  👴 「查询 [姓名] 的信息」- 查老人基本信息\n" +
                "  🏥 「[姓名] 的健康评估」- 查健康信息\n" +
                "  📖 知识问答需连接 Dify AI 服务";
    }

    private boolean containsAny(String msg, String... keywords) {
        for (String kw : keywords) {
            if (msg.contains(kw)) return true;
        }
        return false;
    }

    /**
     * 从消息中提取老人姓名（中文字符 2-4 字）
     */
    private String extractName(String originalMsg) {
        String[] indicators = {"查询", "查找", "搜索", "查看", "找", "叫"};
        for (String indicator : indicators) {
            int idx = originalMsg.indexOf(indicator);
            if (idx >= 0) {
                String after = originalMsg.substring(idx + indicator.length()).trim();
                StringBuilder name = new StringBuilder();
                for (char c : after.toCharArray()) {
                    if (c >= 0x4E00 && c <= 0x9FFF) {
                        name.append(c);
                        if (name.length() >= 4) break;
                    } else if (name.length() >= 2) {
                        break;
                    } else if (name.length() > 0) {
                        break;
                    }
                }
                if (name.length() >= 2) return name.toString();
            }
        }
        return null;
    }
}