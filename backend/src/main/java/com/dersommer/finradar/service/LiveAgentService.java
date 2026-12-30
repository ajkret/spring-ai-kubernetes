package com.dersommer.finradar.service;

import com.dersommer.finradar.dto.ChatRequest;
import com.dersommer.finradar.dto.ChatResponse;
import com.dersommer.finradar.tools.DashboardTools;
import com.dersommer.finradar.tools.FinRadarGuardrailAdvisor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Arrays;
import java.util.Optional;
import java.util.UUID;

/**
 * Entry point for the Fin Radar Spring AI Agent.
 *
 * <p>Wires:
 * <ul>
 *   <li>Remote MCP tools from {@code mcp-market-server} via Spring AI's auto-configured {@link ToolCallbackProvider}</li>
 *   <li>Local {@link DashboardTools} ({@code @Tool}) so the LLM can add/remove dashboard panels live over SSE</li>
 *   <li>{@code pgvector} RAG via {@link QuestionAnswerAdvisor} for grounded API rules &amp; free-tier limitation warnings</li>
 * </ul>
 */
@Service
@ConditionalOnProperty(name = "app.agent.stub-mode", havingValue = "false", matchIfMissing = false)
public class LiveAgentService implements AgentService {

    private static final Logger log = LoggerFactory.getLogger(LiveAgentService.class);

    private static final String SYSTEM_PROMPT = """
            You are the Fin Radar AI assistant for Brazilian financial rates (SELIC, CDI, IPCA),
            B3 stock tickers and quotes, Brazilian company CNPJ lookups, currency rates, and crypto prices.
            Always consult the retrieved Fin Radar documentation (RAG context) for API rules, authentication
            guidelines, rate limits, and free-tier restrictions.
            Proactively warn the user about free-tier limits (such as allowed keyless tickers, monthly quotas,
            concurrency limits, or refresh delays) whenever relevant or before quoting restricted assets.
            Use the available MCP market tools to answer with live data whenever possible—never invent current numbers.
            Use the dashboard tools when the user asks to add, list, or remove panels on the dashboard.
            Keep replies clear, accurate, and concise.
            """;

    private final Optional<ChatClient> chatClient;
    private final String activeProvider;

    public LiveAgentService(
            Optional<ChatClient.Builder> chatClientBuilder,
            Optional<ToolCallbackProvider> mcpToolCallbackProvider,
            Optional<VectorStore> vectorStore,
            FinRadarGuardrailAdvisor guardrailAdvisor,
            DashboardTools dashboardTools,
            @Value("${app.agent.active-provider:ollama}") String activeProvider,
            @Value("${app.rag.top-k:4}") int ragTopK,
            @Value("${app.rag.similarity-threshold:0.45}") double ragSimilarityThreshold) {
        this.activeProvider = activeProvider;

        logDiscoveredMcpTools(mcpToolCallbackProvider);

        // Build the immutable, thread-safe ChatClient once with:
        //  1. Local Dashboard @Tool methods
        //  2. Remote MCP server tools (BrasilAPI + brapi.dev)
        //  3. pgvector RAG QuestionAnswerAdvisor
        this.chatClient = chatClientBuilder.map(builder -> {
            ChatClient.Builder configured = builder
                    .defaultSystem(SYSTEM_PROMPT)
                    .defaultAdvisors(guardrailAdvisor)
                    .defaultTools(dashboardTools);
            mcpToolCallbackProvider.ifPresent(configured::defaultTools);
            vectorStore.ifPresent(store -> {
                QuestionAnswerAdvisor ragAdvisor = QuestionAnswerAdvisor.builder(store)
                        .searchRequest(SearchRequest.builder()
                                .topK(ragTopK)
                                .similarityThreshold(ragSimilarityThreshold)
                                .build())
                        .build();
                configured.defaultAdvisors(ragAdvisor);
                log.info("RAG Advisor active — pgvector QuestionAnswerAdvisor attached (topK={}, threshold={})",
                        ragTopK, ragSimilarityThreshold);
            });
            return configured.build();
        });
    }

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
                    false,
                    false,
                    Instant.now());
        }

        ChatClient client = chatClient.orElseThrow(() -> new IllegalStateException(
                "No Spring AI ChatClient is available for provider: " + activeProvider));

        String reply = client.prompt()
                .user(userMessage)
                .call()
                .content();

        return new ChatResponse(reply, sessionId, activeProvider, false, false, Instant.now());
    }

    private void logDiscoveredMcpTools(Optional<ToolCallbackProvider> mcpToolCallbackProvider) {
        mcpToolCallbackProvider.ifPresentOrElse(
                provider -> {
                    ToolCallback[] callbacks = provider.getToolCallbacks();
                    String names = Arrays.stream(callbacks)
                            .map(cb -> cb.getToolDefinition() != null ? cb.getToolDefinition().name() : "unknown")
                            .toList()
                            .toString();
                    log.info("MCP Client active — discovered {} remote tool(s): {}", callbacks.length, names);
                },
                () -> log.info("MCP Client disabled or no ToolCallbackProvider available"));
    }
}
