package com.dersommer.finradar.tools;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class FinRadarGuardrailAdvisor implements CallAdvisor {
    private static final Logger log = LoggerFactory.getLogger(FinRadarGuardrailAdvisor.class);
    private final GuardrailPolicyLoader policyLoader;

    public FinRadarGuardrailAdvisor(GuardrailPolicyLoader policyLoader) {
        this.policyLoader = policyLoader;
    }

    @Override
    public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
        // 1. BEFORE LLM: inspect / redact / block
        //    If blocked -> return synthetic ChatClientResponse (short-circuit!)
        ChatClientRequest modifiedRequest = request; // or request.mutate()...build()

        String userMessage = modifiedRequest.prompt().getUserMessage().getText();
        if (userMessage == null) {
            log.warn("No user message provided for request");

            // Handle the case where userMessage is null
            ChatResponse blocked = ChatResponse.builder()
                    .generations(List.of(new Generation(new AssistantMessage("Blocked by Fin Radar guardrails."))))
                    .build();
            return ChatClientResponse.builder().chatResponse(blocked).build();
        }

        // Guardrails
        String policies = policyLoader.loadPolicies();
        if (!policies.isBlank()) {
            Prompt updatedPrompt = request.prompt()
                    .augmentSystemMessage(existing -> existing
                            .mutate()
                            .text(existing.getText() + "\n\nGuardrail Policies:\n" + policies)
                            .build());
            modifiedRequest = request.mutate()
                    .prompt(updatedPrompt)
                    .build();
        } else {
            // If no guardrails are loaded, you might want to log or handle it accordingly
            log.info("Warning: No guardrail policies loaded.");
        }

        // 2. DELEGATE to the next advisor (and eventually the LLM)
        ChatClientResponse response = chain.nextCall(modifiedRequest);

        // 3. AFTER LLM: scrub secrets / append disclaimer / handle blank reply
        return response; // or response.mutate()...build()
    }

    @Override
    public int getOrder() {
        // Lower number = runs earlier on input, later on output.
        // Put guardrails BEFORE QuestionAnswerAdvisor (e.g. Ordered.HIGHEST_PRECEDENCE + 10 or 0)
        // so blocked prompts never even trigger a pgvector embedding call!
        return 0;
    }

    @Override
    public String getName() {
        return getClass().getSimpleName();
    }
}
