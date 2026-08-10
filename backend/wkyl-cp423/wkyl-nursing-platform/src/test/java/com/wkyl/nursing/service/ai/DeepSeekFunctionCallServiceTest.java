package com.wkyl.nursing.service.ai;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import com.wkyl.common.ai.DeepSeekProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.redis.core.ListOperations;
import org.springframework.data.redis.core.RedisTemplate;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * DeepSeekFunctionCallService 单元测试
 * <p>
 * 覆盖 Function Calling 主流程：
 * 1. 流式响应 → 模型返回 tool_calls → 服务端执行本地工具 → 回填结果后二次流式调用生成回答
 * 2. 会话历史写入 Redis（List），且只保留 user/assistant 可见消息
 * 3. API 调用失败时返回 null 且不保存历史
 * 4. 会话历史从 Redis 读取并过滤工具中间消息
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class DeepSeekFunctionCallServiceTest {

    @Mock
    private DeepSeekProperties deepSeekProperties;

    @Mock
    private AiDataService aiDataService;

    @Mock
    private HttpRequest requestMock;

    @Mock
    private HttpResponse responseMock;

    @Mock
    private RedisTemplate<String, String> redisTemplate;

    @Mock
    private ListOperations<String, String> listOps;

    @InjectMocks
    private DeepSeekFunctionCallService service;

    @BeforeEach
    void setUp() {
        when(deepSeekProperties.getApiKey()).thenReturn("test-api-key");
        when(deepSeekProperties.getApiUrl()).thenReturn("https://api.deepseek.com/v1/chat/completions");
        when(deepSeekProperties.getModel()).thenReturn("deepseek-chat");
        when(requestMock.header(anyString(), anyString())).thenReturn(requestMock);
        when(requestMock.timeout(anyInt())).thenReturn(requestMock);
        when(requestMock.body(anyString())).thenReturn(requestMock);
        when(redisTemplate.opsForList()).thenReturn(listOps);
    }

    @Test
    void chat_shouldExecuteToolStreamingAndReturnFinalAnswer() throws Exception {
        // 第一轮流式响应：tool_calls（查询数据概览）；第二轮流式响应：最终回答增量
        when(responseMock.getStatus()).thenReturn(200);
        when(responseMock.bodyStream()).thenReturn(toolCallStream(), contentStream());
        when(requestMock.execute()).thenReturn(responseMock);
        when(aiDataService.queryDashboardSummary()).thenReturn("📊 养老院数据概览\n  ▪ 老人总数：100 人\n  ▪ 入住中：80 人");
        when(listOps.range(anyString(), anyLong(), anyLong())).thenReturn(null);

        String answer;
        try (MockedStatic<HttpRequest> mocked = mockStatic(HttpRequest.class)) {
            mocked.when(() -> HttpRequest.post(anyString())).thenReturn(requestMock);
            answer = service.chat("session-1", "帮我看看数据概览");
        }

        // 1. 返回模型最终回答（流式增量拼接）
        assertEquals("📊 当前共有 100 位老人，其中 80 位入住中。", answer);

        // 2. 本地工具被真实执行了一次
        verify(aiDataService, times(1)).queryDashboardSummary();

        // 3. 第二次请求体中携带了 tool 角色回填结果
        ArgumentCaptor<String> bodyCaptor = ArgumentCaptor.forClass(String.class);
        verify(requestMock, times(2)).body(bodyCaptor.capture());
        List<String> requestBodies = bodyCaptor.getAllValues();
        assertTrue(requestBodies.get(1).contains("\"role\":\"tool\""));
        assertTrue(requestBodies.get(1).contains("养老院数据概览"));

        // 4. 会话历史已保存到 Redis（user + assistant(tool_calls) + tool + assistant）
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Collection<String>> historyCaptor = ArgumentCaptor.forClass(Collection.class);
        verify(listOps, times(1)).rightPushAll(anyString(), historyCaptor.capture());
        Collection<String> saved = historyCaptor.getValue();
        assertEquals(4, saved.size());
        assertTrue(saved.stream().anyMatch(j -> j.contains("\"role\":\"user\"")));
        assertTrue(saved.stream().anyMatch(j -> j.contains("\"role\":\"assistant\"") && !j.contains("tool_calls")));
    }

    @Test
    void getHistory_shouldReadFromRedisAndFilterToolMessages() {
        List<String> jsons = Arrays.asList(
                "{\"role\":\"user\",\"content\":\"帮我看看数据概览\"}",
                "{\"role\":\"assistant\",\"content\":null,\"tool_calls\":[{\"id\":\"call_001\"}]}",
                "{\"role\":\"tool\",\"tool_call_id\":\"call_001\",\"content\":\"📊 养老院数据概览\"}",
                "{\"role\":\"assistant\",\"content\":\"📊 当前共有 100 位老人。\"}"
        );
        when(listOps.range(anyString(), anyLong(), anyLong())).thenReturn(jsons);

        List<Map<String, String>> history = service.getHistory("session-1");

        assertEquals(2, history.size());
        assertEquals("user", history.get(0).get("role"));
        assertEquals("assistant", history.get(1).get("role"));
        assertEquals("📊 当前共有 100 位老人。", history.get(1).get("content"));
    }

    @Test
    void chat_shouldReturnNullAndNotSaveHistory_whenApiFails() {
        when(listOps.range(anyString(), anyLong(), anyLong())).thenReturn(null);
        when(requestMock.execute()).thenThrow(new RuntimeException("connection refused"));

        String answer;
        try (MockedStatic<HttpRequest> mocked = mockStatic(HttpRequest.class)) {
            mocked.when(() -> HttpRequest.post(anyString())).thenReturn(requestMock);
            answer = service.chat("session-2", "你好");
        }

        assertNull(answer);
        // 失败后不保存本轮历史，避免污染下轮上下文
        verify(listOps, never()).rightPushAll(anyString(), anyCollection());
    }

    // ==================== 测试数据 ====================

    /** 第一轮流式响应：要求调用 query_dashboard_summary 工具 */
    private InputStream toolCallStream() {
        return stream(
                "data: {\"choices\":[{\"delta\":{\"role\":\"assistant\",\"content\":null,\"tool_calls\":[{\"index\":0,\"id\":\"call_001\",\"type\":\"function\",\"function\":{\"name\":\"query_dashboard_summary\",\"arguments\":\"\"}}]}}]}\n" +
                        "\n" +
                        "data: {\"choices\":[{\"delta\":{\"tool_calls\":[{\"index\":0,\"function\":{\"arguments\":\"{}\"}}]}}]}\n" +
                        "\n" +
                        "data: {\"choices\":[{\"delta\":{},\"finish_reason\":\"tool_calls\"}]}\n" +
                        "\n" +
                        "data: [DONE]\n");
    }

    /** 第二轮流式响应：最终回答增量 */
    private InputStream contentStream() {
        return stream(
                "data: {\"choices\":[{\"delta\":{\"content\":\"📊 当前共有 100 位老人\"}}]}\n" +
                        "\n" +
                        "data: {\"choices\":[{\"delta\":{\"content\":\"，其中 80 位入住中。\"}}]}\n" +
                        "\n" +
                        "data: {\"choices\":[{\"delta\":{},\"finish_reason\":\"stop\"}]}\n" +
                        "\n" +
                        "data: [DONE]\n");
    }

    private InputStream stream(String content) {
        return new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
    }
}