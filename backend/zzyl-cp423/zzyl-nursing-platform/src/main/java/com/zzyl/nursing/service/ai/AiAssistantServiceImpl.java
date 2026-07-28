package com.zzyl.nursing.service.ai;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.zzyl.nursing.config.DifyProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Scanner;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * AI助手服务实现
 * <p>
 * 两层问答架构：
 * ┌─────────────────────────────────────────────────┐
 * │ Layer 1: Dify API（知识库问答 + Agent 工具调用）  │
 * │ Layer 2: 本地数据查询（老人信息/健康信息）          │
 * └─────────────────────────────────────────────────┘
 * <p>
 * 需求覆盖：
 * - 1.2.1 内部知识问答 → Dify Agent 应用智能回答
 * - 1.2.2 查看养老院数据 → AiDataService 本地查询降级
 * <p>
 * 安全设计：API Key 仅在后端配置，前端零感知。
 *
 * @author alexis
 * @date 2026-07-28
 */
@Service
public class AiAssistantServiceImpl implements AiAssistantService {

    private static final Logger log = LoggerFactory.getLogger(AiAssistantServiceImpl.class);

    @Autowired(required = false)
    private DifyProperties difyProperties;

    @Autowired
    private AiDataService aiDataService;

    /** 会话存储: sessionId -> Dify conversationId */
    private final Map<String, String> difyConversationMap = new ConcurrentHashMap<>();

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
        String difyReply = callDifyApiSafely(sessionId, msg);
        if (difyReply != null && !difyReply.isEmpty()) {
            log.info("Dify返回回复 [sessionId={}, len={}]", sessionId, difyReply.length());
            return difyReply;
        }

        // =========================================================
        // Layer 2: 本地数据查询降级
        // =========================================================
        log.info("Dify API 不可用或未配置，使用本地数据查询降级 [sessionId={}]", sessionId);
        return localDataQuery(msg);
    }

    @Override
    public String createSession() {
        String sessionId = UUID.randomUUID().toString().replace("-", "");
        difyConversationMap.put(sessionId, "");
        log.info("创建AI助手新会话: {}", sessionId);
        return sessionId;
    }

    // ==================== Dify API 调用 ====================

    /**
     * 安全调用 Dify API（捕获所有异常，不中断流程）
     */
    private String callDifyApiSafely(String sessionId, String message) {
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
            return callDifyApi(sessionId, message);
        } catch (Exception e) {
            log.error("Dify API 调用失败: {}", e.getMessage(), e);
            return null;
        }
    }

    /**
     * 调用 Dify Chat Messages API（流式模式 → 后端拼接为完整回复）
     * <p>
     * Agent Chat App 仅支持 streaming 模式。
     * 后端读取 SSE 流，拼接 agent_message 事件的 answer 字段后返回。
     * <p>
     * POST /v1/chat-messages
     * Authorization: Bearer {api-key}
     */
    private String callDifyApi(String sessionId, String query) throws Exception {
        String apiUrl = difyProperties.getApiUrl();
        String apiKey = difyProperties.getApiKey();
        int timeout = difyProperties.getTimeout();

        String urlStr = apiUrl.replaceAll("/+$", "") + "/chat-messages";
        String conversationId = difyConversationMap.getOrDefault(sessionId, "");
        String user = sessionId.length() > 20 ? sessionId.substring(0, 20) : sessionId;

        // 构建请求体
        JSONObject body = new JSONObject();
        body.put("inputs", new JSONObject());
        body.put("query", query);
        body.put("response_mode", "streaming");         // Agent 模式仅支持 streaming
        body.put("conversation_id", conversationId);
        body.put("user", user);
        String requestBody = body.toJSONString();

        log.info("Dify 请求: POST {} | query={} | convId={}", urlStr, query, conversationId);

        // 发送 HTTP POST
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

        // 非 200 读错误流
        if (responseCode != 200) {
            String errorBody;
            try (Scanner scanner = new Scanner(conn.getErrorStream(), StandardCharsets.UTF_8.name())) {
                scanner.useDelimiter("\\A");
                errorBody = scanner.hasNext() ? scanner.next() : "";
            }
            log.error("Dify API HTTP {}: {}", responseCode, errorBody);
            // 解析错误 JSON 给出友好信息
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

        // ----- 读取 SSE 流，拼接 answer -----
        StringBuilder fullAnswer = new StringBuilder();
        String newConvId = null;

        try (java.io.BufferedReader reader = new java.io.BufferedReader(
                new java.io.InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("data: ")) {
                    String jsonStr = line.substring(6).trim();
                    if (jsonStr.isEmpty()) continue;

                    try {
                        JSONObject event = JSON.parseObject(jsonStr);
                        String eventType = event.getString("event");

                        // Agent Chat App → agent_message | 普通 Chat → message
                        if ("message".equals(eventType) || "agent_message".equals(eventType)) {
                            String answerPart = event.getString("answer");
                            if (answerPart != null) {
                                fullAnswer.append(answerPart);
                            }
                            String cid = event.getString("conversation_id");
                            if (cid != null && !cid.isEmpty()) {
                                newConvId = cid;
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
                        // "ping", "agent_thought" → 忽略
                    } catch (RuntimeException e) {
                        throw e;
                    } catch (Exception e) {
                        log.warn("SSE 解析失败: {}", line, e);
                    }
                }
            }
        }

        if (newConvId != null && !newConvId.isEmpty()) {
            difyConversationMap.put(sessionId, newConvId);
        }

        String answer = fullAnswer.toString();
        log.info("Dify 回复完成 [len={}, convId={}]", answer.length(), newConvId);
        return answer.isEmpty() ? null : answer;
    }

    // ==================== 本地数据查询降级 ====================

    /**
     * 本地数据查询降级方案
     * <p>
     * 当 Dify API 不可用时，通过关键词匹配意图查询数据库。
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
            return aiDataService.queryElderBasicInfo(name);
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
