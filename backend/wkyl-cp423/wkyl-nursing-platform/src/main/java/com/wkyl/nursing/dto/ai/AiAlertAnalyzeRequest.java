package com.wkyl.nursing.dto.ai;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.List;

/**
 * AI 报警智能分析请求
 */
@Data
@ApiModel("AI报警智能分析请求")
public class AiAlertAnalyzeRequest {

    @ApiModelProperty("报警数据ID集合；为空时自动取未处理的报警")
    private List<Long> alertIds;

    @ApiModelProperty("是否自动回填处理结果并标记已处理（默认 true）")
    private Boolean autoHandle;

    @ApiModelProperty("分析条数上限（默认 20，最大 50）")
    private Integer limit;
}