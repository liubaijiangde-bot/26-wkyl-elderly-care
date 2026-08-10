package com.wkyl.nursing.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 入住申请-家属信息DTO
 */
@Data
@ApiModel("入住申请家属信息DTO")
public class ElderFamilyDto {

    @ApiModelProperty("家属姓名")
    private String name;

    @ApiModelProperty("联系电话")
    private String phone;

    @ApiModelProperty("亲属关系")
    private String kinship;
}
