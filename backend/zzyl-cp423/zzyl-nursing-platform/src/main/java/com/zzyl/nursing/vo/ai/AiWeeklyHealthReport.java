package com.zzyl.nursing.vo.ai;

import com.zzyl.nursing.domain.HealthAssessment;
import lombok.Data;

import java.util.Map;

/**
 * AI 健康周报结果（图表数据 + AI自然语言报告）
 */
@Data
public class AiWeeklyHealthReport {

    /** 物联网设备ID */
    private String iotId;

    /** 老人姓名 */
    private String elderName;

    /** 周起始日期 yyyy-MM-dd */
    private String weekStart;

    /** 周结束日期 yyyy-MM-dd */
    private String weekEnd;

    /** 指标时序曲线：functionId -> series */
    private Map<String, AiTrendSeries> chartData;

    /** 关联的健康评估上下文（异常分析/报告总结等） */
    private HealthAssessment assessment;

    /** AI生成的自然语言周报（Markdown） */
    private String aiReport;
}