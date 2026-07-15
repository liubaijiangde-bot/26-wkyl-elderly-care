package com.zzyl.nursing.domain;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import com.zzyl.common.annotation.Excel;
import com.zzyl.common.core.domain.BaseEntity;

/**
 * 报警规则对象 alert_rule
 * 
 * @author alexis
 * @date 2026-07-15
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@ApiModel("报警规则实体")
public class AlertRule extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    // 主键ID
    @ApiModelProperty("主键ID")
    private Long id;

    // 所属产品的key
    @Excel(name = "所属产品的key")
    @ApiModelProperty("所属产品的key")
    private String productKey;

    // 产品名称
    @Excel(name = "产品名称")
    @ApiModelProperty("产品名称")
    private String productName;

    // 模块的key
    @Excel(name = "模块的key")
    @ApiModelProperty("模块的key")
    private String moduleId;

    // 模块名称
    @Excel(name = "模块名称")
    @ApiModelProperty("模块名称")
    private String moduleName;

    // 功能名称
    @Excel(name = "功能名称")
    @ApiModelProperty("功能名称")
    private String functionName;

    // 功能标识
    @Excel(name = "功能标识")
    @ApiModelProperty("功能标识")
    private String functionId;

    // 物联网设备id
    @Excel(name = "物联网设备id")
    @ApiModelProperty("物联网设备id")
    private String iotId;

    // 设备名称
    @Excel(name = "设备名称")
    @ApiModelProperty("设备名称")
    private String deviceName;

    // 报警数据类型 0:老人异常数据 1:设备异常数据
    @Excel(name = "报警数据类型 0:老人异常数据 1:设备异常数据")
    @ApiModelProperty("报警数据类型 0:老人异常数据 1:设备异常数据")
    private Integer alertDataType;

    // 告警规则名称
    @Excel(name = "告警规则名称")
    @ApiModelProperty("告警规则名称")
    private String alertRuleName;

    // 运算符
    @Excel(name = "运算符")
    @ApiModelProperty("运算符")
    private String operator;

    // 报警阈值
    @Excel(name = "报警阈值")
    @ApiModelProperty("报警阈值")
    private Double value;

    // 持续周期(1周期=1分钟)
    @Excel(name = "持续周期(1周期=1分钟)")
    @ApiModelProperty("持续周期(1周期=1分钟)")
    private Integer duration;

    // 报警生效时段
    @Excel(name = "报警生效时段")
    @ApiModelProperty("报警生效时段")
    private String alertEffectivePeriod;

    // 报警沉默周期(分钟)
    @Excel(name = "报警沉默周期(分钟)")
    @ApiModelProperty("报警沉默周期(分钟)")
    private Integer alertSilentPeriod;

    // 状态 0:禁用 1:启用
    @Excel(name = "状态 0:禁用 1:启用")
    @ApiModelProperty("状态 0:禁用 1:启用")
    private Integer status;

    /**
     * 获取规则描述字符串（计算字段）
     * 例如: "心率<60.0,持续1个周期就报警"
     */
    public String getRules() {
        if (functionName == null || operator == null || value == null || duration == null) {
            return "";
        }
        return functionName + operator + value + ",持续" + duration + "个周期就报警";
    }

}
