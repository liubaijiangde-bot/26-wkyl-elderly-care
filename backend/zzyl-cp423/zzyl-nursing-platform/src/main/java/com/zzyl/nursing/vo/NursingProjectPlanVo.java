package com.zzyl.nursing.vo;

import com.zzyl.common.annotation.Excel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

@Data
@ApiModel("护理项目计划VO")
public class NursingProjectPlanVo {

    @ApiModelProperty("项目ID")
    private String projectId;

    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("计划ID")
    @Excel(name = "计划id")
    private Long planId;

    @ApiModelProperty("计划执行时间")
    @Excel(name = "计划执行时间")
    private String executeTime;

    @ApiModelProperty("执行周期(0:天 1:周 2:月)")
    @Excel(name = "执行周期 0 天 1 周 2月")
    private String executeCycle;

    @ApiModelProperty("执行频次")
    @Excel(name = "执行频次")
    private Long executeFrequency;
}
