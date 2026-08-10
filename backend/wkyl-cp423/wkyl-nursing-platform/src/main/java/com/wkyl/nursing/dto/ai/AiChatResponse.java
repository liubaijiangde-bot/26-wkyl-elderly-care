package com.wkyl.nursing.dto.ai;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * AI助手聊天响应DTO
 */
@Data
@ApiModel("AI聊天响应")
public class AiChatResponse {

    @ApiModelProperty("会话ID")
    private String sessionId;

    @ApiModelProperty("AI回复内容")
    private String reply;

    public AiChatResponse() {}

    public AiChatResponse(String sessionId, String reply) {
        this.sessionId = sessionId;
        this.reply = reply;
    }
}
