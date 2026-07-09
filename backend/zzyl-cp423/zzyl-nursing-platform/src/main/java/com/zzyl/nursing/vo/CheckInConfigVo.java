package com.zzyl.nursing.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 入住配置VO（包含入住表和入住配置表的数据）
 */
@Data
@ApiModel("入住配置VO")
public class CheckInConfigVo {

    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("入住表ID")
    private Long checkInId;

    @ApiModelProperty("护理等级ID")
    private Long nursingLevelId;

    @ApiModelProperty("护理等级名称")
    private String nursingLevelName;

    @ApiModelProperty("入住开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime startDate;

    @ApiModelProperty("入住结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endDate;

    @ApiModelProperty("费用开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime feeStartDate;

    @ApiModelProperty("费用结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime feeEndDate;

    @ApiModelProperty("押金（元）")
    private BigDecimal deposit;

    @ApiModelProperty("护理费用（元/月）")
    private BigDecimal nursingFee;

    @ApiModelProperty("床位费用（元/月）")
    private BigDecimal bedFee;

    @ApiModelProperty("床位编号")
    private String bedNumber;

    @ApiModelProperty("医保支付（元/月）")
    private BigDecimal insurancePayment;

    @ApiModelProperty("政府补贴（元/月）")
    private BigDecimal governmentSubsidy;

    @ApiModelProperty("其他费用（元/月）")
    private BigDecimal otherFees;

    @ApiModelProperty("排序编号")
    private Integer sortOrder;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    @ApiModelProperty("修改时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;
}
