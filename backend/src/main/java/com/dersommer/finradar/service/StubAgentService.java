package com.dersommer.finradar.service;

import com.dersommer.finradar.dto.ChatRequest;
import com.dersommer.finradar.dto.ChatResponse;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

import com.dersommer.finradar.tools.DashboardTools;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * Offline stub implementation of {@link AgentService} active when {@code app.agent.stub-mode=true}.
 *
 * <p>Delegates dashboard mutations through {@link DashboardTools} so the agent layer never
 * couples directly to {@link DashboardService}.
 */
@Service
@ConditionalOnProperty(name = "app.agent.stub-mode", havingValue = "true", matchIfMissing = true)
public class StubAgentService implements AgentService {

    private final DashboardTools dashboardTools;
    private final String activeProvider;

    public StubAgentService(
            DashboardTools dashboardTools,
            @Value("${app.agent.active-provider:ollama}") String activeProvider) {
        this.dashboardTools = dashboardTools;
        this.activeProvider = activeProvider;
    }

    @Override
    public ChatResponse handleMessage(ChatRequest request) {
        String sessionId = (request.sessionId() == null || request.sessionId().isBlank())
                ? UUID.randomUUID().toString()
                : request.sessionId();
        String userMessage = request.message() == null ? "" : request.message().trim();

        if (userMessage.isEmpty()) {
            return new ChatResponse(
                    "Please enter a question or command (for example: \"What is the current SELIC rate?\").",
                    sessionId,
                    activeProvider,
                    true,
                    false,
                    Instant.now());
        }

        return handleStubPrompt(userMessage, sessionId);
    }

    private ChatResponse handleStubPrompt(String userMessage, String sessionId) {
        String normalized = userMessage.toLowerCase(Locale.ROOT);

        if (normalized.contains("add") && normalized.contains("brl") && normalized.contains("usd")) {
            dashboardTools.addDashboardPanel(
                    "BRL_USD",
                    "BRL -> USD Exchange Rate",
                    "FX",
                    "FRANKFURTER",
                    "USD");
            return new ChatResponse(
                    "[Stub Agent] Added 'BRL -> USD Exchange Rate' to the dashboard panel. "
                            + "Set APP_AGENT_STUB_MODE=false to use your live Spring AI model + MCP tools.",
                    sessionId,
                    activeProvider,
                    true,
                    true,
                    Instant.now());
        }

        if (normalized.contains("remove") && normalized.contains("brl") && normalized.contains("usd")) {
            String toolResult = dashboardTools.removeDashboardPanel("BRL_USD");
            boolean removed = toolResult.startsWith("Removed ");
            String reply = removed
                    ? "[Stub Agent] Removed 'BRL -> USD Exchange Rate' from the dashboard panel."
                    : "[Stub Agent] 'BRL -> USD' is not currently on the dashboard.";
            return new ChatResponse(reply, sessionId, activeProvider, true, removed, Instant.now());
        }

        if (normalized.contains("ipca")) {
            return new ChatResponse(
                    "[Stub Agent] Set APP_AGENT_STUB_MODE=false to query live IPCA via your MCP server.",
                    sessionId,
                    activeProvider,
                    true,
                    false,
                    Instant.now());
        }

        if (normalized.contains("selic")) {
            return new ChatResponse(
                    "[Stub Agent] Set APP_AGENT_STUB_MODE=false to query live SELIC via your MCP server.",
                    sessionId,
                    activeProvider,
                    true,
                    false,
                    Instant.now());
        }

        return new ChatResponse(
                "[Stub Agent] Received: \"" + userMessage + "\". "
                        + "Set APP_AGENT_STUB_MODE=false to route prompts to your active Spring AI provider ("
                        + activeProvider + ") with MCP tools.",
                sessionId,
                activeProvider,
                true,
                false,
                Instant.now());
    }
}
