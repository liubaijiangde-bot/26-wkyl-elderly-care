package com.wkyl.common.handler;

import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;
import org.apache.ibatis.type.MappedTypes;

import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;

/**
 * 兼容多种日期时间存储格式的 LocalDateTime 类型处理器
 * <p>
 * 数据库 device_data.alarm_time 等字段为 VARCHAR，历史数据为 ISO 格式
 * （如 2024-07-14T08:00:00），也有可能是标准格式（2024-07-14 08:00:00）。
 * 默认的 LocalDateTimeTypeHandler 直接调用 JDBC getObject(..., LocalDateTime.class)，
 * 遇到 ISO 字符串会抛出 SQLDataException，这里改为手动解析：
 * - 优先解析 ISO 本地日期时间（yyyy-MM-ddTHH:mm:ss）
 * - 其次解析标准格式（yyyy-MM-dd HH:mm:ss）
 * - 兼容 Timestamp / java.util.Date 类型
 * <p>
 * 使用方式：实体字段标注 @TableField(typeHandler = FlexibleLocalDateTimeTypeHandler.class)，
 * 或在 mapper XML 的 resultMap 中配置 typeHandler。
 *
 * @author alexis
 * @date 2026-08-08
 */
@MappedTypes(LocalDateTime.class)
public class FlexibleLocalDateTimeTypeHandler extends BaseTypeHandler<LocalDateTime> {

    private static final DateTimeFormatter STD_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public void setNonNullParameter(PreparedStatement ps, int i, LocalDateTime parameter, JdbcType jdbcType)
            throws SQLException {
        ps.setTimestamp(i, Timestamp.valueOf(parameter));
    }

    @Override
    public LocalDateTime getNullableResult(ResultSet rs, String columnName) throws SQLException {
        return parse(rs.getObject(columnName));
    }

    @Override
    public LocalDateTime getNullableResult(ResultSet rs, int columnIndex) throws SQLException {
        return parse(rs.getObject(columnIndex));
    }

    @Override
    public LocalDateTime getNullableResult(CallableStatement cs, int columnIndex) throws SQLException {
        return parse(cs.getObject(columnIndex));
    }

    /**
     * 兼容多种数据库返回类型：LocalDateTime / Timestamp / Date / String
     */
    private LocalDateTime parse(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof LocalDateTime) {
            return (LocalDateTime) value;
        }
        if (value instanceof Timestamp) {
            return ((Timestamp) value).toLocalDateTime();
        }
        if (value instanceof Date) {
            return ((Date) value).toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
        }
        String str = String.valueOf(value).trim();
        if (str.isEmpty() || "null".equalsIgnoreCase(str)) {
            return null;
        }
        // ISO 格式：2024-07-14T08:00:00（可能带毫秒/时区后缀）
        if (str.length() >= 19 && str.charAt(10) == 'T') {
            String normalized = str.substring(0, 19).replace('T', ' ');
            try {
                return LocalDateTime.parse(normalized, STD_FORMATTER);
            } catch (Exception ignored) {
            }
        }
        // 标准格式：2024-07-14 08:00:00（可能带 .0 毫秒后缀）
        if (str.length() >= 19) {
            try {
                return LocalDateTime.parse(str.substring(0, 19), STD_FORMATTER);
            } catch (Exception ignored) {
            }
        }
        // 最后尝试 ISO-8601 完整解析
        try {
            return LocalDateTime.parse(str);
        } catch (Exception e) {
            throw new IllegalArgumentException("无法解析日期时间字符串: " + str, e);
        }
    }
}