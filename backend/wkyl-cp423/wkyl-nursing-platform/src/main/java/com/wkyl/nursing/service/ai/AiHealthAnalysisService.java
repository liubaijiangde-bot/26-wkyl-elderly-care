package com.wkyl.nursing.service.ai;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.wkyl.common.ai.DeepSeekInvoker;
import com.wkyl.common.constant.CacheConstants;
import com.wkyl.common.utils.StringUtils;
import com.wkyl.nursing.domain.HealthAssessment;
import com.wkyl.nursing.service.IDeviceDataService;
import com.wkyl.nursing.service.IHealthAssessmentService;
import com.wkyl.nursing.vo.DeviceTrendPoint;
import com.wkyl.nursing.vo.ai.AiTrendSeries;
import com.wkyl.nursing.vo.ai.AiWeeklyHealthReport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 健康数据分析服务（AI 健康周报）
 * <p>
 * 基于智能床位/设备上报的时序数据（device_data），按天聚合每个指标的平均/最值/趋势，
 * 并结合 health_assessment 的异常分析(abnormalAnalysis)、报告总结(reportSummary)，
 * 由大模型生成自然语言周报：睡眠/心率/体温等指标分析 + 健康趋势 + 护理干预建议。
 * 图表数据（chartData）+ AI 文案（aiReport）一起返回前端，演示效果好。
 * <p>
 * 时序查询使用原生 SQL（STR_TO_DATE 解析 alarm_time），兼容 ISO/标准字符串格式。
 * 报告结果按周缓存到 Redis（TTL 6h），避免重复调用大模型。
 *
 * @author alexis
 * @date 2026-08-08
 */
@Service
public class AiHealthAnalysisService {

    private static final Logger log = LoggerFactory.getLogger(AiHealthAnalysisService.class);

    private static final DateTimeFormatter DAY_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter MD_FORMATTER = DateTimeFormatter.ofPattern("MM.dd");

    /** 健康周报 Redis 缓存过期时间（小时） */
    private static final long REPORT_EXPIRE_HOURS = 6;

    /** 指标显示名映射（物模型 functionId -> 中文名） */
    private static final Map<String, String> FUNCTION_LABELS = new LinkedHashMap<>();

    static {
        FUNCTION_LABELS.put("HeartRate", "心率(bpm)");
        FUNCTION_LABELS.put("BodyTemperature", "体温(℃)");
        FUNCTION_LABELS.put("BloodOxygen", "血氧饱和度(%)");
        FUNCTION_LABELS.put("RespirationRate", "呼吸频率(次/分)");
        FUNCTION_LABELS.put("SleepDuration", "睡眠时长(小时)");
        FUNCTION_LABELS.put("BedLeave", "离床次数(次)");
        FUNCTION_LABELS.put("BedOccupancy", "在床状态");
        FUNCTION_LABELS.put("FallDetection", "跌倒检测");
        FUNCTION_LABELS.put("BloodPressure", "血压(mmHg)");
    }

    @Autowired
    private IDeviceDataService deviceDataService;

    @Autowired
    private IHealthAssessmentService healthAssessmentService;

    @Autowired
    private DeepSeekInvoker deepSeekInvoker;

    @Autowired(required = false)
    private RedisTemplate<String, String> redisTemplate;

    /**
     * 生成某设备在指定周的 AI 健康周报
     *
     * @param iotId         物联网设备ID
     * @param elderName     老人姓名（可选，用于关联健康评估上下文）
     * @param referenceDate 参考日期（yyyy-MM-dd），取该日期所在周
     */
    public AiWeeklyHealthReport generateWeeklyReport(String iotId, String elderName, String referenceDate) {
        if (StringUtils.isEmpty(iotId)) {
            throw new IllegalArgumentException("iotId 不能为空");
        }

        // 1. 计算周范围（周一 ~ 周日）
        LocalDate refDay;
        try {
            refDay = StringUtils.isNotEmpty(referenceDate)
                    ? LocalDate.parse(referenceDate, DAY_FORMATTER)
                    : LocalDate.now();
        } catch (Exception e) {
            log.warn("解析参考日期失败，使用本周: {}", referenceDate, e);
            refDay = LocalDate.now();
        }
        LocalDate monday = refDay.with(DayOfWeek.MONDAY);
        LocalDate sunday = monday.plusDays(6);
        LocalDateTime start = monday.atStartOfDay();
        LocalDateTime end = sunday.atTime(LocalTime.MAX);
        String weekStart = monday.format(DAY_FORMATTER);
        String weekEnd = sunday.format(DAY_FORMATTER);

        // 2. 缓存优先（按设备+周）
        String cacheKey = CacheConstants.AI_HEALTH_WEEKLY_REPORT + iotId + ":" + weekStart;
        AiWeeklyHealthReport cached = readCache(cacheKey);
        if (cached != null) {
            log.info("AI健康周报命中缓存 [iotId={}, weekStart={}]", iotId, weekStart);
            return cached;
        }

        // 3. 查询时序数据并聚合
        List<DeviceTrendPoint> points = deviceDataService.selectDeviceTrend(iotId, start, end);
        Map<String, AiTrendSeries> chartData = buildChartData(points, monday);

        // 4. 关联健康评估上下文
        HealthAssessment assessment = loadLatestAssessment(elderName);

        // 5. 生成 AI 周报
        String aiReport = callAiForWeeklyReport(iotId, elderName, weekStart, weekEnd, chartData, assessment);

        // 6. 组装并缓存
        AiWeeklyHealthReport report = new AiWeeklyHealthReport();
        report.setIotId(iotId);
        report.setElderName(elderName);
        report.setWeekStart(weekStart);
        report.setWeekEnd(weekEnd);
        report.setChartData(chartData);
        report.setAssessment(assessment);
        report.setAiReport(aiReport);
        writeCache(cacheKey, report);
        return report;
    }

    /**
     * 查询设备具备的功能标识及最近上报时间
     */
    public List<Map<String, Object>> listFunctions(String iotId) {
        return deviceDataService.selectDeviceFunctions(iotId);
    }

    // ==================== 数据聚合 ====================

    /**
     * 按功能标识 + 天聚合：每日均值、周均值/最值/趋势
     */
    private Map<String, AiTrendSeries> buildChartData(List<DeviceTrendPoint> points, LocalDate monday) {
        // functionId -> (LocalDate -> 数值列表)
        Map<String, Map<LocalDate, List<Double>>> grouped = new LinkedHashMap<>();
        for (DeviceTrendPoint p : points) {
            if (p.getAlarmTime() == null || StringUtils.isEmpty(p.getDataValue()) || StringUtils.isEmpty(p.getFunctionId())) {
                continue;
            }
            double value;
            try {
                value = Double.parseDouble(p.getDataValue().trim());
            } catch (NumberFormatException e) {
                continue; // 非数值（如开关状态文本）跳过
            }
            grouped.computeIfAbsent(p.getFunctionId(), k -> new LinkedHashMap<>())
                    .computeIfAbsent(p.getAlarmTime().toLocalDate(), k -> new ArrayList<>())
                    .add(value);
        }

        Map<String, AiTrendSeries> result = new LinkedHashMap<>();
        for (Map.Entry<String, Map<LocalDate, List<Double>>> entry : grouped.entrySet()) {
            String functionId = entry.getKey();
            Map<LocalDate, List<Double>> byDay = entry.getValue();

            List<String> dates = new ArrayList<>();
            List<Double> dailyAvgs = new ArrayList<>();
            double sum = 0;
            double min = Double.MAX_VALUE;
            double max = -Double.MAX_VALUE;
            int count = 0;
            for (int i = 0; i < 7; i++) {
                LocalDate day = monday.plusDays(i);
                List<Double> values = byDay.get(day);
                if (values == null || values.isEmpty()) {
                    dates.add(day.format(MD_FORMATTER));
                    dailyAvgs.add(null);
                    continue;
                }
                double avg = values.stream().mapToDouble(Double::doubleValue).average().orElse(0);
                dates.add(day.format(MD_FORMATTER));
                dailyAvgs.add(round(avg));
                sum += avg;
                count++;
                for (double v : values) {
                    min = Math.min(min, v);
                    max = Math.max(max, v);
                }
            }

            AiTrendSeries series = new AiTrendSeries();
            series.setLabel(FUNCTION_LABELS.getOrDefault(functionId, functionId));
            series.setDates(dates);
            series.setValues(dailyAvgs);
            series.setAvg(count > 0 ? round(sum / count) : null);
            series.setMin(count > 0 ? round(min) : null);
            series.setMax(count > 0 ? round(max) : null);
            series.setTrend(computeTrend(dailyAvgs));
            result.put(functionId, series);
        }
        return result;
    }

    /**
     * 趋势判断：后半周均值 vs 前半周均值（有数据的天数）
     */
    private String computeTrend(List<Double> dailyAvgs) {
        List<Double> first = new ArrayList<>();
        List<Double> last = new ArrayList<>();
        for (int i = 0; i < dailyAvgs.size(); i++) {
            Double v = dailyAvgs.get(i);
            if (v == null) {
                continue;
            }
            if (i < 3) {
                first.add(v);
            } else if (i >= 4) {
                last.add(v);
            }
        }
        if (first.isEmpty() || last.isEmpty()) {
            return "平稳";
        }
        double f = first.stream().mapToDouble(Double::doubleValue).average().orElse(0);
        double l = last.stream().mapToDouble(Double::doubleValue).average().orElse(0);
        double diff = l - f;
        double threshold = Math.max(Math.abs(f) * 0.05, 0.5);
        if (diff > threshold) {
            return "上升";
        }
        if (diff < -threshold) {
            return "下降";
        }
        return "平稳";
    }

    private HealthAssessment loadLatestAssessment(String elderName) {
        if (StringUtils.isEmpty(elderName)) {
            return null;
        }
        try {
            LambdaQueryWrapper<HealthAssessment> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(HealthAssessment::getElderName, elderName)
                   .orderByDesc(HealthAssessment::getAssessmentTime)
                   .last("limit 1");
            List<HealthAssessment> list = healthAssessmentService.list(wrapper);
            return list != null && !list.isEmpty() ? list.get(0) : null;
        } catch (Exception e) {
            log.warn("查询健康评估上下文失败 [elderName={}]", elderName, e);
            return null;
        }
    }

    // ==================== AI 周报生成 ====================

    private String callAiForWeeklyReport(String iotId, String elderName, String weekStart, String weekEnd,
                                         Map<String, AiTrendSeries> chartData, HealthAssessment assessment) {
        if (chartData.isEmpty()) {
            return "本周（" + weekStart + " ~ " + weekEnd + "）该设备暂无有效监测数据，无法生成健康周报。请确认设备是否正常上报数据。";
        }

        StringBuilder stats = new StringBuilder();
        for (Map.Entry<String, AiTrendSeries> entry : chartData.entrySet()) {
            AiTrendSeries s = entry.getValue();
            stats.append("- ").append(s.getLabel())
                    .append("：周均 ").append(s.getAvg() == null ? "--" : s.getAvg())
                    .append("，最低 ").append(s.getMin() == null ? "--" : s.getMin())
                    .append("，最高 ").append(s.getMax() == null ? "--" : s.getMax())
                    .append("，趋势：").append(s.getTrend())
                    .append("（每日值：").append(s.getValues()).append("）\n");
        }

        String assessmentText;
        if (assessment == null) {
            assessmentText = "未提供健康评估报告，仅基于设备监测数据分析。";
        } else {
            assessmentText = "健康评分：" + nvl(assessment.getHealthScore())
                    + "；风险等级：" + nvl(assessment.getRiskLevel())
                    + "；护理等级：" + nvl(assessment.getNursingLevelName())
                    + "；疾病风险：" + nvl(assessment.getDiseaseRisk())
                    + "；异常分析：" + nvl(assessment.getAbnormalAnalysis())
                    + "；报告总结：" + nvl(assessment.getReportSummary());
        }

        String systemPrompt = "你是一位养老院健康管理专家，擅长解读智能床位/穿戴设备的健康监测数据。" +
                "请基于设备时序数据和健康评估报告生成一份专业的《健康周报》，" +
                "包含：一、本周健康概览；二、各项指标分析（心率/体温/睡眠等）；三、异常与风险提示；四、护理与干预建议。" +
                "要求：只基于提供的数据分析，不得编造；使用Markdown格式；语言通俗易懂，便于护理员执行。";
        String userPrompt = "老人姓名：" + (StringUtils.isEmpty(elderName) ? "未知" : elderName) +
                "\n统计周期：" + weekStart + " ~ " + weekEnd +
                "\n设备功能统计：\n" + stats +
                "\n健康评估上下文：\n" + assessmentText +
                "\n请生成健康周报。";

        String response = deepSeekInvoker.chat(systemPrompt, userPrompt);
        if (response != null && response.startsWith("{\"error\"")) {
            log.error("AI健康周报生成失败: {}", response);
            return "【AI服务调用失败】" + response;
        }
        return response;
    }

    // ==================== Redis 缓存 ====================

    private AiWeeklyHealthReport readCache(String key) {
        if (redisTemplate == null) {
            return null;
        }
        try {
            String json = redisTemplate.opsForValue().get(key);
            return json != null ? JSON.parseObject(json, AiWeeklyHealthReport.class) : null;
        } catch (Exception e) {
            log.warn("读取AI健康周报缓存失败 [key={}]", key, e);
            return null;
        }
    }

    private void writeCache(String key, AiWeeklyHealthReport report) {
        if (redisTemplate == null) {
            return;
        }
        try {
            redisTemplate.opsForValue().set(key, JSON.toJSONString(report), REPORT_EXPIRE_HOURS, TimeUnit.HOURS);
        } catch (Exception e) {
            log.warn("写入AI健康周报缓存失败 [key={}]", key, e);
        }
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private String nvl(String str) {
        return str == null ? "" : str;
    }
}