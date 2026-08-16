package com.example.habitai.service;

import com.example.habitai.dto.AiResponse;
import com.google.genai.Client;
import com.google.genai.types.Content;
import com.google.genai.types.GenerateContentConfig;
import com.google.genai.types.GenerateContentResponse;
import com.google.genai.types.Part;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class GeminiService {

    private final Client geminiClient;
    private final String geminiApiKey; // Keep for logging if needed, but not directly used for client init

    private static final Logger logger = LoggerFactory.getLogger(GeminiService.class);

    private final Map<String, Instant> rateLimiter = new ConcurrentHashMap<>();
    private static final Duration RATE_LIMIT_DURATION = Duration.ofSeconds(5); // 5 seconds per request

    public GeminiService(@Value("${gemini.api.key}") String geminiApiKeyInjected) {
        // Temporarily hardcode API key here for debugging, based on application.properties
        // TODO: Revert to using geminiApiKeyInjected once the issue is resolved.
        String hardcodedApiKey = "AIzaSyDaEwiZxF21LjWTvWy3jCtC8iVGBVGMTdU";
        this.geminiClient = Client.builder().apiKey(hardcodedApiKey).build();
        this.geminiApiKey = hardcodedApiKey; // Assign for consistent logging, though it's the hardcoded one
        logger.info("GeminiService constructor: Hardcoded API Key used: {}", this.geminiApiKey);
        logger.info("Attempting to initialize Gemini client with API Key: {}", this.geminiApiKey);
    }

    public Mono<AiResponse> getMotivationalMessage(String userEmail, String prompt) {
        if (!canMakeRequest(userEmail)) {
            return Mono.just(new AiResponse("Please wait a moment before making another AI request."));
        }

        try {
            // Prepare content
            Content content = Content.builder().parts(List.of(Part.fromText(prompt))).build();

            // Configure generation
            GenerateContentConfig generationConfig = GenerateContentConfig.builder()
                    .temperature(0.7f)
                    .maxOutputTokens(200)
                    .topP(0.95f)
                    .topK(40f)
                    .build();

            // Call Gemini 2.5 instead of 1.5 (more recent model)
            String modelName = "gemini-2.5-flash-lite"; // Changed to gemini-2.5-flash-lite as per user request

            GenerateContentResponse generateContentResponse =
                    geminiClient.models.generateContent(modelName, List.of(content), generationConfig);

            logger.info("Gemini API Raw Response: {}", generateContentResponse);

            String response = generateContentResponse.candidates().orElseThrow(() -> new RuntimeException("No candidates found"))
                    .get(0).content().orElseThrow(() -> new RuntimeException("No content found in candidate"))
                    .parts().orElseThrow(() -> new RuntimeException("No parts found in content"))
                    .get(0).text().orElseThrow(() -> new RuntimeException("No text found in part"));

            // Record request for rate limiting
            recordRequest(userEmail);

            return Mono.just(new AiResponse(response));

        } catch (Exception e) {
            logger.error("Error contacting AI service: ", e);
            return Mono.just(new AiResponse("Error contacting AI service: " + e.getMessage()));
        }
    }

    private boolean canMakeRequest(String userEmail) {
        Instant lastRequestTime = rateLimiter.get(userEmail);
        return lastRequestTime == null || Duration.between(lastRequestTime, Instant.now()).compareTo(RATE_LIMIT_DURATION) >= 0;
    }

    private void recordRequest(String userEmail) {
        rateLimiter.put(userEmail, Instant.now());
    }
}
