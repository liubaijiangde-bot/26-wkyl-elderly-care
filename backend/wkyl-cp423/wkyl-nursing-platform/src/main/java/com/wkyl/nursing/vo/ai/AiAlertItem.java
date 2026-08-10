package com.wkyl.nursing.vo.ai;

import lombok.Data;

/**
 * AI 报警分析结果-单条报警项
 */
@Data
public class AiAlertItem {

    /** 报警数据ID */
    private Long alertId;

    /** 设备名称 */
    private String deviceName;

    /** 报警原因 */
    private String alertReason;

    /** 数据值 */
    private String dataValue;

    /** 报警时间 */
    private String alertTime;

    /** AI判定优先级：高/中/低 */
    private String priority;

    /** AI处理建议 */
    private String suggestion;

    /** 建议处理动作 */
    private String action;

    /** 是否已回填处理结果 */
    private Boolean backfilled;
}