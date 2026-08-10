package com.wkyl.nursing.service.ai;

import com.wkyl.common.ai.DeepSeekInvoker;
import com.wkyl.nursing.domain.HealthAssessment;
import com.wkyl.nursing.service.IDeviceDataService;
import com.wkyl.nursing.service.IHealthAssessmentService;
import com.wkyl.nursing.vo.DeviceTrendPoint;
import com.wkyl.nursing.vo.ai.AiTrendSeries;
import com.wkyl.nursing.vo.ai.AiWeeklyHealthReport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * AiHealthAnalysisService 单元测试
 * <p>
 * 覆盖：
 * 1. 健康周报生成：时序数据按天聚合（均值/最值/趋势）+ 健康评估上下文 + LLM 周报
 * 2. 无数据时给出友好提示且不调用 LLM
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class AiHealthAnalysisServiceTest {

    @Mock
    private IDeviceDataService deviceDataService;

    @Mock
    private IHealthAssessmentService healthAssessmentService;

    @Mock
    private DeepSeekInvoker deepSeekInvoker;

    @Mock
    private RedisTemplate<String, String> redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOps;

    @InjectMocks
    private AiHealthAnalysisService service;

    private List<DeviceTrendPoint> trendPoints() {
        // 参考日期 2026-07-14（周二），周一为 2026-07-13
        return Arrays.asList(
                point("HeartRate", "70", "2026-07-13T22:00:00"),
                point("HeartRate", "80", "2026-07-14T22:00:00"),
                point("HeartRate", "75", "2026-07-15T22:00:00"),
                point("HeartRate", "90", "2026-07-18T22:00:00"),
                point("HeartRate", "95", "2026-07-19T22:00:00"),
                point("BodyTemperature", "36.5", "2026-07-13T22:00:00"),
                point("BodyTemperature", "36.8", "2026-07-14T22:00:00"),
                point("BodyTemperature", "36.6", "2026-07-15T22:00:00"),
                point("SleepDuration", "not-a-number", "2026-07-13T22:00:00") // 非数值应被跳过
        );
    }

    @Test
    void generateWeeklyReport_shouldAggregateTrendAndCallAi() {
        when(deviceDataService.selectDeviceTrend(anyString(), any(), any())).thenReturn(trendPoints());
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.get(anyString())).thenReturn(null);
        HealthAssessment assessment = new HealthAssessment();
        assessment.setElderName("张三");
        assessment.setRiskLevel("中风险");
        assessment.setReportSummary("体检整体良好");
        when(healthAssessmentService.list(any())).thenReturn(Collections.singletonList(assessment));
        when(deepSeekInvoker.chat(anyString(), anyString())).thenReturn("## 健康周报\n本周心率总体平稳。");

        AiWeeklyHealthReport report = service.generateWeeklyReport("iot-001", "张三", "2026-07-14");

        // 周期范围
        assertEquals("2026-07-13", report.getWeekStart());
        assertEquals("2026-07-19", report.getWeekEnd());
        // 图表数据：两个数值指标 + 7天日期序列
        assertEquals(2, report.getChartData().size());
        AiTrendSeries heartRate = report.getChartData().get("HeartRate");
        assertNotNull(heartRate);
        assertEquals("心率(bpm)", heartRate.getLabel());
        assertEquals(7, heartRate.getDates().size());
        assertEquals(82.0, heartRate.getAvg());
        assertEquals(70.0, heartRate.getMin());
        assertEquals(95.0, heartRate.getMax());
        // 趋势：后半周(75/80均值77.5) vs 前半周(70均值70) -> 上升
        assertEquals("上升", heartRate.getTrend());
        // 健康评估上下文透传
        assertEquals("张三", report.getAssessment().getElderName());
        // AI 文案
        assertTrue(report.getAiReport().contains("健康周报"));
        verify(deepSeekInvoker).chat(anyString(), anyString());
    }

    @Test
    void generateWeeklyReport_shouldReturnFriendlyMessageWhenNoData() {
        when(deviceDataService.selectDeviceTrend(anyString(), any(), any())).thenReturn(Collections.emptyList());
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.get(anyString())).thenReturn(null);

        AiWeeklyHealthReport report = service.generateWeeklyReport("iot-001", null, "2026-07-14");

        assertTrue(report.getChartData().isEmpty());
        assertTrue(report.getAiReport().contains("暂无有效监测数据"));
        // 无数据时不调用 LLM
        verify(deepSeekInvoker, never()).chat(anyString(), anyString());
    }

    private DeviceTrendPoint point(String functionId, String value, String isoTime) {
        DeviceTrendPoint p = new DeviceTrendPoint();
        p.setFunctionId(functionId);
        p.setDataValue(value);
        p.setAlarmTime(LocalDateTime.parse(isoTime));
        return p;
    }
}