package com.zzyl.nursing.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 健康评估详情 VO
 *
 * @author alexis
 * @date 2026-07-10
 */
@Data
@ApiModel("健康评估详情VO")
public class HealthAssessmentVo {

    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("老人姓名")
    private String elderName;

    @ApiModelProperty("身份证号")
    private String idCard;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @ApiModelProperty("出生日期")
    private LocalDateTime birthDate;

    @ApiModelProperty("年龄")
    private Integer age;

    @ApiModelProperty("性别(0:男,1:女)")
    private Integer gender;

    @ApiModelProperty("健康评分")
    private String healthScore;

    @ApiModelProperty("风险等级")
    private String riskLevel;

    @ApiModelProperty("入住建议(0:不建议,1:建议)")
    private Integer suggestionForAdmission;

    @ApiModelProperty("护理等级")
    private String nursingLevelName;

    @ApiModelProperty("入住状态")
    private Integer admissionStatus;

    @ApiModelProperty("体检日期")
    private String totalCheckDate;

    @ApiModelProperty("体检机构")
    private String physicalExamInstitution;

    @ApiModelProperty("体检报告URL")
    private String physicalReportUrl;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @ApiModelProperty("评估时间")
    private LocalDateTime assessmentTime;

    @ApiModelProperty("报告总结")
    private String reportSummary;

    @ApiModelProperty("疾病风险")
    private String diseaseRisk;

    @ApiModelProperty("异常分析")
    private String abnormalAnalysis;

    @ApiModelProperty("系统评分")
    private String systemScore;

    @ApiModelProperty("备注")
    private String remark;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @ApiModelProperty("创建时间")
    private LocalDateTime createTime;
}
