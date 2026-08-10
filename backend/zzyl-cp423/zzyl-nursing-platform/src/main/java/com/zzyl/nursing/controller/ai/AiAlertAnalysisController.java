package com.zzyl.nursing.controller.ai;

import com.zzyl.common.core.domain.R;
import com.zzyl.nursing.dto.ai.AiAlertAnalyzeRequest;
import com.zzyl.nursing.dto.ai.AiDailyReportRequest;
import com.zzyl.nursing.service.ai.AiAlertAnalysisService;
import com.zzyl.nursing.vo.ai.AiAlertAnalysisResult;
import com.zzyl.nursing.vo.ai.AiDailyReportResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 报警数据 AI 智能分析 Controller
 * <p>
 * 把传统报警升级为 AI 辅助决策：
 * - POST /ai/alert-analysis/analyze：批量分析报警，生成逐条处理建议并回填 processingResult
 * - POST /ai/alert-analysis/daily-report：生成当日/指定日期的护理日报
 *
 * @author alexis
 * @date 2026-08-08
 */
@Api(tags = "AI报警智能分析")
@RestController
@RequestMapping("/ai/alert-analysis")
public class AiAlertAnalysisController {

    private static final Logger log = LoggerFactory.getLogger(AiAlertAnalysisController.class);

    @Autowired
    private AiAlertAnalysisService aiAlertAnalysisService;

    /**
     * 批量 AI 分析报警数据（可自动回填处理结果）
     */
    @ApiOperation("AI分析报警数据")
    @PostMapping("/analyze")
    public R<AiAlertAnalysisResult> analyze(@ApiParam("分析请求") @RequestBody AiAlertAnalyzeRequest request) {
        try {
            AiAlertAnalysisResult result = aiAlertAnalysisService.analyzeAlerts(
                    request.getAlertIds(), request.getAutoHandle(), request.getLimit());
            return R.ok(result);
        } catch (Exception e) {
            log.error("AI报警分析失败", e);
            return R.fail("AI报警分析失败: " + e.getMessage());
        }
    }

    /**
     * 生成护理日报（当日报警统计 + AI 异常摘要与建议）
     */
    @ApiOperation("生成AI护理日报")
    @PostMapping("/daily-report")
    public R<AiDailyReportResult> dailyReport(@ApiParam("日报请求") @RequestBody(required = false) AiDailyReportRequest request) {
        try {
            String date = request != null ? request.getDate() : null;
            return R.ok(aiAlertAnalysisService.generateDailyReport(date));
        } catch (Exception e) {
            log.error("AI护理日报生成失败", e);
            return R.fail("AI护理日报生成失败: " + e.getMessage());
        }
    }
}