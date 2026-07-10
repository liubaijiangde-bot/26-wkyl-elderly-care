package com.zzyl.nursing.domain;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.zzyl.common.annotation.Excel;
import com.zzyl.common.core.domain.BaseEntity;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 健康评估对象 health_assessment
 *
 * @author alexis
 * @date 2026-07-10
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@ApiModel("健康评估实体")
public class HealthAssessment extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键ID")
    private Long id;

    @Excel(name = "老人姓名")
    @ApiModelProperty("老人姓名")
    private String elderName;

    @Excel(name = "身份证号")
    @ApiModelProperty("身份证号")
    private String idCard;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "出生日期", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    @ApiModelProperty("出生日期")
    private LocalDateTime birthDate;

    @Excel(name = "年龄")
    @ApiModelProperty("年龄")
    private Integer age;

    @Excel(name = "性别(0:男,1:女)")
    @ApiModelProperty("性别(0:男,1:女)")
    private Integer gender;

    @Excel(name = "健康评分")
    @ApiModelProperty("健康评分")
    private String healthScore;

    @Excel(name = "风险等级")
    @ApiModelProperty("风险等级")
    private String riskLevel;

    @Excel(name = "入住建议(0:不建议,1:建议)")
    @ApiModelProperty("入住建议(0:不建议,1:建议)")
    private Integer suggestionForAdmission;

    @Excel(name = "护理等级")
    @ApiModelProperty("护理等级")
    private String nursingLevelName;

    @Excel(name = "入住状态")
    @ApiModelProperty("入住状态")
    private Integer admissionStatus;

    @Excel(name = "体检日期")
    @ApiModelProperty("体检日期")
    private String totalCheckDate;

    @Excel(name = "体检机构")
    @ApiModelProperty("体检机构")
    private String physicalExamInstitution;

    @Excel(name = "体检报告URL")
    @ApiModelProperty("体检报告URL")
    private String physicalReportUrl;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "评估时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    @ApiModelProperty("评估时间")
    private LocalDateTime assessmentTime;

    @Excel(name = "报告总结")
    @ApiModelProperty("报告总结")
    private String reportSummary;

    @Excel(name = "疾病风险")
    @ApiModelProperty("疾病风险")
    private String diseaseRisk;

    @Excel(name = "异常分析")
    @ApiModelProperty("异常分析")
    private String abnormalAnalysis;

    @Excel(name = "系统评分")
    @ApiModelProperty("系统评分")
    private String systemScore;
}
