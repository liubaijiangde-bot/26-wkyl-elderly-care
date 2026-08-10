package com.zzyl.nursing.domain;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import com.baomidou.mybatisplus.annotation.TableField;
import com.zzyl.common.annotation.Excel;
import com.zzyl.common.handler.FlexibleLocalDateTimeTypeHandler;
import com.zzyl.common.core.domain.BaseEntity;

import java.time.LocalDateTime;

/**
 * 设备数据对象 device_data
 * 
 * @author alexis
 * @date 2026-07-14
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@ApiModel("设备数据实体")
@Builder
public class DeviceData extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    // 主键ID
    @ApiModelProperty("主键ID")
    private Integer id;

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

    // 产品key
    @Excel(name = "产品key")
    @ApiModelProperty("产品key")
    private String productKey;

    // 产品名称
    @Excel(name = "产品名称")
    @ApiModelProperty("产品名称")
    private String productName;

    // 功能标识(物模型属性名)
    @Excel(name = "功能标识(物模型属性名)")
    @ApiModelProperty("功能标识(物模型属性名)")
    private String functionId;

    // 接入位置
    @Excel(name = "接入位置")
    @ApiModelProperty("接入位置")
    private String accessLocation;

    // 位置类型 0:随身设备 1:固定设备
    @Excel(name = "位置类型 0:随身设备 1:固定设备")
    @ApiModelProperty("位置类型 0:随身设备 1:固定设备")
    private Integer locationType;

    // 物理位置类型
    @Excel(name = "物理位置类型")
    @ApiModelProperty("物理位置类型")
    private Integer physicalLocationType;

    // 位置回显字段
    @Excel(name = "位置回显字段")
    @ApiModelProperty("位置回显字段")
    private String deviceDescription;

    // 数据值
    @Excel(name = "数据值")
    @ApiModelProperty("数据值")
    private String dataValue;

    // 数据上报时间（数据库为 VARCHAR，兼容 ISO/标准格式，使用自定义类型处理器）
    @Excel(name = "数据上报时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @ApiModelProperty("数据上报时间")
    @TableField(typeHandler = FlexibleLocalDateTimeTypeHandler.class)
    private LocalDateTime alarmTime;

}
