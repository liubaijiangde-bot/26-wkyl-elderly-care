package com.zzyl.nursing.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 设备注册/修改参数
 *
 * @author itcast
 */
@Data
@ApiModel(value = "设备注册/修改参数")
public class DeviceDto {

    /** 设备主键ID(修改时使用) */
    private Long id;

    /** 备注 */
    private String remark;

    /**
     * 设备标识码，通常使用IMEI、MAC地址或Serial No作为node_id
     */
    @ApiModelProperty(value = "设备标识码")
    private String nodeId;

    @ApiModelProperty(value = "设备备注名称")
    private String nickname;

    @ApiModelProperty(value = "设备id(IoT平台返回的iotId)")
    private String iotId;

    @ApiModelProperty(value = "产品的id")
    private String productKey;

    @ApiModelProperty(value = "产品名称")
    private String productName;

    @ApiModelProperty(value = "位置名称回显字段")
    private String deviceDescription;

    @ApiModelProperty(value = "位置类型 0 随身设备 1固定设备")
    private Integer locationType;

    @ApiModelProperty(value = "绑定位置")
    private Long bindingLocation;

    @ApiModelProperty(value = "设备名称")
    private String deviceName;

    @ApiModelProperty(value = "物理位置类型 -1随身设备 0楼层 1房间 2床位")
    private Integer physicalLocationType;
}
