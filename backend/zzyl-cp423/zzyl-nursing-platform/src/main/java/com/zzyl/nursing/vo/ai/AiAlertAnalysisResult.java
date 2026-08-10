package com.zzyl.nursing.vo.ai;

import lombok.Data;

import java.util.List;

/**
 * AI 报警智能分析结果
 */
@Data
public class AiAlertAnalysisResult {

    /** 本次参与分析的报警条数 */
    private Integer total;

    /** 成功回填处理结果的条数 */
    private Integer handled;

    /** AI生成的整体异常摘要 */
    private String summary;

    /** 逐条报警的AI分析建议 */
    private List<AiAlertItem> items;

    /** 模型原始返回（JSON解析失败时的兜底展示） */
    private String rawText;
}