package com.wkyl.nursing.domain;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 老人家属对象 family_member
 *
 * @author itheima
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@TableName("family_member")
@ApiModel("老人家属实体")
public class FamilyMember {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    @ApiModelProperty("主键")
    private Long id;

    /** 手机号 */
    @ApiModelProperty("手机号")
    private String phone;

    /** 名称 */
    @ApiModelProperty("名称")
    private String name;

    /** 身份证号 */
    @ApiModelProperty("身份证号")
    private String idCard;

    /** 头像 */
    @ApiModelProperty("头像")
    private String avatar;

    /** OpenID */
    @ApiModelProperty("OpenID")
    private String openId;

    /** 性别(0:男，1:女) */
    @ApiModelProperty("性别(0:男，1:女)")
    private Integer gender;

    /** 创建时间 */
    @ApiModelProperty("创建时间")
    private Date createTime;

    /** 更新时间 */
    @ApiModelProperty("更新时间")
    private Date updateTime;

    /** 创建人 */
    @ApiModelProperty("创建人")
    private Long createBy;

    /** 更新人 */
    @ApiModelProperty("更新人")
    private Long updateBy;

    /** 备注 */
    @ApiModelProperty("备注")
    private String remark;
}
