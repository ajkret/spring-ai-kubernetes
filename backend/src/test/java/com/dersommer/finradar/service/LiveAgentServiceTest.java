package com.dersommer.finradar.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import com.dersommer.finradar.dto.ChatRequest;
import com.dersommer.finradar.dto.ChatResponse;
import java.util.Optional;

import com.dersommer.finradar.tools.DashboardTools;
import com.dersommer.finradar.tools.FinRadarGuardrailAdvisor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.vectorstore.VectorStore;

class LiveAgentServiceTest {

    private DashboardTools dashboardTools;
    private FinRadarGuardrailAdvisor guardrailAdvisor;
    @BeforeEach
    void setUp() {
        dashboardTools = mock(DashboardTools.class);
        guardrailAdvisor = mock(FinRadarGuardrailAdvisor.class);
    }

    @Test
    void shouldReturnHintOnEmptyPrompt() {
        LiveAgentService liveAgent = new LiveAgentService(
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                guardrailAdvisor,
                dashboardTools,
                "ollama",
                4,
                0.45);

        ChatResponse response = liveAgent.handleMessage(new ChatRequest("   ", "s1"));

        assertThat(response.stubMode()).isFalse();
        assertThat(response.sessionId()).isEqualTo("s1");
        assertThat(response.reply()).contains("Please enter a question or command");
    }

    @Test
    void shouldThrowWhenNoChatClientIsConfigured() {
        LiveAgentService liveAgent = new LiveAgentService(
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                guardrailAdvisor,
                dashboardTools,
                "ollama",
                4,
                0.45);

        assertThatThrownBy(() -> liveAgent.handleMessage(new ChatRequest("What is SELIC?", "s1")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ollama");
    }

    @Test
    void shouldWireMcpToolsDashboardToolsAndRagAdvisorWhenLive() {
        ChatClient.Builder builder = mock(ChatClient.Builder.class);
        ChatClient chatClient = mock(ChatClient.class);
        ChatClient.ChatClientRequestSpec requestSpec = mock(ChatClient.ChatClientRequestSpec.class);
        ChatClient.CallResponseSpec callSpec = mock(ChatClient.CallResponseSpec.class);
        ToolCallbackProvider mcpTools = mock(ToolCallbackProvider.class);
        VectorStore vectorStore = mock(VectorStore.class);

        ToolCallback sampleCallback = mock(ToolCallback.class);
        when(mcpTools.getToolCallbacks()).thenReturn(new ToolCallback[] {sampleCallback});
        when(builder.defaultSystem(anyString())).thenReturn(builder);
        when(builder.defaultTools(any(Object[].class))).thenReturn(builder);
        when(builder.defaultAdvisors(any(Advisor[].class))).thenReturn(builder);
        when(builder.build()).thenReturn(chatClient);
        when(chatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.user("What are the BRAPI free tier limits?")).thenReturn(requestSpec);
        when(requestSpec.call()).thenReturn(callSpec);
        when(callSpec.content()).thenReturn("Free tier allows 1,000 requests/month and 1 concurrent request.");

        LiveAgentService liveAgent = new LiveAgentService(
                Optional.of(builder),
                Optional.of(mcpTools),
                Optional.of(vectorStore),
                guardrailAdvisor,
                dashboardTools,
                "ollama",
                4,
                0.45);

        ChatResponse response = liveAgent.handleMessage(
                new ChatRequest("What are the BRAPI free tier limits?", "s2"));

        assertThat(response.stubMode()).isFalse();
        assertThat(response.reply()).contains("1,000 requests/month");
        verify(builder).defaultTools(dashboardTools);
        verify(builder).defaultTools(mcpTools);

        ArgumentCaptor<Advisor> advisorCaptor = ArgumentCaptor.forClass(Advisor.class);
        verify(builder, times(2)).defaultAdvisors(advisorCaptor.capture());
        assertThat(advisorCaptor.getAllValues())
                .anySatisfy(advisor -> assertThat(advisor).isSameAs(guardrailAdvisor))
                .anySatisfy(advisor -> assertThat(advisor).isInstanceOf(QuestionAnswerAdvisor.class));    }
}
