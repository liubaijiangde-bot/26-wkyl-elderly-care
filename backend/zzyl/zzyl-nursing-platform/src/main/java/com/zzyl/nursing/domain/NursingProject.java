package com.zzyl.nursing.domain;

import java.math.BigDecimal;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableField;
import com.zzyl.common.annotation.Excel;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.ToString;
import io.swagger.v3.oas.annotations.media.Schema;
import com.zzyl.common.core.domain.BaseEntity;

/**
 * 护理项目对象 nursing_project
 *
 * @author admin
 * @date 2026-07-08
 */
@Data
@ToString(callSuper = true)
@TableName("nursing_project")
public class NursingProject extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 编号 */
    @TableId
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @Schema(description = "编号")
    private Long id;

    /** 名称 */
    @Excel(name = "名称")
    @TableField
    @Schema(description = "名称")
    private String name;

    /** 排序号 */
    @Excel(name = "排序号")
    @TableField
    @Schema(description = "排序号")
    private Integer orderNo;

    /** 单位 */
    @Excel(name = "单位")
    @TableField
    @Schema(description = "单位")
    private String unit;

    /** 价格 */
    @Excel(name = "价格")
    @TableField
    @Schema(description = "价格")
    private BigDecimal price;

    /** 图片 */
    @Excel(name = "图片")
    @TableField
    @Schema(description = "图片")
    private String image;

    /** 护理要求 */
    @Excel(name = "护理要求")
    @TableField
    @Schema(description = "护理要求")
    private String nursingRequirement;

    /** 状态 */
    @Excel(name = "状态")
    @TableField
    @Schema(description = "状态")
    private Integer status;

}
