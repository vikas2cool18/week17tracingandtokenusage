package com.example.week17tracingandtokenusage.controller;

import com.example.week17tracingandtokenusage.service.ObservabilityAiService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST Controller to trigger AI chat requests.
 * Each request is traced end-to-end via Zipkin.
 */
@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private static final Logger logger = LoggerFactory.getLogger(ChatController.class);

    private final ObservabilityAiService aiService;

    public ChatController(ObservabilityAiService aiService) {
        this.aiService = aiService;
    }

    /**
     * POST /api/chat
     * Body: { "message": "your question here" }
     *
     * Returns the AI response along with trace metadata.
     */
    @PostMapping
    public Map<String, String> chat(@RequestBody Map<String, String> request) {
        String message = request.getOrDefault("message", "Hello, AI!");
        logger.info("Received chat request: {}", message);

        String response = aiService.chat(message);

        return Map.of(
                "question", message,
                "answer", response);
    }

    /**
     * GET /api/chat?message=your+question+here
     * Convenience endpoint for quick browser testing.
     */
    @GetMapping
    public Map<String, String> chatGet(@RequestParam(defaultValue = "What is distributed tracing?") String message) {
        logger.info("Received GET chat request: {}", message);

        String response = aiService.chat(message);

        return Map.of(
                "question", message,
                "answer", response);
    }
}
