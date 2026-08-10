package com.zzyl.nursing.service.ai;

/**
 * AI 流式输出回调
 * <p>
 * 后端将 LLM（Dify / DeepSeek）的流式输出归一化为增量事件，
 * 通过回调推送给上层（SseEmitter / 测试收集器），前端实现打字机效果。
 *
 * @author alexis
 * @date 2026-07-28
 */
public interface AiStreamCallback {

    /**
     * 增量文本（追加到当前回答末尾）
     */
    void onDelta(String content);

    /**
     * 状态提示（如"正在查询数据..."，用于工具调用等待期）
     */
    void onStatus(String text);

    /**
     * 错误信息（整轮对话失败时）
     */
    void onError(String message);

    /**
     * 对话结束
     */
    void onDone();
}