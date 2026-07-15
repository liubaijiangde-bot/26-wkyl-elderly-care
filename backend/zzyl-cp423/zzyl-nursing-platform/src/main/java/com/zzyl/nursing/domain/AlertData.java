package com.zzyl.nursing.domain;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.zzyl.common.annotation.Excel;
import com.zzyl.common.core.domain.BaseEntity;

import java.time.LocalDateTime;

/**
 * 报警数据对象 alert_data
 *
 * @author alexis
 * @date 2026-07-15
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@ApiModel("报警数据实体")
public class AlertData extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    // 主键ID
    @ApiModelProperty("主键ID")
    private Long id;

    // 物联网设备ID
    @Excel(name = "物联网设备ID")
    @ApiModelProperty("物联网设备ID")
    private String iotId;

    // 设备名称
    @Excel(name = "设备名称")
    @ApiModelProperty("设备名称")
    private String deviceName;

    // 设备备注名称
    @Excel(name = "设备备注名称")
    @ApiModelProperty("设备备注名称")
    private String nickname;

    // 产品ProductKey
    @Excel(name = "产品ProductKey")
    @ApiModelProperty("产品ProductKey")
    private String productKey;

    // 产品名称
    @Excel(name = "产品名称")
    @ApiModelProperty("产品名称")
    private String productName;

    // 功能标识
    @Excel(name = "功能标识")
    @ApiModelProperty("功能标识")
    private String functionId;

    // 接入位置
    @Excel(name = "接入位置")
    @ApiModelProperty("接入位置")
    private String accessLocation;

    // 数据值
    @Excel(name = "数据值")
    @ApiModelProperty("数据值")
    private String dataValue;

    // 报警规则ID
    @Excel(name = "报警规则ID")
    @ApiModelProperty("报警规则ID")
    private Long alertRuleId;

    // 报警原因
    @Excel(name = "报警原因")
    @ApiModelProperty("报警原因")
    private String alertReason;

    // 报警类型 0:老人异常数据 1:设备异常数据
    @Excel(name = "报警类型")
    @ApiModelProperty("报警类型 0:老人异常数据 1:设备异常数据")
    private Integer type;

    // 状态 0:待处理 1:已处理
    @Excel(name = "状态")
    @ApiModelProperty("状态 0:待处理 1:已处理")
    private Integer status;

    // 关联用户ID
    @Excel(name = "关联用户ID")
    @ApiModelProperty("关联用户ID")
    private Integer userId;

    // 处理结果
    @Excel(name = "处理结果")
    @ApiModelProperty("处理结果")
    private String processingResult;

    // 处理人ID
    @Excel(name = "处理人ID")
    @ApiModelProperty("处理人ID")
    private Long processorId;

    // 处理人名称
    @Excel(name = "处理人名称")
    @ApiModelProperty("处理人名称")
    private String processorName;

    // 处理时间
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "处理时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    @ApiModelProperty("处理时间")
    private LocalDateTime processingTime;
}
