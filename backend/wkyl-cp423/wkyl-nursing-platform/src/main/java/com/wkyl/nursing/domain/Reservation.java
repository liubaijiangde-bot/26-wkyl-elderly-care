package com.wkyl.nursing.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.wkyl.common.core.domain.BaseEntity;

import java.time.LocalDateTime;

/**
 * 参观预约对象 reservation
 *
 * @author alexis
 * @date 2026-07-11
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@ApiModel("参观预约实体")
public class Reservation extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @ApiModelProperty("主键ID")
    private Long id;

    /** 预约人 */
    @ApiModelProperty("预约人")
    private String name;

    /** 手机号 */
    @ApiModelProperty("手机号")
    private String mobile;

    /** 预约时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @ApiModelProperty("预约时间")
    @TableField("`time`")
    private LocalDateTime time;

    /** 预约类型（0：参观预约） */
    @ApiModelProperty("预约类型（0：参观预约）")
    private Integer type;

    /** 家人姓名（老人姓名） */
    @ApiModelProperty("家人姓名（老人姓名）")
    private String visitor;

    /** 状态（0：待确认，1：已完成，2：已取消） */
    @ApiModelProperty("状态（0：待确认，1：已完成，2：已取消，3：已过期）")
    private Integer status;

}
