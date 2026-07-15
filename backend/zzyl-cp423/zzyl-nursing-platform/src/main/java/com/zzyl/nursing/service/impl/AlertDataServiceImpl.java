package com.zzyl.nursing.service.impl;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zzyl.common.constant.HttpStatus;
import com.zzyl.common.core.page.TableDataInfo;
import com.zzyl.common.utils.StringUtils;
import com.zzyl.nursing.domain.AlertData;
import com.zzyl.nursing.mapper.AlertDataMapper;
import com.zzyl.nursing.service.IAlertDataService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 报警数据Service业务层处理
 *
 * @author alexis
 * @date 2026-07-15
 */
@Service
public class AlertDataServiceImpl extends ServiceImpl<AlertDataMapper, AlertData> implements IAlertDataService
{
    @Autowired
    private AlertDataMapper alertDataMapper;

    /**
     * 分页查询报警数据
     */
    @Override
    public TableDataInfo selectAlertDataPage(AlertData alertData, Integer pageNum, Integer pageSize,
                                              LocalDateTime startTime, LocalDateTime endTime) {
        LambdaQueryWrapper<AlertData> wrapper = new LambdaQueryWrapper<>();

        // 设备名称精确搜索
        if (StringUtils.isNotEmpty(alertData.getDeviceName())) {
            wrapper.eq(AlertData::getDeviceName, alertData.getDeviceName());
        }
        // 报警数据ID
        if (alertData.getId() != null) {
            wrapper.eq(AlertData::getId, alertData.getId());
        }
        // 状态筛选
        if (StringUtils.isNotEmpty(alertData.getStatus())) {
            wrapper.eq(AlertData::getStatus, alertData.getStatus());
        }
        // 时间范围筛选
        if (startTime != null) {
            wrapper.ge(AlertData::getCreateTime, startTime);
        }
        if (endTime != null) {
            wrapper.le(AlertData::getCreateTime, endTime);
        }

        wrapper.orderByDesc(AlertData::getCreateTime);

        Page<AlertData> page = new Page<>(pageNum, pageSize);
        page = page(page, wrapper);

        TableDataInfo tableData = new TableDataInfo();
        tableData.setCode(HttpStatus.SUCCESS);
        tableData.setMsg("操作成功");
        tableData.setRows(page.getRecords());
        tableData.setTotal(page.getTotal());
        return tableData;
    }

    /**
     * 处理报警数据
     */
    @Override
    public int handleAlertData(Long id, String processingResult, Long processorId, String processorName) {
        AlertData alertData = new AlertData();
        alertData.setId(id);
        alertData.setStatus("1");
        alertData.setProcessingResult(processingResult);
        alertData.setProcessorId(processorId);
        alertData.setProcessorName(processorName);
        alertData.setProcessingTime(LocalDateTime.now());
        return alertDataMapper.updateById(alertData);
    }
}
