package com.zzyl.nursing.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 入住申请-老人信息DTO
 */
@Data
@ApiModel("入住申请老人信息DTO")
public class CheckInElderDto {

    @ApiModelProperty("老人姓名")
    private String name;

    @ApiModelProperty("身份证号")
    private String idCardNo;

    @ApiModelProperty("出生日期")
    private String birthday;

    @ApiModelProperty("年龄")
    private Integer age;

    @ApiModelProperty("性别（0:女  1:男）")
    private Integer sex;

    @ApiModelProperty("手机号")
    private String phone;

    @ApiModelProperty("家庭住址")
    private String address;

    @ApiModelProperty("图片")
    private String image;

    @ApiModelProperty("身份证国徽面")
    private String idCardNationalEmblemImg;

    @ApiModelProperty("身份证人像面")
    private String idCardPortraitImg;
}
