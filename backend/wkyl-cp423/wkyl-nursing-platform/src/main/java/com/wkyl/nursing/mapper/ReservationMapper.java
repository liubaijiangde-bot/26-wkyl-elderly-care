package com.wkyl.nursing.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.wkyl.nursing.domain.Reservation;
import org.apache.ibatis.annotations.Mapper;

import com.wkyl.nursing.vo.ReservationCountVo;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 参观预约Mapper接口
 *
 * @author alexis
 * @date 2026-07-11
 */
@Mapper
public interface ReservationMapper extends BaseMapper<Reservation> {

    /**
     * 查询参观预约列表
     *
     * @param reservation 参观预约
     * @return 参观预约集合
     */
    List<Reservation> selectReservationList(Reservation reservation);

    /**
     * 查询每个时间段剩余预约次数
     *
     * @param startTime 开始时间
     * @param endTime   结束时间
     * @return 各时间段剩余次数列表
     */
    List<ReservationCountVo> countByTime(@Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime);

}
