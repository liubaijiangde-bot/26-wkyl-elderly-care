package com.zzyl.nursing.service.ai;

/**
 * AI助手服务接口
 */
public interface AiAssistantService {

    /**
     * 处理聊天消息
     *
     * @param sessionId 会话ID
     * @param message   用户消息
     * @return AI回复内容
     */
    String chat(String sessionId, String message);

    /**
     * 创建新会话
     *
     * @return 会话ID
     */
    String createSession();
}
