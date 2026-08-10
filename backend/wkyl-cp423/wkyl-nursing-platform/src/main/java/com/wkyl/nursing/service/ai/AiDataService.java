package com.wkyl.nursing.service.ai;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.wkyl.common.utils.StringUtils;
import com.wkyl.nursing.domain.AlertData;
import com.wkyl.nursing.domain.Elder;
import com.wkyl.nursing.domain.HealthAssessment;
import com.wkyl.nursing.service.IAlertDataService;
import com.wkyl.nursing.service.IElderService;
import com.wkyl.nursing.service.IHealthAssessmentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * AI 数据查询服务
 * <p>
 * 为 AI 助手（Function Calling）提供养老院数据查询能力，包括：
 * - 查询老人的基本信息
 * - 查询老人的健康信息
 * - 查询设备报警数据
 * - 查询养老院数据概览
 *
 * @author alexis
 * @date 2026-07-28
 */
@Service
public class AiDataService {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Autowired
    private IElderService elderService;

    @Autowired
    private IHealthAssessmentService healthAssessmentService;

    @Autowired
    private IAlertDataService alertDataService;

    /**
     * 查询老人基本信息
     *
     * @param name     老人姓名（可选）
     * @param idCardNo 老人身份证号（可选）
     * @return 格式化的老人基本信息文本
     */
    public String queryElderBasicInfo(String name, String idCardNo) {
        if (StringUtils.isNotEmpty(name)) {
            Elder query = new Elder();
            query.setName(name);
            List<Elder> elders = elderService.selectElderList(query);
            if (elders != null && !elders.isEmpty()) {
                return formatElderList(elders);
            }
        }
        if (StringUtils.isNotEmpty(idCardNo)) {
            Elder query = new Elder();
            query.setIdCardNo(idCardNo);
            List<Elder> elders = elderService.selectElderList(query);
            if (elders != null && !elders.isEmpty()) {
                return formatElderList(elders);
            }
        }
        return "未查询到相关老人信息，请提供更准确的老人姓名或身份证号。";
    }

    /**
     * 查询老人健康评估信息
     *
     * @param keyword 搜索关键词（老人姓名）
     * @return 格式化的健康信息文本
     */
    public String queryElderHealthInfo(String keyword) {
        HealthAssessment query = new HealthAssessment();
        if (StringUtils.isNotEmpty(keyword)) {
            query.setElderName(keyword);
        }
        List<HealthAssessment> assessments = healthAssessmentService.selectHealthAssessmentList(query);

        if (assessments == null || assessments.isEmpty()) {
            return "未查询到相关健康评估信息，请提供更准确的老人姓名。";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("🏥 共查询到 ").append(assessments.size()).append(" 条健康评估记录：\n\n");

        for (int i = 0; i < assessments.size(); i++) {
            HealthAssessment ha = assessments.get(i);
            sb.append("【记录 ").append(i + 1).append("】\n");
            sb.append("  ▪ 老人姓名：").append(nullToEmpty(ha.getElderName())).append("\n");
            sb.append("  ▪ 年龄：").append(ha.getAge() != null ? ha.getAge() : "未知").append("\n");
            sb.append("  ▪ 健康评分：").append(nullToEmpty(ha.getHealthScore())).append("\n");
            sb.append("  ▪ 风险等级：").append(nullToEmpty(ha.getRiskLevel())).append("\n");
            sb.append("  ▪ 护理等级：").append(nullToEmpty(ha.getNursingLevelName())).append("\n");
            sb.append("  ▪ 疾病风险：").append(nullToEmpty(ha.getDiseaseRisk())).append("\n");
            sb.append("  ▪ 异常分析：").append(nullToEmpty(ha.getAbnormalAnalysis())).append("\n");
            sb.append("  ▪ 报告总结：").append(nullToEmpty(ha.getReportSummary())).append("\n");
            sb.append("  ▪ 体检机构：").append(nullToEmpty(ha.getPhysicalExamInstitution())).append("\n");
            sb.append("  ▪ 体检日期：").append(nullToEmpty(ha.getTotalCheckDate())).append("\n");
            sb.append("  ▪ 评估时间：").append(ha.getAssessmentTime() != null ? ha.getAssessmentTime() : "未知").append("\n");
            sb.append("  ▪ 入住建议：").append(ha.getSuggestionForAdmission() != null && ha.getSuggestionForAdmission() == 1 ? "建议入住" : "暂不建议入住").append("\n");
            sb.append("\n");
        }

        return sb.toString();
    }

    /**
     * 查询设备报警数据
     *
     * @param deviceName 设备名称（可选，模糊匹配）
     * @param functionId 功能标识（可选，例如 HeartRate）
     * @param status     报警状态（可选：0-待处理，1-已处理）
     * @param limit      返回条数（1~20，默认5）
     * @return 格式化的报警数据文本
     */
    public String queryAlertData(String deviceName, String functionId, Integer status, int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 20));

        LambdaQueryWrapper<AlertData> wrapper = Wrappers.<AlertData>lambdaQuery()
                .like(StringUtils.isNotEmpty(deviceName), AlertData::getDeviceName, deviceName)
                .eq(StringUtils.isNotEmpty(functionId), AlertData::getFunctionId, functionId)
                .eq(status != null, AlertData::getStatus, status)
                .orderByDesc(AlertData::getCreateTime)
                .last("LIMIT " + safeLimit);

        List<AlertData> list = alertDataService.list(wrapper);
        if (list == null || list.isEmpty()) {
            return "未查询到相关报警数据，请确认设备名称或功能是否正确，或查看是否存在未处理的报警。";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("🚨 共查询到 ").append(list.size()).append(" 条报警记录：\n\n");

        for (int i = 0; i < list.size(); i++) {
            AlertData data = list.get(i);
            sb.append("【报警 ").append(i + 1).append("】\n");
            sb.append("  ▪ 设备名称：").append(nullToEmpty(data.getDeviceName())).append("\n");
            sb.append("  ▪ 接入位置：").append(nullToEmpty(data.getAccessLocation())).append("\n");
            sb.append("  ▪ 功能标识：").append(nullToEmpty(data.getFunctionId())).append("\n");
            sb.append("  ▪ 数据值：").append(nullToEmpty(data.getDataValue())).append("\n");
            sb.append("  ▪ 报警原因：").append(nullToEmpty(data.getAlertReason())).append("\n");
            sb.append("  ▪ 报警类型：").append(data.getType() != null && data.getType() == 1 ? "设备异常" : "老人异常").append("\n");
            sb.append("  ▪ 状态：").append(data.getStatus() != null && data.getStatus() == 1 ? "已处理" : "待处理").append("\n");
            sb.append("  ▪ 创建时间：").append(formatTime(data.getCreateTime())).append("\n");
            sb.append("\n");
        }

        return sb.toString();
    }

    /**
     * 获取养老院数据统计概览
     *
     * @return 格式化统计文本
     */
    public String queryDashboardSummary() {
        // 老人总数
        List<Elder> allElders = elderService.selectElderList(new Elder());
        int totalElders = allElders != null ? allElders.size() : 0;

        // 入住中的老人
        Elder residentQuery = new Elder();
        residentQuery.setStatus(4); // 入住中
        List<Elder> residents = elderService.selectElderList(residentQuery);
        int residentCount = residents != null ? residents.size() : 0;

        // 健康评估记录数
        List<HealthAssessment> allAssessments = healthAssessmentService.selectHealthAssessmentList(new HealthAssessment());
        int totalAssessments = allAssessments != null ? allAssessments.size() : 0;

        // 高风险老人数
        HealthAssessment highRiskQuery = new HealthAssessment();
        highRiskQuery.setRiskLevel("高风险");
        List<HealthAssessment> highRisk = healthAssessmentService.selectHealthAssessmentList(highRiskQuery);
        int highRiskCount = highRisk != null ? highRisk.size() : 0;

        StringBuilder sb = new StringBuilder();
        sb.append("📊 养老院数据概览\n\n");
        sb.append("  ▪ 老人总数：").append(totalElders).append(" 人\n");
        sb.append("  ▪ 入住中：").append(residentCount).append(" 人\n");
        sb.append("  ▪ 健康评估记录：").append(totalAssessments).append(" 条\n");
        sb.append("  ▪ 高风险老人：").append(highRiskCount).append(" 人\n");

        return sb.toString();
    }

    private String formatElderList(List<Elder> elders) {
        StringBuilder sb = new StringBuilder();
        sb.append("📋 共查询到 ").append(elders.size()).append(" 位老人信息：\n\n");

        for (int i = 0; i < elders.size(); i++) {
            Elder elder = elders.get(i);
            sb.append("【老人 ").append(i + 1).append("】\n");
            sb.append("  ▪ 姓名：").append(nullToEmpty(elder.getName())).append("\n");
            sb.append("  ▪ 性别：").append(elder.getSex() != null && elder.getSex() == 1 ? "男" : "女").append("\n");
            sb.append("  ▪ 身份证号：").append(nullToEmpty(elder.getIdCardNo())).append("\n");
            sb.append("  ▪ 手机号：").append(nullToEmpty(elder.getPhone())).append("\n");
            sb.append("  ▪ 出生日期：").append(nullToEmpty(elder.getBirthday())).append("\n");
            sb.append("  ▪ 家庭住址：").append(nullToEmpty(elder.getAddress())).append("\n");
            sb.append("  ▪ 床位编号：").append(nullToEmpty(elder.getBedNumber())).append("\n");

            String statusText = "未知";
            if (elder.getStatus() != null) {
                switch (elder.getStatus()) {
                    case 0: statusText = "禁用"; break;
                    case 1: statusText = "启用"; break;
                    case 2: statusText = "请假"; break;
                    case 3: statusText = "退住中"; break;
                    case 4: statusText = "入住中"; break;
                    case 5: statusText = "已退住"; break;
                }
            }
            sb.append("  ▪ 状态：").append(statusText).append("\n");
            sb.append("\n");
        }

        return sb.toString();
    }

    private String formatTime(LocalDateTime time) {
        return time == null ? "未知" : time.format(TIME_FORMATTER);
    }

    private String nullToEmpty(String str) {
        return str != null && !str.isEmpty() ? str : "未填写";
    }
}
