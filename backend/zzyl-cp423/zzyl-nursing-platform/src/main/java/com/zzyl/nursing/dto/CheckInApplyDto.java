package com.zzyl.nursing.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.List;

/**
 * 入住申请DTO
 */
@Data
@ApiModel("入住申请DTO")
public class CheckInApplyDto {

    @ApiModelProperty("老人信息")
    private CheckInElderDto checkInElderDto;

    @ApiModelProperty("家属信息列表")
    private List<ElderFamilyDto> elderFamilyDtoList;

    @ApiModelProperty("入住配置信息")
    private CheckInConfigDto checkInConfigDto;

    @ApiModelProperty("合同信息")
    private CheckInContractDto checkInContractDto;
}
