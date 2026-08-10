package com.wkyl.nursing.controller.ai;

import com.alibaba.fastjson2.JSONObject;
import com.wkyl.common.core.domain.R;
import com.wkyl.nursing.dto.ai.AiChatRequest;
import com.wkyl.nursing.service.ai.AiAssistantService;
import com.wkyl.nursing.service.ai.AiStreamCallback;
import com.wkyl.nursing.service.ai.DeepSeekFunctionCallService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 万科养老AI助手Controller
 * <p>
 * 支持两种对话模式：
 * - POST /chat：普通 JSON 返回（兼容非流式客户端）
 * - POST /chat/stream：SSE 流式返回（打字机效果）
 * <p>
 * 能力：内部知识问答（Dify）+ 养老院数据查询（Function Calling）。
 * API Key 仅配置在后端，前端不感知。
 *
 * @author alexis
 * @date 2026-07-28
 */
@Api(tags = "AI助手")
@RestController
@RequestMapping("/ai/assistant")
public class AiAssistantController {

    private static final Logger log = LoggerFactory.getLogger(AiAssistantController.class);

    /** SSE 工作线程池（避免阻塞 Servlet 请求线程） */
    private static final ExecutorService STREAM_EXECUTOR = Executors.newFixedThreadPool(4, r -> {
        Thread t = new Thread(r, "ai-stream-worker");
        t.setDaemon(true);
        return t;
    });

    @Autowired
    private AiAssistantService aiAssistantService;

    @Autowired(required = false)
    private DeepSeekFunctionCallService deepSeekFunctionCallService;

    /**
     * AI聊天接口（非流式）
     */
    @ApiOperation("AI聊天")
    @PostMapping("/chat")
    public R<String> chat(@ApiParam("聊天请求") @RequestBody AiChatRequest request) {
        String reply = aiAssistantService.chat(request.getSessionId(), request.getMessage());
        return R.ok(reply);
    }

    /**
     * AI聊天接口（SSE 流式，打字机效果）
     */
    @ApiOperation("AI聊天（SSE流式）")
    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chatStream(@ApiParam("聊天请求") @RequestBody AiChatRequest request) {
        SseEmitter emitter = new SseEmitter(120_000L);
        STREAM_EXECUTOR.execute(() -> {
            try {
                aiAssistantService.chatStream(request.getSessionId(), request.getMessage(), new SseStreamCallback(emitter));
            } catch (Exception e) {
                log.error("AI 流式对话异常 [sessionId={}]", request.getSessionId(), e);
                sendEvent(emitter, "error", "服务暂时不可用，请稍后再试。");
            } finally {
                emitter.complete();
            }
        });
        emitter.onTimeout(() -> emitter.complete());
        emitter.onError(t -> emitter.complete());
        return emitter;
    }

    /**
     * 创建新会话
     */
    @ApiOperation("创建新会话")
    @PostMapping("/session")
    public R<String> createSession() {
        String sessionId = aiAssistantService.createSession();
        return R.ok(sessionId);
    }

    /**
     * 获取会话历史
     */
    @ApiOperation("获取会话历史")
    @GetMapping("/history/{sessionId}")
    public R<List<Map<String, String>>> getHistory(
            @ApiParam("会话ID") @PathVariable String sessionId) {
        if (deepSeekFunctionCallService == null) {
            return R.ok(Collections.emptyList());
        }
        return R.ok(deepSeekFunctionCallService.getHistory(sessionId));
    }

    /**
     * 把 AiStreamCallback 事件适配为 SSE 消息
     * <p>
     * 协议：每条 SSE 为 data: {"type":"delta|status|error|done","content":"..."}
     */
    private static class SseStreamCallback implements AiStreamCallback {

        private final SseEmitter emitter;

        SseStreamCallback(SseEmitter emitter) {
            this.emitter = emitter;
        }

        @Override
        public void onDelta(String content) {
            sendEvent(emitter, "delta", content);
        }

        @Override
        public void onStatus(String text) {
            sendEvent(emitter, "status", text);
        }

        @Override
        public void onError(String message) {
            sendEvent(emitter, "error", message);
        }

        @Override
        public void onDone() {
            sendEvent(emitter, "done", "");
        }
    }

    private static void sendEvent(SseEmitter emitter, String type, String content) {
        try {
            JSONObject payload = new JSONObject();
            payload.put("type", type);
            payload.put("content", content == null ? "" : content);
            emitter.send(SseEmitter.event().name("message")
                    .data(payload.toJSONString(), MediaType.APPLICATION_JSON));
        } catch (Exception e) {
            log.warn("SSE 发送失败 [type={}]", type, e);
        }
    }
}