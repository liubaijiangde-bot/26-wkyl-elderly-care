package com.wkyl.nursing.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.List;

/**
 * 智能设备VO（智能床位展示用）
 *
 * @author alexis
 * @date 2026-07-15
 */
@Data
@ApiModel("智能设备VO")
public class SmartDeviceVo {

    @ApiModelProperty(value = "设备主键ID")
    private Long id;

    @ApiModelProperty(value = "物联网设备ID")
    private String iotId;

    @ApiModelProperty(value = "设备名称")
    private String deviceName;

    @ApiModelProperty(value = "产品Key")
    private String productKey;

    @ApiModelProperty(value = "产品名称")
    private String productName;

    @ApiModelProperty(value = "设备数据列表")
    private List<SmartDeviceDataVo> deviceDataVos;
}
