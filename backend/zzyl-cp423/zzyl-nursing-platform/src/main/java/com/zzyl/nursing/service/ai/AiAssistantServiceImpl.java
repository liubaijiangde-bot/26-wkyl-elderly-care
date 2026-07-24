package com.zzyl.nursing.service.ai;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * AI助手服务实现
 * <p>
 * TODO: 接入实际的AI大模型API（如OpenAI、阿里通义千问、百度文心一言等）
 */
@Service
public class AiAssistantServiceImpl implements AiAssistantService {

    private static final Logger log = LoggerFactory.getLogger(AiAssistantServiceImpl.class);

    /**
     * 模拟会话存储（生产环境应替换为Redis）
     */
    private final Map<String, StringBuffer> sessionStore = new ConcurrentHashMap<>();

    /**
     * 模拟AI回复模板
     */
    private static final String[] GREETINGS = {
        "您好！我是中州养老助手，很高兴为您服务。",
        "请问有什么可以帮助您的吗？",
        "欢迎使用中州养老系统，我将竭诚为您解答问题。"
    };

    @Override
    public String chat(String sessionId, String message) {
        // 获取或创建会话上下文
        StringBuffer context = sessionStore.computeIfAbsent(sessionId, k -> new StringBuffer());

        // 记录用户消息到上下文
        context.append("用户: ").append(message).append("\n");

        log.info("AI助手收到消息 [sessionId={}]: {}", sessionId, message);

        // =========================================================
        // TODO: 接入实际AI大模型
        // 示例 - 调用HTTP API:
        //   String reply = aiApiClient.sendMessage(sessionId, context.toString());
        // =========================================================

        // 临时返回模拟回复
        String reply = generateMockReply(message);

        // 记录AI回复到上下文
        context.append("AI: ").append(reply).append("\n");

        return reply;
    }

    @Override
    public String createSession() {
        String sessionId = UUID.randomUUID().toString().replace("-", "");
        sessionStore.put(sessionId, new StringBuffer());
        log.info("创建AI助手新会话: {}", sessionId);
        return sessionId;
    }

    /**
     * 生成模拟回复（仅供开发测试，正式使用时请接入真实AI模型）
     */
    private String generateMockReply(String message) {
        if (message.contains("你好") || message.contains("您好") || message.contains("hi")) {
            return GREETINGS[(int) (Math.random() * GREETINGS.length)];
        }
        if (message.contains("老人") || message.contains("长者")) {
            return "关于老人信息，您可以在左侧菜单「养老管理」-「老人管理」中查看和编辑老人档案。如需查询具体老人，请提供老人姓名或身份证号。";
        }
        if (message.contains("入住")) {
            return "入住办理功能位于「养老管理」-「入住管理」。您可以在此进行入住申请、合同签订和床位分配等操作。";
        }
        if (message.contains("护理") || message.contains("照护")) {
            return "护理计划管理功能位于「养老管理」-「护理管理」。您可以制定个性化的护理方案、查看护理任务执行情况。";
        }
        if (message.contains("房间") || message.contains("床位")) {
            return "房间和床位管理在「养老管理」-「房间管理」中。您可以查看各楼层房间的入住情况、进行床位分配和调整。";
        }
        if (message.contains("健康") || message.contains("评估")) {
            return "健康评估功能位于「养老管理」-「健康评估」。系统支持定期对老人进行健康状况评估，并记录评估结果。";
        }
        if (message.contains("设备") || message.contains("iot")) {
            return "智能设备管理在「养老管理」-「设备管理」中。您可以查看已接入的IoT设备数据，包括紧急呼叫、体征监测等。";
        }
        return "感谢您的提问。关于\"" + message + "\"的问题，我正在查询相关知识库。如需更详细的帮助，请联系系统管理员或拨打技术支持电话。";
    }
}
