package com.family.finance.service.ask.runtime;

import com.family.finance.domain.ask.AskScope;
import com.family.finance.service.ask.AskToolDispatcher;
import com.family.finance.service.ask.AskToolRegistry;
import com.family.finance.service.ask.AskToolResult;
import com.family.finance.service.checkup.llm.*;
import com.family.finance.service.config.FamilyConfigService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.BufferedReader;
import java.io.StringReader;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class LocalToolLoopRoutingTest {
    private LlmClient client(String platform, boolean available) {
        var c = mock(LlmClient.class);
        when(c.platform()).thenReturn(platform);
        when(c.available()).thenReturn(available);
        return c;
    }

    private void run(boolean primaryAvailable, boolean partial, AtomicInteger primaryCalls, AtomicInteger backupCalls) throws Exception {
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/dashscope", exchange -> {
            primaryCalls.incrementAndGet();
            byte[] body = (partial ? "data: {\"choices\":[{\"delta\":{\"content\":\"半截\"}}]}\n\n" : "error").getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(partial ? 200 : 503, body.length);
            try (var out = exchange.getResponseBody()) { out.write(body); }
        });
        server.createContext("/deepseek", exchange -> {
            backupCalls.incrementAndGet();
            byte[] body = "data: {\"choices\":[{\"delta\":{\"content\":\"备选回答\"},\"finish_reason\":\"stop\"}]}\n\ndata: [DONE]\n\n".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            try (var out = exchange.getResponseBody()) { out.write(body); }
        });
        server.start();
        try {
            var cfg = mock(FamilyConfigService.class);
            when(cfg.getString(anyLong(), anyString(), any())).thenAnswer(a -> a.<String>getArgument(1).endsWith("api_key") ? "test-key" : a.getArgument(2));
            when(cfg.getBoolean(anyLong(), anyString(), anyBoolean())).thenAnswer(a -> a.getArgument(2));
            when(cfg.getInt(anyLong(), anyString(), anyInt())).thenReturn(5);
            var router = new LlmRouter(List.of(client("dashscope", primaryAvailable), client("deepseek", true)), cfg);
            var registry = mock(AskToolRegistry.class);
            when(registry.openAiToolList()).thenReturn(List.of());
            var runtime = new LocalToolLoopRuntime(cfg, registry, mock(AskToolDispatcher.class), router) {
                @Override protected String endpoint(LlmCatalog.Platform p) { return "http://127.0.0.1:" + server.getAddress().getPort() + "/" + p.code(); }
            };
            var sink = mock(AskSink.class);
            runtime.run(new AgentRuntime.AskTurn(1, 1, null, "system", List.of(), "test", AskScope.DETAIL, s -> {}), sink);
            if (partial) {
                verify(sink).textDelta("半截"); verify(sink).failed(anyString()); verify(sink, never()).done();
            } else {
                verify(sink).textDelta("备选回答"); verify(sink).done(); verify(sink, never()).failed(anyString());
            }
        } finally { server.stop(0); }
    }

    @Test void initialFailureUsesBackup() throws Exception {
        var p = new AtomicInteger(); var b = new AtomicInteger(); run(true, false, p, b);
        assertThat(p.get()).isEqualTo(1); assertThat(b.get()).isEqualTo(1);
    }
    @Test void backupOnlyIsUsable() throws Exception {
        var p = new AtomicInteger(); var b = new AtomicInteger(); run(false, false, p, b);
        assertThat(p.get()).isZero(); assertThat(b.get()).isEqualTo(1);
    }
    @Test void partialStreamDoesNotReplayOnBackup() throws Exception {
        var p = new AtomicInteger(); var b = new AtomicInteger(); run(true, true, p, b);
        assertThat(p.get()).isEqualTo(1); assertThat(b.get()).isZero();
    }

    @Test
    void geminiToolSignatureSurvivesTheStreamingToolRoundTrip() throws Exception {
        var cfg = mock(FamilyConfigService.class);
        when(cfg.getInt(anyLong(), anyString(), anyInt())).thenReturn(5);
        var invocation = new LlmInvocation("custom", "custom", "gemini-3.1-flash-lite");
        var gemini = client("custom", true);
        when(gemini.available(invocation)).thenReturn(true);
        var router = mock(LlmRouter.class);
        when(router.available(1)).thenReturn(true);
        when(router.plan(1)).thenReturn(List.of(invocation));
        when(router.clientFor("custom")).thenReturn(Optional.of(gemini));
        var registry = mock(AskToolRegistry.class);
        when(registry.openAiToolList()).thenReturn(List.of(Map.of("type", "function", "function",
                Map.of("name", "capabilities", "parameters", Map.of("type", "object", "properties", Map.of())))));
        var dispatcher = mock(AskToolDispatcher.class);
        when(dispatcher.call(1, "capabilities", Map.of(), AskScope.DETAIL))
                .thenReturn(AskToolResult.of("capabilities").put("test", "ok").build());
        var runtime = new LocalToolLoopRuntime(cfg, registry, dispatcher, router);
        var transport = mock(CustomLlmTransport.class);
        ReflectionTestUtils.setField(runtime, "customTransport", transport);
        var first = mock(CustomLlmTransport.Result.class);
        when(first.reader()).thenReturn(new BufferedReader(new StringReader("""
                data: {"choices":[{"delta":{"tool_calls":[{"index":0,"id":"call-a","function":{"name":"capabilities","arguments":"{"},"extra_content":{"google":{"thought_signature":"signed+/=="}}}]}}]}
                data: {"choices":[{"delta":{"tool_calls":[{"index":0,"function":{"arguments":"}"}},{"index":1,"id":"call-b","function":{"name":"capabilities","arguments":"{}"}}]}}]}
                data: [DONE]
                """)));
        var second = mock(CustomLlmTransport.Result.class);
        when(second.reader()).thenReturn(new BufferedReader(new StringReader("""
                data: {"choices":[{"delta":{"content":"查询完成"},"finish_reason":"stop"}]}
                data: [DONE]
                """)));
        var outgoing = new ArrayList<JsonNode>();
        var json = new ObjectMapper();
        when(transport.open(isNull(), any(), eq(true), any(), any())).thenAnswer(call -> {
            outgoing.add(json.valueToTree(call.getArgument(1)));
            return outgoing.size() == 1 ? first : second;
        });

        var sink = mock(AskSink.class);
        runtime.run(new AgentRuntime.AskTurn(1, 1, null, "system", List.of(),
                "test", AskScope.DETAIL, s -> {}), sink);

        assertThat(outgoing).hasSize(2);
        var messages = outgoing.get(1).path("messages");
        var toolCalls = messages.get(2).path("tool_calls");
        assertThat(toolCalls.get(0).at("/extra_content/google/thought_signature").asText())
                .isEqualTo("signed+/==");
        assertThat(toolCalls.get(0).at("/function/arguments").asText()).isEqualTo("{}");
        assertThat(toolCalls.get(1).has("extra_content")).isFalse();
        assertThat(messages.get(3).path("tool_call_id").asText()).isEqualTo("call-a");
        assertThat(messages.get(4).path("tool_call_id").asText()).isEqualTo("call-b");
        verify(dispatcher, times(2)).call(1, "capabilities", Map.of(), AskScope.DETAIL);
        verify(sink).textDelta("查询完成");
        verify(sink).done();
        verify(sink, never()).failed(anyString());
    }
}
