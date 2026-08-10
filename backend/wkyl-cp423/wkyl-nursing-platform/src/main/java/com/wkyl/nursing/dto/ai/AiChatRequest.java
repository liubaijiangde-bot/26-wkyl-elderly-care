package com.wkyl.nursing.dto.ai;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * AI助手聊天请求DTO
 */
@Data
@ApiModel("AI聊天请求")
public class AiChatRequest {

    @ApiModelProperty("会话ID")
    private String sessionId;

    @ApiModelProperty("用户消息")
    private String message;
}
