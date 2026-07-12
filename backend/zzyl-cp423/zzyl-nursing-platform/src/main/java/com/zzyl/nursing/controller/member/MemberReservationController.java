package com.zzyl.nursing.controller.member;

import cn.hutool.core.date.LocalDateTimeUtil;
import com.zzyl.common.core.controller.BaseController;
import com.zzyl.common.core.domain.R;
import com.zzyl.nursing.domain.Reservation;
import com.zzyl.nursing.domain.RoomType;
import com.zzyl.nursing.service.IReservationService;
import com.zzyl.nursing.service.IRoomTypeService;
import com.zzyl.nursing.vo.ReservationCountVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 小程序端 - 参观预约Controller
 *
 * @author alexis
 * @date 2026-07-11
 */
@Api(tags = "小程序-参观预约")
@RestController
@RequestMapping("/member/reservation")
public class MemberReservationController extends BaseController {

    @Autowired
    private IReservationService reservationService;

    /**
     * 查询当天取消预约数量
     * 当天取消预约次数大于3次，则不允许预约
     */
    @ApiOperation("查询当天取消预约数量")
    @GetMapping("/cancelled-count")
    public R<Integer> cancelledCount() {
        int count = reservationService.countCancelledToday();
        return R.ok(count);
    }
//    @GetMapping("/cancelled-count")
//    @ApiOperation("查询取消预约数量")
//    public R<Integer> getCancelledReservationCount() {
//        Long userId = UserThreadLocal.getUserId();
//        System.out.println("------" + userId);
//        return R.ok(1);
//    }
    /**
     * 查询每个时间段剩余预约次数
     *
     * @param time 时间戳（毫秒），指定要查询的日期
     */
    @ApiOperation("查询每个时间段剩余预约次数")
    @GetMapping("/countByTime")
    public R<List<ReservationCountVo>> countByTime(@ApiParam("时间戳") @RequestParam("time") Long time) {
        // 将时间戳转换为LocalDateTime
        java.time.LocalDateTime dateTime = LocalDateTimeUtil.of(time);
        List<ReservationCountVo> list = reservationService.countByTime(dateTime);
        return R.ok(list);
    }

    /**
     * 新增预约
     */
    @ApiOperation("新增预约")
    @PostMapping
    public R<Void> add(@ApiParam("预约信息") @RequestBody Reservation reservation) {
        if (reservation.getStatus() == null) {
            reservation.setStatus(0);
        }
        try {
            reservationService.insertReservation(reservation);
        } catch (org.springframework.dao.DuplicateKeyException e) {
            return R.fail("您在该时间段已预约，请勿重复提交");
        }
        return R.ok();
    }

    /**
     * 分页查询预约
     */
    @ApiOperation("分页查询预约")
    @GetMapping("/page")
    public R<Map<String, Object>> page(
            @ApiParam("页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @ApiParam("每页数量") @RequestParam(defaultValue = "10") Integer pageSize,
            @ApiParam("状态") Integer status) {
        startPage();
        Reservation query = new Reservation();
        query.setStatus(status);
        List<Reservation> list = reservationService.selectReservationList(query);
        com.github.pagehelper.PageInfo<Reservation> pageInfo = new com.github.pagehelper.PageInfo<>(list);

        Map<String, Object> data = new HashMap<>();
        data.put("total", pageInfo.getTotal());
        data.put("rows", list);
        data.put("code", 200);
        data.put("msg", "请求成功");
        return R.ok(data);
    }



    /**
     * 取消预约
     *
     * @param id 预约主键
     */
    @ApiOperation("取消预约")
    @PutMapping("/{id}/cancel")
    public R<Void> cancel(@ApiParam("预约ID") @PathVariable("id") Long id) {
        Reservation reservation = reservationService.selectReservationById(id);
        if (reservation == null) {
            return R.fail("预约记录不存在");
        }
        if (reservation.getStatus() == 2) {
            return R.fail("预约已取消，请勿重复操作");
        }
        reservation.setStatus(2);
        reservationService.updateReservation(reservation);
        return R.ok();
    }

}

