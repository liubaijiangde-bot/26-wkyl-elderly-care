package com.zzyl.nursing.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 家属老人绑定关系对象 family_elder_relation
 *
 * @author itheima
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@TableName("family_elder_relation")
@ApiModel("家属老人绑定关系实体")
public class FamilyElderRelation {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    @TableId(type = IdType.AUTO)
    @ApiModelProperty("主键")
    private Long id;

    /** 家属ID */
    @ApiModelProperty("家属ID")
    private Long familyMemberId;

    /** 老人ID */
    @ApiModelProperty("老人ID")
    private Long elderId;

    /** 称呼 */
    @ApiModelProperty("称呼")
    private String remark;

    /** 创建时间 */
    @ApiModelProperty("创建时间")
    private Date createTime;
}
