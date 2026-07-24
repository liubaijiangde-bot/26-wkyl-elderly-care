package com.zzyl.nursing.domain;

import java.time.OffsetDateTime;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import com.zzyl.common.annotation.Excel;
import com.zzyl.common.core.domain.BaseEntity;

/**
 * 设备对象 device
 * 
 * @author alexis
 * @date 2026-07-14
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@ApiModel("设备实体")
public class Device extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    // 主键ID
    @ApiModelProperty("主键ID")
    private Long id;

    // 物联网设备ID(华为云IoTDA返回)
    @Excel(name = "物联网设备ID(华为云IoTDA返回)")
    @ApiModelProperty("物联网设备ID(华为云IoTDA返回)")
    private String iotId;

    // 设备名称
    @Excel(name = "设备名称")
    @ApiModelProperty("设备名称")
    private String deviceName;

    // 设备标识码(IMEI/MAC/SerialNo)
    @Excel(name = "设备标识码(IMEI/MAC/SerialNo)")
    @ApiModelProperty("设备标识码(IMEI/MAC/SerialNo)")
    private String nodeId;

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

    // 设备秘钥(IoT平台自动生成)
    @Excel(name = "设备秘钥(IoT平台自动生成)")
    @ApiModelProperty("设备秘钥(IoT平台自动生成)")
    private String secret;

    // 位置类型 0:随身设备 1:固定设备
    @Excel(name = "位置类型 0:随身设备 1:固定设备")
    @ApiModelProperty("位置类型 0:随身设备 1:固定设备")
    private Integer locationType;

    // 物理位置类型 -1:随身设备 0:楼层 1:房间 2:床位
    @Excel(name = "物理位置类型 -1:随身设备 0:楼层 1:房间 2:床位")
    @ApiModelProperty("物理位置类型 -1:随身设备 0:楼层 1:房间 2:床位")
    private Integer physicalLocationType;

    // 绑定位置ID
    @Excel(name = "绑定位置ID")
    @ApiModelProperty("绑定位置ID")
    private Long bindingLocation;

    // 设备类型 1:随身设备 2:固定设备
    @Excel(name = "设备类型 1:随身设备 2:固定设备")
    @ApiModelProperty("设备类型 1:随身设备 2:固定设备")
    private Integer deviceType;

    // 设备状态(ONLINE/OFFLINE/ABNORMAL/INACTIVE/FROZEN)
    @Excel(name = "设备状态(ONLINE/OFFLINE/ABNORMAL/INACTIVE/FROZEN)")
    @ApiModelProperty("设备状态(ONLINE/OFFLINE/ABNORMAL/INACTIVE/FROZEN)")
    private String deviceStatus;

    // 激活时间
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "激活时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    @ApiModelProperty("激活时间")
    private OffsetDateTime activeTime;

    // 位置回显字段
    @Excel(name = "位置回显字段")
    @ApiModelProperty("位置回显字段")
    private String deviceDescription;

    // 是否门禁设备 0:否 1:是
    @Excel(name = "是否门禁设备 0:否 1:是")
    @ApiModelProperty("是否门禁设备 0:否 1:是")
    private Integer haveEntranceGuard;

}
