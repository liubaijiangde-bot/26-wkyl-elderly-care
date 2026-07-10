package com.zzyl.nursing.service.impl;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zzyl.common.ai.DeepSeekInvoker;
import com.zzyl.common.utils.PDFUtil;
import com.zzyl.nursing.domain.HealthAssessment;
import com.zzyl.nursing.mapper.HealthAssessmentMapper;
import com.zzyl.nursing.service.IHealthAssessmentService;
import com.zzyl.nursing.vo.HealthAssessmentVo;
import com.zzyl.oss.AliyunOSSOperator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 健康评估Service业务层处理
 *
 * @author alexis
 * @date 2026-07-10
 */
@Service
public class HealthAssessmentServiceImpl extends ServiceImpl<HealthAssessmentMapper, HealthAssessment> implements IHealthAssessmentService {

    private static final Logger log = LoggerFactory.getLogger(HealthAssessmentServiceImpl.class);

    @Autowired
    private HealthAssessmentMapper healthAssessmentMapper;

    @Autowired
    private AliyunOSSOperator aliyunOSSOperator;

    @Autowired
    private DeepSeekInvoker deepSeekInvoker;

    private static final String SYSTEM_PROMPT =
            "你是一位经验丰富的老年健康评估专家，擅长分析体检报告。" +
            "请根据体检报告文本，提取关键健康指标并给出专业分析结果。" +
            "返回严格的JSON格式数据，不要包含markdown代码块标记。";

    /**
     * 上传体检报告并触发智能评估
     * file 不为 null：直接上传文件 + 分析
     * file 为 null：从 assessment.physicalReportUrl 下载 PDF 再分析（第二步调用）
     */
    @Override
    public HealthAssessment uploadReportAndAssess(HealthAssessment assessment, MultipartFile file) {
        // 1. 获取PDF文本内容
        String reportText;
        if (file != null && !file.isEmpty()) {
            // 第一步：上传文件到OSS
            String reportUrl = uploadToOSS(file);
            assessment.setPhysicalReportUrl(reportUrl);
            reportText = extractPdfText(file);
        } else {
            // 第二步：文件已上传到OSS，从URL下载PDF
            String url = assessment.getPhysicalReportUrl();
            if (url == null || url.isEmpty()) {
                throw new RuntimeException("体检报告URL不能为空");
            }
            reportText = downloadAndExtractPdfText(url);
        }

        // 2. 插入记录
        assessment.setAssessmentTime(LocalDateTime.now());
        healthAssessmentMapper.insertHealthAssessment(assessment);

        // 3. 调用DeepSeek进行智能评估
        try {
            String aiResult = callAiForAssessment(reportText);
            log.info("AI评估完成，assessmentId={}", assessment.getId());
            parseAndUpdateAssessment(assessment, aiResult);
        } catch (Exception e) {
            log.error("AI评估失败，assessmentId={}", assessment.getId(), e);
            assessment.setRemark("AI评估异常: " + e.getMessage());
            healthAssessmentMapper.updateHealthAssessment(assessment);
        }

        return assessment;
    }

    @Override
    public HealthAssessmentVo selectHealthAssessmentDetailById(Long id) {
        HealthAssessment assessment = healthAssessmentMapper.selectHealthAssessmentById(id);
        if (assessment == null) return null;
        HealthAssessmentVo vo = new HealthAssessmentVo();
        BeanUtils.copyProperties(assessment, vo);
        return vo;
    }

    // ==================== 私有方法 ====================

    private String uploadToOSS(MultipartFile file) {
        try {
            return aliyunOSSOperator.upload(file.getBytes(), file.getOriginalFilename());
        } catch (Exception e) {
            log.error("OSS上传失败", e);
            throw new RuntimeException("体检报告上传失败: " + e.getMessage(), e);
        }
    }

    private String extractPdfText(MultipartFile file) {
        try {
            return PDFUtil.extractText(file.getBytes());
        } catch (Exception e) {
            log.error("PDF文本提取失败", e);
            throw new RuntimeException("PDF内容提取失败: " + e.getMessage(), e);
        }
    }

    /**
     * 从 OSS URL 下载PDF并提取文本
     */
    private String downloadAndExtractPdfText(String fileUrl) {
        try {
            log.info("从OSS下载PDF: {}", fileUrl);
            byte[] pdfBytes = aliyunOSSOperator.download(fileUrl);
            log.info("PDF下载完成，大小={} bytes", pdfBytes.length);
            return PDFUtil.extractText(pdfBytes);
        } catch (Exception e) {
            log.error("从OSS下载PDF失败", e);
            throw new RuntimeException("下载PDF失败: " + e.getMessage(), e);
        }
    }

    private String callAiForAssessment(String reportText) {
        if (reportText.length() > 30000) {
            reportText = reportText.substring(0, 30000);
        }
        return deepSeekInvoker.chat(SYSTEM_PROMPT, buildAssessmentPrompt(reportText));
    }

    private String buildAssessmentPrompt(String reportText) {
        return "请以一个专业医生的视角来分析这份体检报告，报告中包含了一些异常数据，我需要您对这些数据进行解读，并给出相应的健康建议。\n\n" +
                "体检内容如下：\n" + reportText + "\n\n" +
                "要求：\n" +
                "1. 提取体检报告中的\"总检日期\"；\n" +
                "2. 通过临床医学、疾病风险评估模型和数据智能分析，给该用户的风险等级和健康指数给出结果。风险等级分为：健康、提示、风险、危险、严重危险。健康指数范围为0至100分；\n" +
                "3. 根据用户身体各项指标数据，详细说明该用户各项风险等级的占比是多少，最多保留两位小数。结论格式：该用户健康占比20.00%，提示占比20.00%，风险占比20%，危险占比20%，严重危险占比20%；\n" +
                "4. 对于体检报告中的异常数据，请列出（异常数据的结论、体检项目名称、检查结果、参考值、单位、异常解读、建议）这7字段。解读异常数据，解决这些数据可能代表的健康问题或风险。分析可能的原因，包括但不限于生活习惯、饮食习惯、遗传因素等。基于这些异常数据和可能的原因，请给出具体的健康建议，包括饮食调整、运动建议、生活方式改变以及是否需要进一步检查或治疗等。\n" +
                "结论格式：异常数据的结论：肥胖，体检项目名称：体重指数BMI，检查结果：29.2，参考值>24，单位：-。异常解读：体重超标包括超重与肥胖。体重指数（BMI）=体重（kg）/身⾼（m）的平⽅，BMI≥24为超重，BMI≥28为肥胖；男性腰围≥90cm和⼥性腰围≥85cm为腹型肥胖。体重超标是⼀种由多因素（如遗传、进⻝油脂较多、运动少、疾病等）引起的慢性代谢性疾病，尤其是肥胖，已经被世界卫⽣组织列为导致疾病负担的⼗⼤危险因素之⼀。AI建议：采取综合措施预防和控制体重，积极改变⽣活⽅式，宜低脂、低糖、⾼纤维素膳⻝，多⻝果蔬及菌藻类⻝物，增加有氧运动。若有相关疾病（如⾎脂异常、⾼⾎压、糖尿病等）应积极治疗。\n" +
                "5. 根据这个体检报告的内容，分别给人体的8大系统打分，每项满分为100分，8大系统分别为：消化系统、呼吸系统、内分泌系统、免疫系统、循环系统、泌尿系统、运动系统、感官系统\n" +
                "6. 给体检报告做一个总结\n\n" +
                "输出要求：\n" +
                "最后，将以上结果输出为JSON格式，不要包含其他的文字说明，所有的返回结果都是json，详细格式如下：\n" +
                "{\n" +
                "  \"totalCheckDate\": \"YYYY-MM-DD\",\n" +
                "  \"healthAssessment\": {\n" +
                "    \"riskLevel\": \"健康/提示/风险/危险/严重危险\",\n" +
                "    \"healthIndex\": 85.5\n" +
                "  },\n" +
                "  \"riskDistribution\": {\n" +
                "    \"healthy\": 20.00,\n" +
                "    \"caution\": 20.00,\n" +
                "    \"risk\": 20.00,\n" +
                "    \"danger\": 20.00,\n" +
                "    \"severeDanger\": 20.00\n" +
                "  },\n" +
                "  \"abnormalData\": [\n" +
                "    {\n" +
                "      \"conclusion\": \"异常数据的结论\",\n" +
                "      \"examinationItem\": \"体检项目名称\",\n" +
                "      \"result\": \"检查结果\",\n" +
                "      \"referenceValue\": \"参考值\",\n" +
                "      \"unit\": \"单位\",\n" +
                "      \"interpret\": \"对于异常的结论进一步详细的说明\",\n" +
                "      \"advice\": \"针对于这一项的异常，给出一些健康的建议\"\n" +
                "    }\n" +
                "  ],\n" +
                "  \"systemScore\": {\n" +
                "    \"digestiveSystem\": 90,\n" +
                "    \"breathingSystem\": 100,\n" +
                "    \"senseSystem\": 95,\n" +
                "    \"motionSystem\": 80,\n" +
                "    \"urinarySystem\": 95,\n" +
                "    \"circulatorySystem\": 85,\n" +
                "    \"immuneSystem\": 100,\n" +
                "    \"endocrineSystem\": 90\n" +
                "  },\n" +
                "  \"summarize\": \"体检报告的总结\"\n" +
                "}";
    }

    private void parseAndUpdateAssessment(HealthAssessment assessment, String aiResult) {
        String cleaned = aiResult.trim();
        if (cleaned.startsWith("```")) {
            cleaned = cleaned.replaceAll("```json\\s*", "")
                             .replaceAll("```\\s*", "")
                             .trim();
        }

        try {
            JSONObject json = JSON.parseObject(cleaned);

            // 1. totalCheckDate — 提取总检日期
            if (json.containsKey("totalCheckDate")) {
                assessment.setTotalCheckDate(json.getString("totalCheckDate"));
            }

            // 2. healthAssessment — 风险等级 + 健康指数
            if (json.containsKey("healthAssessment")) {
                JSONObject ha = json.getJSONObject("healthAssessment");
                if (ha.containsKey("riskLevel")) {
                    assessment.setRiskLevel(ha.getString("riskLevel"));
                }
                if (ha.containsKey("healthIndex")) {
                    // 转为字符串，前端展示
                    assessment.setHealthScore(String.valueOf(ha.getDouble("healthIndex")));
                }
            }

            // 3. riskDistribution → diseaseRisk（JSON字符串，前端会JSON.parse）
            if (json.containsKey("riskDistribution")) {
                Object rd = json.get("riskDistribution");
                assessment.setDiseaseRisk(rd instanceof String ? (String) rd : JSON.toJSONString(rd));
            }

            // 4. abnormalData → abnormalAnalysis（JSON字符串）
            if (json.containsKey("abnormalData")) {
                Object ad = json.get("abnormalData");
                assessment.setAbnormalAnalysis(ad instanceof String ? (String) ad : JSON.toJSONString(ad));
            }

            // 5. systemScore（JSON字符串）
            if (json.containsKey("systemScore")) {
                Object ss = json.get("systemScore");
                assessment.setSystemScore(ss instanceof String ? (String) ss : JSON.toJSONString(ss));
            }

            // 6. summarize → reportSummary
            if (json.containsKey("summarize")) {
                assessment.setReportSummary(json.getString("summarize"));
            }

            // ★ 兜底逻辑：根据风险等级和健康指数决定入住建议和护理等级
            String risk = assessment.getRiskLevel();
            String score = assessment.getHealthScore();

            // 判定是否建议入住
            boolean shouldAdmit = false;
            if (risk != null && (risk.contains("风险") || risk.contains("危险"))) {
                shouldAdmit = true;
            }
            if (score != null) {
                try {
                    double scoreVal = Double.parseDouble(score.replaceAll("[^0-9.]", ""));
                    if (scoreVal < 80) shouldAdmit = true;
                } catch (NumberFormatException ignored) {}
            }
            assessment.setSuggestionForAdmission(shouldAdmit ? 1 : 0);

            // 护理等级：风险高/健康指数低 → 介护型护理
            if (shouldAdmit) {
                assessment.setNursingLevelName("介护型护理");
            } else {
                assessment.setNursingLevelName("自理型护理");
            }

        } catch (Exception e) {
            log.warn("AI结果JSON解析失败，assessmentId={}", assessment.getId(), e);
            assessment.setReportSummary(aiResult.length() > 500 ? aiResult.substring(0, 500) : aiResult);
        }

        assessment.setAssessmentTime(LocalDateTime.now());
        healthAssessmentMapper.updateHealthAssessment(assessment);
    }

    // ==================== CRUD ====================

    @Override
    public HealthAssessment selectHealthAssessmentById(Long id) {
        return healthAssessmentMapper.selectHealthAssessmentById(id);
    }

    @Override
    public List<HealthAssessment> selectHealthAssessmentList(HealthAssessment healthAssessment) {
        return healthAssessmentMapper.selectHealthAssessmentList(healthAssessment);
    }

    @Override
    public int insertHealthAssessment(HealthAssessment healthAssessment) {
        return healthAssessmentMapper.insertHealthAssessment(healthAssessment);
    }

    @Override
    public int updateHealthAssessment(HealthAssessment healthAssessment) {
        return healthAssessmentMapper.updateHealthAssessment(healthAssessment);
    }

    @Override
    public int deleteHealthAssessmentByIds(Long[] ids) {
        return healthAssessmentMapper.deleteHealthAssessmentByIds(ids);
    }

    @Override
    public int deleteHealthAssessmentById(Long id) {
        return healthAssessmentMapper.deleteHealthAssessmentById(id);
    }
}
