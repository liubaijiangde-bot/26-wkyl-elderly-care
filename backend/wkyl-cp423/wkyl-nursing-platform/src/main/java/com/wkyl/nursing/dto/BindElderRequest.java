package com.wkyl.nursing.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 绑定家人请求DTO
 *
 * @author itheima
 */
@Data
@ApiModel("绑定家人请求")
public class BindElderRequest {

    @ApiModelProperty("老人姓名")
    private String name;

    @ApiModelProperty("老人身份证号")
    private String idCard;

    @ApiModelProperty("称呼（如：爷爷、皇叔等）")
    private String remark;
}
