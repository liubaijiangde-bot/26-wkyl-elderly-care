package com.zzyl.nursing.controller.ai;

import com.zzyl.common.core.domain.R;
import com.zzyl.nursing.dto.ai.AiChatRequest;
import com.zzyl.nursing.dto.ai.AiChatResponse;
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
 * 中州养老AI助手Controller
 *
 * @author alexis
 * @date 2026-07-24
 */
@Api(tags = "AI助手")
@RestController
@RequestMapping("/ai/assistant")
public class AiAssistantController {

    @Autowired
    private AiAssistantService aiAssistantService;

    /**
     * AI聊天接口
     */
    @ApiOperation("AI聊天")
    @PostMapping("/chat")
    public R<AiChatResponse> chat(@ApiParam("聊天请求") @RequestBody AiChatRequest request) {
        String reply = aiAssistantService.chat(request.getSessionId(), request.getMessage());
        AiChatResponse response = new AiChatResponse(request.getSessionId(), reply);
        return R.ok(response);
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
