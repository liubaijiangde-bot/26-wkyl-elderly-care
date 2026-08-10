package com.zzyl.nursing.dto.ai;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * AI 健康周报生成请求
 */
@Data
@ApiModel("AI健康周报生成请求")
public class AiWeeklyReportRequest {

    @ApiModelProperty("物联网设备ID（必填）")
    private String iotId;

    @ApiModelProperty("老人姓名（可选，用于关联健康评估报告上下文）")
    private String elderName;

    @ApiModelProperty("参考日期（yyyy-MM-dd），取该日期所在周；为空默认本周")
    private String date;
}