package com.wkyl.nursing.service.ai;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.wkyl.common.ai.DeepSeekInvoker;
import com.wkyl.common.utils.StringUtils;
import com.wkyl.nursing.domain.AlertData;
import com.wkyl.nursing.service.IAlertDataService;
import com.wkyl.nursing.vo.ai.AiAlertAnalysisResult;
import com.wkyl.nursing.vo.ai.AiAlertItem;
import com.wkyl.nursing.vo.ai.AiDailyReportResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 报警数据 AI 智能分析服务
 * <p>
 * 把「规则引擎触发的传统报警」升级为「AI 辅助决策」：
 * 1. 批量拉取报警数据（待处理/指定ID），交给大模型生成逐条处理建议（优先级/处置动作/注意事项）
 * 2. AI 建议回填到 processingResult，可选自动标记已处理（processorName=AI智能分析）
 * 3. 按天聚合报警统计，由大模型生成护理日报（夜间离床、心率异常等场景的异常摘要与干预建议）
 * <p>
 * 典型场景：智能床位夜间离床报警 -> AI 判断风险等级并给出「立即查看老人状态/安抚后复测/记录交班」等建议。
 *
 * @author alexis
 * @date 2026-08-08
 */
@Service
public class AiAlertAnalysisService {

    private static final Logger log = LoggerFactory.getLogger(AiAlertAnalysisService.class);

    /** 单次最多交给模型分析的报警条数（控制 token 成本） */
    private static final int MAX_ANALYZE_ALERTS = 50;

    /** 日报中送入模型的报警明细上限 */
    private static final int MAX_REPORT_DETAILS = 15;

    private static final DateTimeFormatter DAY_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final String AI_PROCESSOR_NAME = "AI智能分析";

    @Autowired
    private IAlertDataService alertDataService;

    @Autowired
    private DeepSeekInvoker deepSeekInvoker;

    /**
     * 分析指定报警数据，并把 AI 处理建议回填到 processingResult
     *
     * @param alertIds   报警数据ID集合；为空则自动取未处理报警
     * @param autoHandle 是否自动标记已处理（默认 true）
     * @param limit      分析条数上限
     */
    public AiAlertAnalysisResult analyzeAlerts(List<Long> alertIds, Boolean autoHandle, Integer limit) {
        boolean handle = autoHandle == null || autoHandle;
        int max = limit != null && limit > 0 ? Math.min(limit, MAX_ANALYZE_ALERTS) : 20;

        // 1. 加载报警数据
        List<AlertData> alerts = loadAlerts(alertIds, max);
        if (alerts.isEmpty()) {
            AiAlertAnalysisResult empty = new AiAlertAnalysisResult();
            empty.setTotal(0);
            empty.setHandled(0);
            empty.setSummary("没有待分析的报警数据。");
            empty.setItems(new ArrayList<>());
            return empty;
        }

        // 2. 交给大模型生成逐条建议
        AiJsonResult aiResult = callAiForAlertSuggestions(alerts);
        JSONObject aiJson = aiResult.json;

        // 3. 回填处理结果
        List<AiAlertItem> items = new ArrayList<>();
        int handledCount = 0;
        Map<Long, AlertData> alertMap = alerts.stream()
                .collect(Collectors.toMap(AlertData::getId, a -> a, (a, b) -> a));
        JSONArray aiItems = aiJson != null ? aiJson.getJSONArray("items") : null;
        if (aiItems != null) {
            for (int i = 0; i < aiItems.size(); i++) {
                JSONObject item = aiItems.getJSONObject(i);
                Long alertId = item.getLong("alertId");
                if (alertId == null) {
                    continue;
                }
                AlertData alert = alertMap.get(alertId);
                if (alert == null) {
                    continue;
                }
                String priority = item.getString("priority");
                String suggestion = item.getString("suggestion");
                String action = item.getString("action");

                AiAlertItem vo = new AiAlertItem();
                vo.setAlertId(alertId);
                vo.setDeviceName(alert.getDeviceName());
                vo.setAlertReason(alert.getAlertReason());
                vo.setDataValue(alert.getDataValue());
                vo.setAlertTime(formatTime(alert.getCreateTime()));
                vo.setPriority(priority);
                vo.setSuggestion(suggestion);
                vo.setAction(action);

                // 仅对待处理的报警回填，避免覆盖人工处理记录
                if (alert.getStatus() != null && alert.getStatus() == 0) {
                    String processingResult = buildProcessingResult(priority, suggestion, action);
                    if (handle) {
                        handledCount += alertDataService.handleAlertData(
                                alertId, processingResult, LocalDateTime.now(), null, AI_PROCESSOR_NAME);
                        vo.setBackfilled(true);
                    } else {
                        AlertData update = new AlertData();
                        update.setId(alertId);
                        update.setProcessingResult(processingResult);
                        handledCount += alertDataService.updateById(update) ? 1 : 0;
                        vo.setBackfilled(true);
                    }
                } else {
                    vo.setBackfilled(false);
                }
                items.add(vo);
            }
        }

        // 4. 组装结果
        AiAlertAnalysisResult result = new AiAlertAnalysisResult();
        result.setTotal(alerts.size());
        result.setHandled(handledCount);
        result.setItems(items);
        result.setSummary(aiJson != null ? aiJson.getString("summary") : null);
        result.setRawText(aiResult.raw);
        return result;
    }

    /**
     * 生成指定日期的护理日报（报警统计 + AI 异常摘要与处理建议）
     */
    public AiDailyReportResult generateDailyReport(String date) {
        LocalDate targetDay;
        try {
            targetDay = date != null && !date.isEmpty()
                    ? LocalDate.parse(date, DAY_FORMATTER)
                    : LocalDate.now();
        } catch (Exception e) {
            log.warn("解析日报日期失败，使用今天: {}", date, e);
            targetDay = LocalDate.now();
        }
        LocalDateTime start = targetDay.atStartOfDay();
        LocalDateTime end = targetDay.atTime(LocalTime.MAX);

        // 1. 查询当日报警
        LambdaQueryWrapper<AlertData> wrapper = new LambdaQueryWrapper<>();
        wrapper.between(AlertData::getCreateTime, start, end)
               .orderByDesc(AlertData::getCreateTime);
        List<AlertData> alerts = alertDataService.list(wrapper);
        if (alerts == null) {
            alerts = new ArrayList<>();
        }

        // 2. 统计
        long total = alerts.size();
        long unhandled = alerts.stream().filter(a -> a.getStatus() != null && a.getStatus() == 0).count();
        Map<Integer, Long> byType = new HashMap<>();
        Map<String, Long> deviceCount = new LinkedHashMap<>();
        for (AlertData a : alerts) {
            byType.merge(a.getType() == null ? -1 : a.getType(), 1L, Long::sum);
            String deviceName = StringUtils.isNotEmpty(a.getDeviceName()) ? a.getDeviceName() : "未知设备";
            deviceCount.merge(deviceName, 1L, Long::sum);
        }
        List<Map<String, Object>> topDevices = deviceCount.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(5)
                .map(e -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("deviceName", e.getKey());
                    m.put("count", e.getValue());
                    return m;
                })
                .collect(Collectors.toList());

        // 3. 交给大模型生成护理日报
        String aiReport = callAiForDailyReport(targetDay, total, unhandled, byType, topDevices, alerts);

        AiDailyReportResult result = new AiDailyReportResult();
        result.setDate(targetDay.format(DAY_FORMATTER));
        result.setTotal(total);
        result.setUnhandled(unhandled);
        result.setByType(byType);
        result.setTopDevices(topDevices);
        result.setAiReport(aiReport);
        return result;
    }

    // ==================== 内部方法 ====================

    private List<AlertData> loadAlerts(List<Long> alertIds, int max) {
        LambdaQueryWrapper<AlertData> wrapper = new LambdaQueryWrapper<>();
        if (alertIds != null && !alertIds.isEmpty()) {
            wrapper.in(AlertData::getId, alertIds);
        } else {
            wrapper.eq(AlertData::getStatus, 0);
        }
        wrapper.orderByDesc(AlertData::getCreateTime).last("limit " + max);
        List<AlertData> alerts = alertDataService.list(wrapper);
        return alerts != null ? alerts : new ArrayList<>();
    }

    /**
     * 调用大模型生成逐条报警的处理建议（严格 JSON）
     */
    private AiJsonResult callAiForAlertSuggestions(List<AlertData> alerts) {
        StringBuilder detail = new StringBuilder();
        for (AlertData a : alerts) {
            detail.append("{\"alertId\":").append(a.getId())
                    .append(",\"deviceName\":\"").append(nvl(a.getDeviceName()))
                    .append("\",\"accessLocation\":\"").append(nvl(a.getAccessLocation()))
                    .append("\",\"functionId\":\"").append(nvl(a.getFunctionId()))
                    .append("\",\"dataValue\":\"").append(nvl(a.getDataValue()))
                    .append("\",\"alertReason\":\"").append(nvl(a.getAlertReason()))
                    .append("\",\"type\":\"").append(a.getType() != null && a.getType() == 1 ? "设备异常" : "老人异常")
                    .append("\",\"time\":\"").append(formatTime(a.getCreateTime()))
                    .append("\"}\n");
        }

        String systemPrompt = "你是一位养老院护理安全专家，擅长根据智能床位/设备的报警数据给出专业的处理建议。" +
                "你需要逐条分析报警，判断风险优先级（高/中/低），并给出可执行的处理建议和处置动作。" +
                "只输出一个JSON对象，不要输出任何解释或markdown代码块标记。";
        String userPrompt = "请分析以下" + alerts.size() + "条报警数据：\n" + detail +
                "\n返回严格JSON格式：{\"summary\":\"整体异常摘要（一句话）\",\"items\":[" +
                "{\"alertId\":123,\"priority\":\"高\",\"suggestion\":\"处理建议（1-2句，结合老人安全）\",\"action\":\"处置动作（如：立即查看老人状态、通知值班护理员、安抚后复测）\"}]}";

        String response = deepSeekInvoker.chat(systemPrompt, userPrompt);
        return new AiJsonResult(parseJsonResponse(response), isAiError(response) ? response : null);
    }

    /**
     * 调用大模型生成护理日报正文
     */
    private String callAiForDailyReport(LocalDate day, long total, long unhandled,
                                        Map<Integer, Long> byType, List<Map<String, Object>> topDevices,
                                        List<AlertData> alerts) {
        StringBuilder detail = new StringBuilder();
        int showCount = Math.min(alerts.size(), MAX_REPORT_DETAILS);
        for (int i = 0; i < showCount; i++) {
            AlertData a = alerts.get(i);
            detail.append("- 设备[").append(nvl(a.getDeviceName())).append("] ")
                    .append(a.getType() != null && a.getType() == 1 ? "设备异常" : "老人异常")
                    .append("，数据值[").append(nvl(a.getDataValue()))
                    .append("]，报警原因[").append(nvl(a.getAlertReason()))
                    .append("]，时间[").append(formatTime(a.getCreateTime())).append("]\n");
        }

        String systemPrompt = "你是一位养老院护理主任，负责每日巡视与安全管理。请根据当日报警统计生成一份专业的护理日报，" +
                "包含：一、今日报警概览；二、重点关注事件；三、风险提示；四、明日护理建议。语言简洁专业，使用Markdown格式。" +
                "不要编造统计数据之外的信息。";
        String userPrompt = "日期：" + day.format(DAY_FORMATTER) +
                "\n当日报警总数：" + total +
                "\n未处理报警数：" + unhandled +
                "\n按类型统计（0=老人异常,1=设备异常）：" + (byType.isEmpty() ? "无" : byType) +
                "\n报警最多的设备：" + (topDevices.isEmpty() ? "无" : topDevices) +
                "\n报警明细（最多" + showCount + "条）：\n" + (detail.length() == 0 ? "无" : detail) +
                "\n请生成护理日报。";

        String response = deepSeekInvoker.chat(systemPrompt, userPrompt);
        if (isAiError(response)) {
            log.error("AI护理日报生成失败: {}", response);
            return "【AI服务调用失败】" + response;
        }
        return response;
    }

    /**
     * 解析模型返回的 JSON，兼容 ```json 代码块包裹
     */
    private JSONObject parseJsonResponse(String response) {
        if (isAiError(response)) {
            log.error("AI报警分析调用失败: {}", response);
            return null;
        }
        String text = response == null ? "" : response.trim();
        if (text.startsWith("```")) {
            text = text.replaceAll("```json\\s*", "").replaceAll("```\\s*", "").trim();
        }
        try {
            return JSON.parseObject(text);
        } catch (Exception e) {
            log.warn("AI报警分析返回非JSON，原文: {}", text);
            return null;
        }
    }

    private boolean isAiError(String response) {
        return response == null || (response.startsWith("{\"error\"") || response.contains("\"error\": \"API Key"));
    }

    private String buildProcessingResult(String priority, String suggestion, String action) {
        StringBuilder sb = new StringBuilder("【AI智能分析】");
        if (StringUtils.isNotEmpty(priority)) {
            sb.append("优先级：").append(priority).append("；");
        }
        if (StringUtils.isNotEmpty(suggestion)) {
            sb.append("处理建议：").append(suggestion).append("；");
        }
        if (StringUtils.isNotEmpty(action)) {
            sb.append("处置动作：").append(action);
        }
        return sb.toString();
    }

    private String formatTime(LocalDateTime time) {
        return time == null ? "" : time.format(TIME_FORMATTER);
    }

    private String nvl(String str) {
        return str == null ? "" : str;
    }

    /** 模型返回结果（JSON + 原始文本兜底） */
    private static class AiJsonResult {
        final JSONObject json;
        final String raw;

        AiJsonResult(JSONObject json, String raw) {
            this.json = json;
            this.raw = raw;
        }
    }
}