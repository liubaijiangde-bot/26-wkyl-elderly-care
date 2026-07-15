package com.zzyl.nursing.service;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.extension.service.IService;
import com.zzyl.common.core.page.TableDataInfo;
import com.zzyl.nursing.domain.AlertData;

/**
 * 报警数据Service接口
 *
 * @author alexis
 * @date 2026-07-15
 */
public interface IAlertDataService extends IService<AlertData>
{
    /**
     * 分页查询报警数据
     *
     * @param alertData 查询条件
     * @param pageNum   页码
     * @param pageSize  每页大小
     * @param startTime 开始报警时间
     * @param endTime   结束报警时间
     * @return 分页结果
     */
    TableDataInfo selectAlertDataPage(AlertData alertData, Integer pageNum, Integer pageSize,
                                       LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 处理报警数据
     *
     * @param id               报警数据ID
     * @param processingResult 处理结果
     * @param processingTime   处理时间
     * @param processorId      处理人ID
     * @param processorName    处理人名称
     * @return 结果
     */
    int handleAlertData(Long id, String processingResult, LocalDateTime processingTime, Long processorId, String processorName);
}
