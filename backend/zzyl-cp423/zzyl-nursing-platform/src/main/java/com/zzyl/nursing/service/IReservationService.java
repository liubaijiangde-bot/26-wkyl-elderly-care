package com.zzyl.nursing.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.zzyl.nursing.domain.Reservation;
import com.zzyl.nursing.vo.ReservationCountVo;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 参观预约Service接口
 *
 * @author alexis
 * @date 2026-07-11
 */
public interface IReservationService extends IService<Reservation> {

    /**
     * 查询参观预约
     *
     * @param id 参观预约主键
     * @return 参观预约
     */
    Reservation selectReservationById(Long id);

    /**
     * 查询参观预约列表
     *
     * @param reservation 参观预约
     * @return 参观预约集合
     */
    List<Reservation> selectReservationList(Reservation reservation);

    /**
     * 新增参观预约
     *
     * @param reservation 参观预约
     * @return 结果
     */
    int insertReservation(Reservation reservation);

    /**
     * 修改参观预约
     *
     * @param reservation 参观预约
     * @return 结果
     */
    int updateReservation(Reservation reservation);

    /**
     * 查询当天取消预约数量
     *
     * @return 取消预约次数
     */
    int countCancelledToday();

    /**
     * 查询每个时间段剩余预约次数
     *
     * @param date 查询日期
     * @return 各时间段剩余次数列表
     */
    List<ReservationCountVo> countByTime(LocalDateTime date);

    /**
     * 更新过期的预约状态（待确认且预约时间已过 -> 已过期）
     */
    void updateReservationStatus();

}
