package com.wkyl.nursing.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 入住申请-入住配置DTO
 */
@Data
@ApiModel("入住申请入住配置DTO")
public class CheckInConfigDto {

    @ApiModelProperty("入住开始时间")
    private LocalDateTime startDate;

    @ApiModelProperty("入住结束时间")
    private LocalDateTime endDate;

    @ApiModelProperty("费用开始时间")
    private LocalDateTime feeStartDate;

    @ApiModelProperty("费用结束时间")
    private LocalDateTime feeEndDate;

    @ApiModelProperty("护理等级ID")
    private Long nursingLevelId;

    @ApiModelProperty("护理等级名称")
    private String nursingLevelName;

    @ApiModelProperty("床位费用（元/月）")
    private BigDecimal bedFee;

    @ApiModelProperty("床位ID")
    private Long bedId;

    @ApiModelProperty("房间编号")
    private String code;

    @ApiModelProperty("楼层ID")
    private Long floorId;

    @ApiModelProperty("楼层名称")
    private String floorName;

    @ApiModelProperty("政府补贴（元/月）")
    private BigDecimal governmentSubsidy;

    @ApiModelProperty("医保支付（元/月）")
    private BigDecimal insurancePayment;

    @ApiModelProperty("护理费用（元/月）")
    private BigDecimal nursingFee;

    @ApiModelProperty("其他费用（元/月）")
    private BigDecimal otherFees;

    @ApiModelProperty("房间ID")
    private Long roomId;

    @ApiModelProperty("押金（元）")
    private BigDecimal deposit;
}
