package com.zzyl.nursing.dto;

import com.zzyl.nursing.domain.NursingProjectPlan;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.List;

@Data
@ApiModel("护理计划DTO")
public class NursingPlanDto {

    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("排序号")
    private Integer sortNo;

    @ApiModelProperty("计划名称")
    private String planName;

    @ApiModelProperty("状态(0:禁用 1:启用)")
    private Integer status;

    @ApiModelProperty("护理计划关联项目列表")
    List<NursingProjectPlan> projectPlans;
}
