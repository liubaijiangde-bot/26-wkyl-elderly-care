package com.zzyl.nursing.controller;

import com.zzyl.common.core.controller.BaseController;
import com.zzyl.common.core.domain.AjaxResult;
import com.zzyl.common.core.domain.R;
import com.zzyl.common.core.page.TableDataInfo;
import com.zzyl.nursing.domain.AlertRule;
import com.zzyl.nursing.service.IAlertRuleService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * 报警规则API Controller（前端对接专用，匹配接口文档规范）
 *
 * @author alexis
 * @date 2026-07-15
 */
@Api(tags = "报警规则")
@RestController
@RequestMapping("/alert-rule")
public class AlertRuleApiController extends BaseController {

    @Autowired
    private IAlertRuleService alertRuleService;

    /**
     * 新增报警规则
     */
    @ApiOperation("新增报警规则")
    @PostMapping("/create")
    public AjaxResult create(@ApiParam("报警规则信息") @RequestBody AlertRule alertRule) {
        return toAjax(alertRuleService.insertAlertRule(alertRule));
    }

    /**
     * 分页获取告警规则列表
     */
    @ApiOperation("分页获取告警规则列表")
    @GetMapping("/get-page")
    public TableDataInfo getPage(
            @ApiParam(value = "页码", required = true) @RequestParam Integer pageNum,
            @ApiParam(value = "每页大小", required = true) @RequestParam Integer pageSize,
            @ApiParam(value = "规则名称") @RequestParam(required = false) String alertRuleName,
            @ApiParam(value = "功能名称") @RequestParam(required = false) String functionName,
            @ApiParam(value = "产品ID") @RequestParam(required = false) String productKey) {
        AlertRule query = new AlertRule();
        query.setAlertRuleName(alertRuleName);
        query.setFunctionName(functionName);
        query.setProductKey(productKey);
        return alertRuleService.selectAlertRulePage(query, pageNum, pageSize);
    }

    /**
     * 获取单个告警规则
     */
    @ApiOperation("获取单个告警规则")
    @GetMapping("/read/{id}")
    public AjaxResult read(@ApiParam(value = "主键ID", required = true) @PathVariable("id") Long id) {
        AlertRule alertRule = alertRuleService.selectAlertRuleById(id);
        return success(alertRule);
    }

    /**
     * 更新告警规则
     */
    @ApiOperation("更新告警规则")
    @PutMapping("/update/{id}")
    public AjaxResult update(
            @ApiParam(value = "主键ID", required = true) @PathVariable("id") Long id,
            @ApiParam("报警规则信息") @RequestBody AlertRule alertRule) {
        alertRule.setId(id);
        return toAjax(alertRuleService.updateAlertRule(alertRule));
    }

    /**
     * 删除告警规则
     */
    @ApiOperation("删除告警规则")
    @DeleteMapping("/delete/{id}")
    public AjaxResult delete(@ApiParam(value = "主键ID", required = true) @PathVariable("id") Long id) {
        alertRuleService.deleteAlertRuleById(id);
        return success("操作成功");
    }
}
