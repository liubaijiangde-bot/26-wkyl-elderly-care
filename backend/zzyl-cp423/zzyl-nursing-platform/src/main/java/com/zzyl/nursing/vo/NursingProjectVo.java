package com.zzyl.nursing.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

@Data
@ApiModel("护理项目VO")
public class NursingProjectVo {

    @ApiModelProperty("项目名称")
    private String label;

    @ApiModelProperty("项目ID")
    private String value;
}
