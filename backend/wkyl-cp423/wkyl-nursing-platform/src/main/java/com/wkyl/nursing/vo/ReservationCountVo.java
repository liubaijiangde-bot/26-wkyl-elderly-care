package com.wkyl.nursing.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 预约时间段剩余次数VO
 *
 * @author alexis
 * @date 2026-07-11
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReservationCountVo {

    /** 时间 */
    private String time;

    /** 剩余预约次数 */
    private Integer count;

}
