package com.wkyl.nursing.controller;

import com.wkyl.common.annotation.Log;
import com.wkyl.common.core.controller.BaseController;
import com.wkyl.common.core.domain.AjaxResult;
import com.wkyl.common.core.domain.R;
import com.wkyl.common.core.page.TableDataInfo;
import com.wkyl.common.enums.BusinessType;
import com.wkyl.nursing.domain.HealthAssessment;
import com.wkyl.nursing.service.IHealthAssessmentService;
import com.wkyl.nursing.vo.HealthAssessmentVo;
import com.wkyl.oss.AliyunOSSOperator;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 健康评估Controller
 *
 * @author alexis
 * @date 2026-07-10
 */
@Api(tags = "健康评估管理")
@RestController
@RequestMapping("/nursing/healthAssessment")
public class HealthAssessmentController extends BaseController {

    @Autowired
    private IHealthAssessmentService healthAssessmentService;

    @Autowired
    private AliyunOSSOperator aliyunOSSOperator;

    /**
     * 查询健康评估列表
     */
    @ApiOperation("查询健康评估列表")
    @PreAuthorize("@ss.hasPermi('nursing:health:list')")
    @GetMapping("/list")
    public TableDataInfo<List<HealthAssessment>> list(@ApiParam("查询条件") HealthAssessment healthAssessment) {
        startPage();
        List<HealthAssessment> list = healthAssessmentService.selectHealthAssessmentList(healthAssessment);
        return getDataTable(list);
    }

    /**
     * 获取健康评估详细信息
     */
    @ApiOperation("获取健康评估基本信息")
    @PreAuthorize("@ss.hasPermi('nursing:health:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@ApiParam("健康评估ID") @PathVariable("id") Long id) {
        return success(healthAssessmentService.selectHealthAssessmentById(id));
    }

    /**
     * 查询健康评估详情页（含AI分析数据）
     */
    @ApiOperation("查询健康评估详情")
    @PreAuthorize("@ss.hasPermi('nursing:health:query')")
    @GetMapping("/detail/{id}")
    public R<HealthAssessmentVo> detail(@ApiParam("健康评估ID") @PathVariable("id") Long id) {
        return R.ok(healthAssessmentService.selectHealthAssessmentDetailById(id));
    }

    /**
     * 第一步：上传体检报告文件到OSS，返回文件URL
     * 前端upload组件自动调用
     */
    @ApiOperation("上传体检报告文件")
    @PostMapping("/upload")
    public AjaxResult uploadFile(
            @ApiParam("身份证号") @RequestParam(value = "idCardNo", required = false) String idCardNo,
            @ApiParam("体检报告PDF文件") @RequestParam("file") MultipartFile file) {

        if (file.isEmpty()) {
            return error("请选择要上传的体检报告文件");
        }
        String filename = file.getOriginalFilename();
        if (filename == null || !filename.toLowerCase().endsWith(".pdf")) {
            return error("仅支持PDF格式的体检报告");
        }

        try {
            byte[] bytes = file.getBytes();
            String url = aliyunOSSOperator.upload(bytes, filename);
            String newFileName = url.substring(url.lastIndexOf("/") + 1);
            // 接口文档要求：url/fileName 等字段放在响应顶层
            AjaxResult result = AjaxResult.success();
            result.put("url", url);
            result.put("fileName", url);
            result.put("newFileName", newFileName);
            result.put("originalFilename", filename);
            return result;
        } catch (Exception e) {
            logger.error("文件上传失败", e);
            return error("文件上传失败: " + e.getMessage());
        }
    }

    /**
     * 第二步：提交健康评估表单（含基本信息+报告URL），触发AI智能评估
     * 前端 addHealthAssessment 调用
     */
    @ApiOperation("提交健康评估并触发AI分析")
    @PreAuthorize("@ss.hasPermi('nursing:health:add')")
    @Log(title = "健康评估", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@ApiParam("健康评估信息") @RequestBody HealthAssessment assessment) {
        // 调用Service执行AI分析（从physicalReportUrl下载PDF后分析）
        HealthAssessment result = healthAssessmentService.uploadReportAndAssess(assessment, null);
        // 返回ID，前端用来跳转详情页
        return success(result.getId());
    }

    /**
     * 删除健康评估
     */
    @ApiOperation("删除健康评估")
    @PreAuthorize("@ss.hasPermi('nursing:health:remove')")
    @Log(title = "健康评估", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@ApiParam("健康评估ID数组") @PathVariable Long[] ids) {
        return toAjax(healthAssessmentService.deleteHealthAssessmentByIds(ids));
    }

    /**
     * 修改健康评估
     */
    @ApiOperation("修改健康评估")
    @PreAuthorize("@ss.hasPermi('nursing:health:edit')")
    @Log(title = "健康评估", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@ApiParam("健康评估信息") @RequestBody HealthAssessment healthAssessment) {
        return toAjax(healthAssessmentService.updateHealthAssessment(healthAssessment));
    }
}
