package com.zzyl.nursing.service.ai;

import com.zzyl.common.ai.DeepSeekInvoker;
import com.zzyl.nursing.domain.AlertData;
import com.zzyl.nursing.service.IAlertDataService;
import com.zzyl.nursing.vo.ai.AiAlertAnalysisResult;
import com.zzyl.nursing.vo.ai.AiDailyReportResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * AiAlertAnalysisService 单元测试
 * <p>
 * 覆盖：
 * 1. 报警批量分析：LLM 返回 JSON 建议 → 回填 processingResult（handleAlertData）
 * 2. 护理日报生成：报警统计 + LLM 日报正文
 * 3. 无报警数据时优雅返回空结果
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class AiAlertAnalysisServiceTest {

    @Mock
    private IAlertDataService alertDataService;

    @Mock
    private DeepSeekInvoker deepSeekInvoker;

    @InjectMocks
    private AiAlertAnalysisService service;

    @Test
    void analyzeAlerts_shouldBackfillAiSuggestions() {
        AlertData alert = new AlertData();
        alert.setId(1L);
        alert.setDeviceName("3号楼101床");
        alert.setAlertReason("心率大于140,持续2个周期就报警");
        alert.setDataValue("142");
        alert.setStatus(0);
        alert.setCreateTime(LocalDateTime.of(2026, 7, 14, 2, 13));

        when(alertDataService.list(any())).thenReturn(Collections.singletonList(alert));
        when(alertDataService.handleAlertData(anyLong(), anyString(), any(), any(), anyString())).thenReturn(1);
        when(deepSeekInvoker.chat(anyString(), anyString())).thenReturn(
                "{\"summary\":\"夜间心率异常，需重点关注\",\"items\":[" +
                        "{\"alertId\":1,\"priority\":\"高\",\"suggestion\":\"立即查看老人状态\",\"action\":\"通知值班护理员并复测\"}]}");

        AiAlertAnalysisResult result = service.analyzeAlerts(Collections.singletonList(1L), true, 10);

        assertEquals(1, result.getTotal());
        assertEquals(1, result.getHandled());
        assertNotNull(result.getItems());
        assertEquals(1, result.getItems().size());
        assertEquals("高", result.getItems().get(0).getPriority());
        assertEquals("立即查看老人状态", result.getItems().get(0).getSuggestion());
        assertEquals("夜间心率异常，需重点关注", result.getSummary());
        // 回填走 handleAlertData（自动标记已处理）
        verify(alertDataService).handleAlertData(anyLong(), anyString(), any(), any(), anyString());
    }

    @Test
    void analyzeAlerts_shouldSkipAlreadyHandledAlert() {
        AlertData handled = new AlertData();
        handled.setId(2L);
        handled.setDeviceName("3号楼102床");
        handled.setStatus(1); // 已处理

        when(alertDataService.list(any())).thenReturn(Collections.singletonList(handled));
        when(deepSeekInvoker.chat(anyString(), anyString())).thenReturn(
                "{\"summary\":\"无\",\"items\":[{\"alertId\":2,\"priority\":\"低\",\"suggestion\":\"观察\",\"action\":\"复测\"}]}");

        AiAlertAnalysisResult result = service.analyzeAlerts(Collections.singletonList(2L), true, 10);

        assertEquals(0, result.getHandled());
        assertEquals(Boolean.FALSE, result.getItems().get(0).getBackfilled());
        // 已处理的报警不覆盖人工记录
        verify(alertDataService, never()).handleAlertData(anyLong(), anyString(), any(), any(), anyString());
    }

    @Test
    void analyzeAlerts_shouldReturnEmptyWhenNoAlerts() {
        when(alertDataService.list(any())).thenReturn(Collections.emptyList());

        AiAlertAnalysisResult result = service.analyzeAlerts(Collections.emptyList(), true, 10);

        assertEquals(0, result.getTotal());
        assertEquals(0, result.getHandled());
        verify(deepSeekInvoker, never()).chat(anyString(), anyString());
    }

    @Test
    void generateDailyReport_shouldAggregateAndReturnAiText() {
        AlertData a1 = new AlertData();
        a1.setId(1L);
        a1.setDeviceName("3号楼101床");
        a1.setType(0);
        a1.setStatus(0);
        a1.setCreateTime(LocalDateTime.of(2026, 7, 14, 2, 13));
        AlertData a2 = new AlertData();
        a2.setId(2L);
        a2.setDeviceName("3号楼101床");
        a2.setType(1);
        a2.setStatus(1);
        a2.setCreateTime(LocalDateTime.of(2026, 7, 14, 9, 30));

        when(alertDataService.list(any())).thenReturn(Arrays.asList(a1, a2));
        when(deepSeekInvoker.chat(anyString(), anyString())).thenReturn("## 今日护理日报\n重点关注夜间离床事件");

        AiDailyReportResult result = service.generateDailyReport("2026-07-14");

        assertEquals("2026-07-14", result.getDate());
        assertEquals(2, result.getTotal());
        assertEquals(1, result.getUnhandled());
        assertEquals(2, result.getByType().size());
        assertTrue(result.getAiReport().contains("今日护理日报"));
        assertEquals("3号楼101床", result.getTopDevices().get(0).get("deviceName"));
    }
}