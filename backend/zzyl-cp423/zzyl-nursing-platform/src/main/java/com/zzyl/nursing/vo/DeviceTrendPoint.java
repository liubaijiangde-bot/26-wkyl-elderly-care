package com.zzyl.nursing.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 设备时序数据点（AI健康分析用）
 * <p>
 * 通过原生SQL把 alarm_time 的 ISO/标准字符串统一解析为 LocalDateTime，
 * 避免实体 LocalDateTime 映射 VARCHAR 导致的 SQLDataException。
 *
 * @author alexis
 * @date 2026-08-08
 */
@Data
public class DeviceTrendPoint {

    /** 功能标识（物模型属性名） */
    private String functionId;

    /** 数据值 */
    private String dataValue;

    /** 数据上报时间（已解析） */
    private LocalDateTime alarmTime;
}