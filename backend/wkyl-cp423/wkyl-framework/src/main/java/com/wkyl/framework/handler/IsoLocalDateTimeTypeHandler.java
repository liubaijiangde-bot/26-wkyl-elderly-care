package com.wkyl.framework.handler;

import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;
import org.apache.ibatis.type.MappedJdbcTypes;
import org.apache.ibatis.type.MappedTypes;

import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 自定义 LocalDateTime 类型处理器
 * 兼容 ISO 格式（yyyy-MM-ddTHH:mm:ss）和标准格式（yyyy-MM-dd HH:mm:ss）的字符串
 * 解决数据库 VARCHAR 列存储日期字符串无法自动转换为 LocalDateTime 的问题
 *
 * @author alexis
 * @date 2026-07-21
 */
@MappedTypes(LocalDateTime.class)
@MappedJdbcTypes(JdbcType.VARCHAR)
public class IsoLocalDateTimeTypeHandler extends BaseTypeHandler<LocalDateTime> {

    private static final DateTimeFormatter STANDARD_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public void setNonNullParameter(PreparedStatement ps, int i, LocalDateTime parameter, JdbcType jdbcType) throws SQLException {
        // 写入数据库时使用标准格式（不带 T），与 createTime 等字段保持一致
        ps.setString(i, parameter.format(STANDARD_FORMATTER));
    }

    @Override
    public LocalDateTime getNullableResult(ResultSet rs, String columnName) throws SQLException {
        String value = rs.getString(columnName);
        return parse(value);
    }

    @Override
    public LocalDateTime getNullableResult(ResultSet rs, int columnIndex) throws SQLException {
        String value = rs.getString(columnIndex);
        return parse(value);
    }

    @Override
    public LocalDateTime getNullableResult(CallableStatement cs, int columnIndex) throws SQLException {
        String value = cs.getString(columnIndex);
        return parse(value);
    }

    /**
     * 解析日期字符串，兼容 ISO 格式和标准格式
     */
    private LocalDateTime parse(String value) {
        if (value == null || value.isEmpty()) {
            return null;
        }
        // ISO 格式：yyyy-MM-ddTHH:mm:ss 或 yyyy-MM-ddTHH:mm
        if (value.contains("T")) {
            return LocalDateTime.parse(value, DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        }
        // 标准格式：yyyy-MM-dd HH:mm:ss
        return LocalDateTime.parse(value, STANDARD_FORMATTER);
    }
}
