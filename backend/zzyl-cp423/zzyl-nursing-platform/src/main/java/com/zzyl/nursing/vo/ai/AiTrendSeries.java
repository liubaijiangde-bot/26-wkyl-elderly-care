package com.zzyl.nursing.vo.ai;

import lombok.Data;

import java.util.List;

/**
 * AI 健康周报-单个指标的时序曲线
 */
@Data
public class AiTrendSeries {

    /** 指标显示名，如：心率(bpm) */
    private String label;

    /** 日期序列，如 [07.01, 07.02, ...] */
    private List<String> dates;

    /** 每日均值序列 */
    private List<Double> values;

    /** 周平均值 */
    private Double avg;

    /** 周最小值 */
    private Double min;

    /** 周最大值 */
    private Double max;

    /** 趋势：上升 / 下降 / 平稳 */
    private String trend;
}