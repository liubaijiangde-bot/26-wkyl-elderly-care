package com.zzyl.nursing.controller;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.zzyl.common.annotation.Log;
import com.zzyl.common.core.controller.BaseController;
import com.zzyl.common.core.domain.AjaxResult;
import com.zzyl.common.core.domain.R;
import com.zzyl.common.core.page.TableDataInfo;
import com.zzyl.common.enums.BusinessType;
import com.zzyl.common.utils.poi.ExcelUtil;
import com.zzyl.framework.web.service.TokenService;
import com.zzyl.nursing.domain.AlertData;
import com.zzyl.nursing.service.IAlertDataService;
import io.jsonwebtoken.Claims;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 报警数据Controller
 *
 * @author alexis
 * @date 2026-07-15
 */
@Api(tags = "报警数据")
@RestController
@RequestMapping("/nursing/alertData")
public class AlertDataController extends BaseController
{
    @Autowired
    private IAlertDataService alertDataService;

    @Autowired
    private TokenService tokenService;

    /**
     * 查询报警数据列表
     */
    @ApiOperation("查询报警数据列表")
    @PreAuthorize("@ss.hasPermi('nursing:alertData:list')")
    @GetMapping("/list")
    public TableDataInfo<List<AlertData>> list(
            @ApiParam("报警数据查询条件") AlertData alertData,
            @ApiParam("页码") @RequestParam(required = false) Integer pageNum,
            @ApiParam("页面大小") @RequestParam(required = false) Integer pageSize,
            @ApiParam("开始报警时间") @RequestParam(required = false) String startTime,
            @ApiParam("结束报警时间") @RequestParam(required = false) String endTime)
    {
        if (pageNum == null) pageNum = 1;
        if (pageSize == null) pageSize = 5;

        LocalDateTime start = null;
        LocalDateTime end = null;
        try {
            if (startTime != null && !startTime.isEmpty()) {
                start = LocalDateTime.parse(startTime, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            }
            if (endTime != null && !endTime.isEmpty()) {
                end = LocalDateTime.parse(endTime, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            }
        } catch (Exception ignored) {
        }

        return alertDataService.selectAlertDataPage(alertData, pageNum, pageSize, start, end);
    }

    /**
     * 导出报警数据列表
     */
    @ApiOperation("导出报警数据列表")
    @PreAuthorize("@ss.hasPermi('nursing:alertData:export')")
    @Log(title = "报警数据", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(@ApiParam(value = "报警数据查询条件") HttpServletResponse response, AlertData alertData)
    {
        List<AlertData> list = alertDataService.list();
        ExcelUtil<AlertData> util = new ExcelUtil<AlertData>(AlertData.class);
        util.exportExcel(response, list, "报警数据");
    }

    /**
     * 获取报警数据详细信息
     */
    @ApiOperation("获取报警数据详细信息")
    @PreAuthorize("@ss.hasPermi('nursing:alertData:query')")
    @GetMapping(value = "/{id}")
    public R<AlertData> getInfo(@ApiParam("报警数据ID") @PathVariable("id") Long id)
    {
        return R.ok(alertDataService.getById(id));
    }

    /**
     * 新增报警数据
     */
    @ApiOperation("新增报警数据")
    @PreAuthorize("@ss.hasPermi('nursing:alertData:add')")
    @Log(title = "报警数据", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@ApiParam("报警数据信息") @RequestBody AlertData alertData)
    {
        return toAjax(alertDataService.save(alertData) ? 1 : 0);
    }

    /**
     * 修改报警数据
     */
    @ApiOperation("修改报警数据")
    @PreAuthorize("@ss.hasPermi('nursing:alertData:edit')")
    @Log(title = "报警数据", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@ApiParam("报警数据信息") @RequestBody AlertData alertData)
    {
        return toAjax(alertDataService.updateById(alertData) ? 1 : 0);
    }

    /**
     * 删除报警数据
     */
    @ApiOperation("删除报警数据")
    @PreAuthorize("@ss.hasPermi('nursing:alertData:remove')")
    @Log(title = "报警数据", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@ApiParam("报警数据ID数组") @PathVariable Long[] ids)
    {
        return toAjax(alertDataService.removeByIds(java.util.Arrays.asList(ids)) ? 1 : 0);
    }

    /**
     * 处理报警数据
     */
    @ApiOperation("处理报警数据")
    @PutMapping("/handleAlertData")
    public AjaxResult handleAlertData(
            @ApiParam("处理参数") @RequestBody Map<String, Object> params,
            HttpServletRequest request) {
        Long id = params.get("id") != null ? Long.valueOf(params.get("id").toString()) : null;
        String processingResult = params.get("processingResult") != null ? params.get("processingResult").toString() : "";
        String processingTimeStr = params.get("processingTime") != null ? params.get("processingTime").toString() : null;

        if (id == null) {
            return error("报警数据ID不能为空");
        }

        // 解析处理时间
        LocalDateTime processingTime = null;
        if (processingTimeStr != null && !processingTimeStr.isEmpty()) {
            try {
                processingTime = LocalDateTime.parse(processingTimeStr, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            } catch (Exception ignored) {
            }
        }
        if (processingTime == null) {
            processingTime = LocalDateTime.now();
        }

        // 从token中获取当前用户信息
        Long processorId = null;
        String processorName = "";
        try {
            String token = request.getHeader("Authorization");
            if (token != null && !token.isEmpty()) {
                Claims claims = tokenService.parseToken(token);
                processorId = claims.get("userId", Long.class);
                processorName = claims.get("nickName", String.class);
            }
        } catch (Exception ignored) {
        }

        alertDataService.handleAlertData(id, processingResult, processingTime, processorId, processorName);
        return success("操作成功");
    }
}
