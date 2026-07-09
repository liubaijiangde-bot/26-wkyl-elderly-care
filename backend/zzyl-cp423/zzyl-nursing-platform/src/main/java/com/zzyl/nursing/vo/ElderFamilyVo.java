package com.zzyl.nursing.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 家属信息VO
 */
@Data
@ApiModel("家属信息VO")
public class ElderFamilyVo {

    @ApiModelProperty("家属姓名")
    private String name;

    @ApiModelProperty("联系电话")
    private String phone;

    @ApiModelProperty("亲属关系")
    private String kinship;
}
