package com.wkyl.nursing.service.ai;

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

    /**
     * 流式对话：通过回调逐段推送 AI 回复（SSE 打字机效果）
     *
     * @param sessionId 会话ID
     * @param message   用户消息
     * @param callback  流式回调
     */
    void chatStream(String sessionId, String message, AiStreamCallback callback);
}
