package com.example.week17tracingandtokenusage.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.stereotype.Service;

/**
 * Service demonstrating AI Observability through:
 * 1. Distributed Tracing — every call is traced end-to-end via Zipkin
 * 2. Manual Token Usage Logging — extracts prompt/generation/total tokens
 *
 * Uses ChatClient's .chatResponse() terminal operator to access
 * the full response metadata including token usage.
 */
@Service
public class ObservabilityAiService {

    private static final Logger logger = LoggerFactory.getLogger(ObservabilityAiService.class);

    private final ChatClient chatClient;

    public ObservabilityAiService(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder
                .defaultSystem("You are a helpful AI assistant. Keep your responses concise and informative.")
                .build();
    }

    /**
     * Send a prompt to the AI model and log the full lifecycle:
     * - The prompt being sent
     * - The response received
     * - Token usage breakdown (prompt, generation, total)
     * - Cost estimation
     *
     * All of this is automatically correlated with the Zipkin trace.
     */
    public String chat(String userMessage) {
        logger.info(">>> AI Request initiated | prompt=\"{}\"", userMessage);

        // Use .chatResponse() to get full metadata (not just the text)
        ChatResponse chatResponse = chatClient.prompt()
                .user(userMessage)
                .call()
                .chatResponse();

        // Extract the text response
        String responseText = chatResponse.getResult().getOutput().getText();

        // Extract and log token usage metadata
        Usage usage = chatResponse.getMetadata().getUsage();
        logTokenUsage(userMessage, usage);

        logger.info("<<< AI Response received | response_length={} chars", responseText.length());

        return responseText;
    }

    /**
     * Structured logging of token usage for observability and cost tracking.
     * These logs will contain the Trace ID from the distributed trace,
     * making it easy to correlate in Zipkin.
     */
    private void logTokenUsage(String prompt, Usage usage) {
        long promptTokens = usage.getPromptTokens();
        long completionTokens = usage.getCompletionTokens();
        long totalTokens = usage.getTotalTokens();

        // Estimate cost (GPT-4o-mini pricing: $0.15/1M input, $0.60/1M output)
        double inputCost = (promptTokens / 1_000_000.0) * 0.15;
        double outputCost = (completionTokens / 1_000_000.0) * 0.60;
        double totalCost = inputCost + outputCost;

        logger.info("┌─────────────────────────────────────────────────────");
        logger.info("│ TOKEN USAGE REPORT");
        logger.info("├─────────────────────────────────────────────────────");
        logger.info("│ Prompt Tokens     : {}", promptTokens);
        logger.info("│ Completion Tokens : {}", completionTokens);
        logger.info("│ Total Tokens      : {}", totalTokens);
        logger.info("│ Est. Cost         : ${} (input: ${}, output: ${})",
                String.format("%.6f", totalCost),
                String.format("%.6f", inputCost),
                String.format("%.6f", outputCost));
        logger.info("└─────────────────────────────────────────────────────");
    }
}
