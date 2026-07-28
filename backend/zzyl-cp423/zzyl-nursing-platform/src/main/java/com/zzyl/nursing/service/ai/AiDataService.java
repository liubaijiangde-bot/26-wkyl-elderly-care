package com.zzyl.nursing.service.ai;

import com.zzyl.nursing.domain.Elder;
import com.zzyl.nursing.domain.HealthAssessment;
import com.zzyl.nursing.service.IElderService;
import com.zzyl.nursing.service.IHealthAssessmentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * AI 数据查询服务
 * <p>
 * 为 AI 助手提供养老院数据查询能力，包括：
 * - 查询老人的基本信息
 * - 查询老人的健康信息
 *
 * @author alexis
 * @date 2026-07-28
 */
@Service
public class AiDataService {

    @Autowired
    private IElderService elderService;

    @Autowired
    private IHealthAssessmentService healthAssessmentService;

    /**
     * 查询老人基本信息
     *
     * @param keyword 搜索关键词（姓名或身份证号）
     * @return 格式化的老人基本信息文本
     */
    public String queryElderBasicInfo(String keyword) {
        Elder query = new Elder();
        // 尝试用姓名或身份证号查询
        if (keyword != null && !keyword.trim().isEmpty()) {
            query.setName(keyword);
        }
        List<Elder> elders = elderService.selectElderList(query);

        if (elders == null || elders.isEmpty()) {
            // 尝试用身份证号查询
            if (keyword != null && !keyword.trim().isEmpty()) {
                Elder queryByIdCard = new Elder();
                queryByIdCard.setIdCardNo(keyword);
                elders = elderService.selectElderList(queryByIdCard);
            }
        }

        if (elders == null || elders.isEmpty()) {
            return "未查询到相关老人信息，请提供更准确的老人姓名或身份证号。";
        }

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

    /**
     * 查询老人健康评估信息
     *
     * @param keyword 搜索关键词（老人姓名）
     * @return 格式化的健康信息文本
     */
    public String queryElderHealthInfo(String keyword) {
        HealthAssessment query = new HealthAssessment();
        if (keyword != null && !keyword.trim().isEmpty()) {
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

    private String nullToEmpty(String str) {
        return str != null && !str.isEmpty() ? str : "未填写";
    }
}
