package com.zzyl.nursing.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 入住申请-合同信息DTO
 */
@Data
@ApiModel("入住申请合同信息DTO")
public class CheckInContractDto {

    @ApiModelProperty("丙方姓名")
    private String thirdPartyName;

    @ApiModelProperty("丙方联系方式")
    private String thirdPartyPhone;

    @ApiModelProperty("合同名称")
    private String contractName;

    @ApiModelProperty("协议地址（文件路径或URL）")
    private String agreementPath;

    @ApiModelProperty("签约日期")
    private LocalDateTime signDate;
}
