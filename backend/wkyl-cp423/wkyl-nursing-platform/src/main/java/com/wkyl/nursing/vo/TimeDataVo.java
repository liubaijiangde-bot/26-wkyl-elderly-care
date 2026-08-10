package com.wkyl.nursing.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 时间序列数据VO（按小时/按天统计用）
 *
 * @author alexis
 * @date 2026-07-15
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@ApiModel("时间序列数据VO")
public class TimeDataVo {

    @ApiModelProperty(value = "时间标签（小时格式HH:mm 或 日期格式MM.dd）")
    private String dateTime;

    @ApiModelProperty(value = "数据值")
    private Double dataValue;
}
