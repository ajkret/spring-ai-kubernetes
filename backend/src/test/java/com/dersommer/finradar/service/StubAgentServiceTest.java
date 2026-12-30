package com.dersommer.finradar.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.dersommer.finradar.dto.ChatRequest;
import com.dersommer.finradar.dto.ChatResponse;
import com.dersommer.finradar.tools.DashboardTools;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class StubAgentServiceTest {

    private DashboardService dashboardService;
    private DashboardTools dashboardTools;
    private StubAgentService stubAgentService;

    @BeforeEach
    void setUp() {
        dashboardService = mock(DashboardService.class);
        dashboardTools = new DashboardTools(dashboardService);
        stubAgentService = new StubAgentService(dashboardTools, "ollama");
    }

    @Test
    void shouldAnswerIpcaStubPrompt() {
        ChatResponse response = stubAgentService.handleMessage(new ChatRequest("What is the current IPCA index", "s1"));

        assertThat(response.stubMode()).isTrue();
        assertThat(response.panelChanged()).isFalse();
        assertThat(response.reply()).contains("IPCA");
    }

    @Test
    void shouldAnswerSelicStubPrompt() {
        ChatResponse response = stubAgentService.handleMessage(new ChatRequest("What is the current SELIC rate", "s1"));

        assertThat(response.stubMode()).isTrue();
        assertThat(response.panelChanged()).isFalse();
        assertThat(response.reply()).contains("SELIC");
    }

    @Test
    void shouldAddBrlToUsdPanelViaDashboardTools() {
        ChatResponse response = stubAgentService.handleMessage(
                new ChatRequest("Add the BRL to USD conversion rate to the panel", "s1"));

        assertThat(response.stubMode()).isTrue();
        assertThat(response.panelChanged()).isTrue();
        verify(dashboardService).addOrActivateInstrument(
                "BRL_USD",
                "BRL -> USD Exchange Rate",
                "FX",
                "FRANKFURTER",
                "USD");
    }

    @Test
    void shouldRemoveBrlToUsdPanelViaDashboardTools() {
        when(dashboardService.removeInstrument("BRL_USD")).thenReturn(true);

        ChatResponse response = stubAgentService.handleMessage(
                new ChatRequest("Remove BRL to USD from the panel", "s1"));

        assertThat(response.stubMode()).isTrue();
        assertThat(response.panelChanged()).isTrue();
        verify(dashboardService).removeInstrument("BRL_USD");
    }
}
