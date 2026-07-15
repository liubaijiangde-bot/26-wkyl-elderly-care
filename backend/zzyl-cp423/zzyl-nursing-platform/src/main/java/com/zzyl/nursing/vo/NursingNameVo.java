package com.zzyl.nursing.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

@Data
@ApiModel("护理员姓名VO")
public class NursingNameVo {

    @ApiModelProperty("老人ID")
    private Long elderId;

    @ApiModelProperty("护理员姓名")
    private String nursingName;
}
