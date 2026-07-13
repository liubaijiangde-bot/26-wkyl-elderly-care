package com.zzyl.nursing.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zzyl.common.utils.SecurityUtils;
import com.zzyl.common.utils.UserThreadLocal;
import com.zzyl.nursing.domain.Reservation;
import com.zzyl.nursing.mapper.ReservationMapper;
import com.zzyl.nursing.service.IReservationService;
import com.zzyl.nursing.vo.ReservationCountVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 参观预约Service业务层处理
 *
 * @author alexis
 * @date 2026-07-11
 */
@Service
public class ReservationServiceImpl extends ServiceImpl<ReservationMapper, Reservation> implements IReservationService {

    @Autowired
    private ReservationMapper reservationMapper;
    /**
     * 查询参观预约
     *
     * @param id 参观预约主键
     * @return 参观预约
     */
    @Override
    public Reservation selectReservationById(Long id) {
        return reservationMapper.selectById(id);
    }

    /**
     * 查询参观预约列表
     *
     * @param reservation 参观预约
     * @return 参观预约集合
     */
    @Override
    public List<Reservation> selectReservationList(Reservation reservation) {
        return reservationMapper.selectReservationList(reservation);
    }

    /**
     * 新增参观预约
     *
     * @param reservation 参观预约
     * @return 结果
     */
    @Override
    public int insertReservation(Reservation reservation) {
        return reservationMapper.insert(reservation);
    }

    /**
     * 修改参观预约
     *
     * @param reservation 参观预约
     * @return 结果
     */
    @Override
    public int updateReservation(Reservation reservation) {
        return reservationMapper.updateById(reservation);
    }

    /**
     * 查询当天取消预约数量
     * 状态为已取消(status=2)，且更新人为当前用户，更新时间在当天范围内
     *
     * @return 取消预约次数
     */
    @Override
    public int countCancelledToday() {
        // 获取当天开始时间和结束时间
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startTime = now.toLocalDate().atStartOfDay();
        LocalDateTime endTime = startTime.plusDays(1);

        // 获取当前用户ID（与MyMetaObjectHandler自动填充方式一致）
        Long userId = UserThreadLocal.getUserId();

        // 查询当天取消预约数量
        LambdaQueryWrapper<Reservation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Reservation::getStatus, 2)
                .eq(Reservation::getUpdateBy, userId)
                .apply("update_time >= {0} and update_time < {1}", startTime, endTime);

        return reservationMapper.selectCount(wrapper).intValue();
    }

    /**
     * 查询每个时间段剩余预约次数
     * 每个时间段默认容量为6次，剩余次数 = 6 - 已预约次数
     *
     * @param date 查询日期
     * @return 各时间段剩余次数列表
     */
    @Override
    public List<ReservationCountVo> countByTime(LocalDateTime date) {
        LocalDateTime startTime = date.toLocalDate().atStartOfDay();
        LocalDateTime endTime = startTime.plusDays(1);

        return reservationMapper.countByTime(startTime, endTime);
    }
/**
 * 更新预约状态过期
 */
    @Override
    public void updateReservationStatus() {
        // 1. 查询状态为待确认(0) 且 预约时间 <= 当前时间的预约
        List<Reservation> list = list(Wrappers.<Reservation>lambdaQuery()
                .eq(Reservation::getStatus, 0)
                .le(Reservation::getTime, LocalDateTime.now()));

        // 2. 修改为已过期(3)
        list.forEach(item -> item.setStatus(3));

        // 3. 批量更新
        updateBatchById(list);

    }

}
