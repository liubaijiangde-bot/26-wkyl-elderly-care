package com.wkyl.nursing.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 绑定家人列表 VO
 *
 * @author itheima
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ApiModel("绑定家人列表项")
public class FamilyElderVo {

    /** 关系ID（family_elder_relation.id） */
    @ApiModelProperty("关系ID")
    private String mid;

    /** 称呼 */
    @ApiModelProperty("称呼")
    private String mremark;

    /** 老人ID */
    @ApiModelProperty("老人ID")
    private String elderId;

    /** 老人姓名 */
    @ApiModelProperty("老人姓名")
    private String name;

    /** 老人头像 */
    @ApiModelProperty("老人头像")
    private String image;

    /** 床位号 */
    @ApiModelProperty("床位号")
    private String bedNumber;

    /** 房型名称 */
    @ApiModelProperty("房型名称")
    private String typeName;

    /** IoT设备ID */
    @ApiModelProperty("IoT设备ID")
    private String iotId;

    /** 设备名称 */
    @ApiModelProperty("设备名称")
    private String deviceName;

    /** 设备ProductKey */
    @ApiModelProperty("设备ProductKey")
    private String productKey;
}
