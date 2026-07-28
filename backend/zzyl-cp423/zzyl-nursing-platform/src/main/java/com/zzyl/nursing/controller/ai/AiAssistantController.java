package com.zzyl.nursing.controller.ai;

import com.zzyl.common.core.domain.R;
import com.zzyl.nursing.dto.ai.AiChatRequest;
import com.zzyl.nursing.service.ai.AiAssistantService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 万科养老AI助手Controller
 * <p>
 * 集成 Dify API，支持：
 * - 1.2.1 内部知识问答
 * - 1.2.2 查看养老院数据（老人基本信息/健康信息）
 * <p>
 * API Key 仅配置在后端 application.yml，前端不感知。
 *
 * @author alexis
 * @date 2026-07-28
 */
@Api(tags = "AI助手")
@RestController
@RequestMapping("/ai/assistant")
public class AiAssistantController {

    @Autowired
    private AiAssistantService aiAssistantService;

    /**
     * AI聊天接口
     * <p>
     * 支持两种能力：
     * 1. 内部知识问答 — 转发到 Dify API 调用知识库回答
     * 2. 查看养老院数据 — 识别意图后查询本地数据库
     */
    @ApiOperation("AI聊天")
    @PostMapping("/chat")
    public R<String> chat(@ApiParam("聊天请求") @RequestBody AiChatRequest request) {
        String reply = aiAssistantService.chat(request.getSessionId(), request.getMessage());
        return R.ok(reply);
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
     * 获取会话历史（预留接口）
     */
    @ApiOperation("获取会话历史")
    @GetMapping("/history/{sessionId}")
    public R<List<Map<String, String>>> getHistory(
            @ApiParam("会话ID") @PathVariable String sessionId) {
        // TODO: 从数据库或Redis获取历史记录
        return R.ok(Collections.emptyList());
    }
}
