package com.wkyl.nursing.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 智能设备数据VO（智能床位展示用）
 *
 * @author alexis
 * @date 2026-07-15
 */
@Data
@ApiModel("智能设备数据VO")
public class SmartDeviceDataVo {

    @ApiModelProperty(value = "主键ID")
    private Integer id;

    @ApiModelProperty(value = "物联网设备ID")
    private String iotId;

    @ApiModelProperty(value = "设备名称")
    private String deviceName;

    @ApiModelProperty(value = "设备备注名称")
    private String nickname;

    @ApiModelProperty(value = "产品Key")
    private String productKey;

    @ApiModelProperty(value = "产品名称")
    private String productName;

    @ApiModelProperty(value = "功能标识")
    private String functionId;

    @ApiModelProperty(value = "接入位置")
    private String accessLocation;

    @ApiModelProperty(value = "位置类型 0:随身设备 1:固定设备")
    private Integer locationType;

    @ApiModelProperty(value = "物理位置类型")
    private Integer physicalLocationType;

    @ApiModelProperty(value = "位置回显字段")
    private String deviceDescription;

    @ApiModelProperty(value = "数据值")
    private String dataValue;

    @ApiModelProperty(value = "数据上报时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime alarmTime;

    @ApiModelProperty(value = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    @ApiModelProperty(value = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;

    @ApiModelProperty(value = "备注")
    private String remark;
}
