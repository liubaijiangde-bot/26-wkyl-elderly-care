package com.wkyl.nursing.controller.member;

import com.wkyl.common.core.controller.BaseController;
import com.wkyl.common.core.domain.AjaxResult;
import com.wkyl.nursing.service.IDeviceDataService;
import com.wkyl.nursing.vo.TimeDataVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 客户小程序 - 健康数据展示Controller
 *
 * @author alexis
 * @date 2026-07-15
 */
@RestController
@RequestMapping("/customer/user")
@Api(tags = "客户小程序-健康数据展示")
public class CustomerUserController extends BaseController {

    @Autowired
    private IDeviceDataService deviceDataService;

    /**
     * 按天统计查询指标数据
     */
    @GetMapping("/queryDeviceDataListByDay")
    @ApiOperation("按天统计查询指标数据")
    public AjaxResult queryDeviceDataListByDay(
            @ApiParam(value = "设备ID", required = true) @RequestParam("iotId") String iotId,
            @ApiParam(value = "功能标识", required = true) @RequestParam("functionId") String functionId,
            @ApiParam(value = "查询日期(yyyy-MM-dd)", required = true) @RequestParam("queryDate") String queryDate) {
        List<TimeDataVo> list = deviceDataService.queryDeviceDataListByDay(iotId, functionId, queryDate);
        return success(list);
    }

    /**
     * 按周统计查询指标数据
     */
    @GetMapping("/pageQueryAlertData")
    @ApiOperation("按周统计查询指标数据")
    public AjaxResult pageQueryAlertData(
            @ApiParam(value = "设备ID", required = true) @RequestParam("iotId") String iotId,
            @ApiParam(value = "功能标识", required = true) @RequestParam("functionId") String functionId,
            @ApiParam(value = "参考日期(yyyy-MM-dd)", required = true) @RequestParam("queryDate") String queryDate) {
        List<TimeDataVo> list = deviceDataService.queryDeviceDataListByWeek(iotId, functionId, queryDate);
        return success(list);
    }
}
