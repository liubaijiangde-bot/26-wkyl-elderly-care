package com.zzyl.nursing.controller.ai;

import com.zzyl.common.core.domain.R;
import com.zzyl.nursing.dto.ai.AiWeeklyReportRequest;
import com.zzyl.nursing.service.ai.AiHealthAnalysisService;
import com.zzyl.nursing.vo.ai.AiWeeklyHealthReport;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 健康数据分析（AI 健康周报）Controller
 * <p>
 * - POST /ai/health-report/weekly：基于设备时序数据 + 健康评估生成 AI 健康周报（图表数据 + 自然语言文案）
 * - GET  /ai/health-report/functions：查询设备具备的监测功能
 *
 * @author alexis
 * @date 2026-08-08
 */
@Api(tags = "AI健康周报")
@RestController
@RequestMapping("/ai/health-report")
public class AiHealthAnalysisController {

    private static final Logger log = LoggerFactory.getLogger(AiHealthAnalysisController.class);

    @Autowired
    private AiHealthAnalysisService aiHealthAnalysisService;

    /**
     * 生成 AI 健康周报
     */
    @ApiOperation("生成AI健康周报")
    @PostMapping("/weekly")
    public R<AiWeeklyHealthReport> weekly(@ApiParam("周报请求") @RequestBody AiWeeklyReportRequest request) {
        try {
            AiWeeklyHealthReport report = aiHealthAnalysisService.generateWeeklyReport(
                    request.getIotId(), request.getElderName(), request.getDate());
            return R.ok(report);
        } catch (IllegalArgumentException e) {
            return R.fail(e.getMessage());
        } catch (Exception e) {
            log.error("AI健康周报生成失败", e);
            return R.fail("AI健康周报生成失败: " + e.getMessage());
        }
    }

    /**
     * 查询设备具备的监测功能
     */
    @ApiOperation("查询设备监测功能")
    @GetMapping("/functions")
    public R<List<Map<String, Object>>> functions(@ApiParam("物联网设备ID") @RequestParam String iotId) {
        return R.ok(aiHealthAnalysisService.listFunctions(iotId));
    }
}