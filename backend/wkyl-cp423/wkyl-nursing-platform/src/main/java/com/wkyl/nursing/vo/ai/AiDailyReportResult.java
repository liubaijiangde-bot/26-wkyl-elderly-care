package com.wkyl.nursing.vo.ai;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * AI 护理日报结果
 */
@Data
public class AiDailyReportResult {

    /** 日报日期 yyyy-MM-dd */
    private String date;

    /** 当日报警总数 */
    private Long total;

    /** 当日未处理报警数 */
    private Long unhandled;

    /** 按报警类型统计：0-老人异常，1-设备异常 */
    private Map<Integer, Long> byType;

    /** 报警最多的设备 Top N */
    private List<Map<String, Object>> topDevices;

    /** AI生成的护理日报正文（Markdown） */
    private String aiReport;
}