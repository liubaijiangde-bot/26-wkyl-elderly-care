package com.zzyl.nursing.dto.ai;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * AI 护理日报生成请求
 */
@Data
@ApiModel("AI护理日报生成请求")
public class AiDailyReportRequest {

    @ApiModelProperty("日期（yyyy-MM-dd），为空默认今天")
    private String date;
}