package com.zzyl.nursing.job;

import com.zzyl.nursing.service.IReservationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * @author 文風清
 * @Param  预约过期状态更新定时任务
 */
@Component("reservationJob")
@Slf4j
public class ReservationJob {

    @Autowired
    private IReservationService reservationService;

    public void updateReservationStatusJob() {
        reservationService.updateReservationStatus();
        log.info("定时更新预约过期状态成功！");
    }
}
