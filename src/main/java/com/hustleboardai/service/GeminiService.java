package com.hustleboardai.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hustleboardai.dto.GeminiResult;
import com.hustleboardai.model.Idea;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class GeminiService {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final AiAnalysisUsageService aiAnalysisUsageService;

    @Value("${gemini.api.key}")
    private String apiKey;

    @Value("${gemini.api.url}")
    private String apiUrl;

    private static final int MAX_RETRIES = 5;
    private static final long INITIAL_BACKOFF_MS = 500; // Start with 500ms for faster retries
    private static final long MAX_BACKOFF_MS = 60000; // Max 60 seconds between retries

    public GeminiResult analyzeIdea(Idea idea) {
        log.info("Starting AI analysis for idea: {}", idea.getTitle());

        String prompt = buildPrompt(idea);
        String response = callGeminiAPIWithRetry(prompt, idea.getUserId());
        return parseResponse(response);
    }

    /**
     * Builds a rich, context-aware prompt for Gemini.
     */
    private String buildPrompt(Idea idea) {
        return String.format("""
            You are a brutally honest startup evaluator with 20+ years of experience.
            Evaluate the given startup idea strictly on the following criteria:
            - Market demand & size
            - Competition & barriers to entry
            - Feasibility within budget & timeline
            - Scalability potential
            - Risks vs opportunities
    
            Scoring Rules (0.0–10.0):
            - 0–2 = Very poor / almost impossible
            - 3–4 = Weak viability / many flaws
            - 5–6 = Moderate / average potential
            - 7–8 = Strong potential but with notable risks
            - 9–10 = Exceptional / outstanding potential
    
            Give a **realistic** score — avoid always using the middle range (5–7) unless truly justified.
            Score must be a decimal with 1 decimal place.
    
            Respond ONLY with valid JSON exactly in this format (no markdown, no extra keys, no text outside JSON):
    
            {
                "marketAnalysis": "Brief market analysis in 2-3 sentences",
                "targetAudience": "Target audience description",
                "revenueModel": "Suggested revenue model",
                "risks": ["risk1", "risk2", "risk3"],
                "opportunities": ["opportunity1", "opportunity2", "opportunity3"],
                "score": number
            }
    
            Startup Idea:
            - Title: %s
            - Description: %s
            - Category: %s
            - Target Market: %s
            - Budget Range: %s
            - Timeline: %s
            """,
            sanitize(idea.getTitle()),
            sanitize(idea.getDescription()),
            sanitize(idea.getCategory()),
            sanitize(idea.getTargetMarket()),
            sanitize(idea.getBudgetRange()),
            sanitize(idea.getTimeline())
        );
    }
    
    

    /**
     * General method to generate content using Gemini API
     */
    public String generateContent(String prompt, String userId) {
        log.info("Generating content with Gemini API");
        return callGeminiAPIWithRetry(prompt, userId);
    }

    /**
     * Calls the Gemini API with improved retry logic:
     * - 5 retries instead of 3 for better resilience
     * - Jitter to prevent thundering herd problem
     * - Faster initial retries (500ms) for transient issues
     * - Exponential backoff capped at 60 seconds
     */
    private String callGeminiAPIWithRetry(String prompt, String userId) {
        int retryCount = 0;
        long backoffMs = INITIAL_BACKOFF_MS;

        while (retryCount <= MAX_RETRIES) {
            try {
                return callGeminiAPI(prompt, userId);
            } catch (HttpServerErrorException e) {
                if (e.getStatusCode() == HttpStatus.SERVICE_UNAVAILABLE && retryCount < MAX_RETRIES) {
                    retryCount++;
                    
                    // Add jitter (randomness) to prevent thundering herd
                    // Jitter = ±20% of backoff time
                    long jitter = (long) (backoffMs * 0.2 * (Math.random() - 0.5));
                    long actualBackoff = backoffMs + jitter;
                    
                    log.warn("Gemini API returned 503 (high demand). Retry attempt {} of {} after {}ms delay (backoff: {}ms + jitter: {}ms)", 
                        retryCount, MAX_RETRIES, actualBackoff, backoffMs, jitter);
                    
                    try {
                        Thread.sleep(actualBackoff);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException("Retry interrupted", ie);
                    }
                    
                    // Exponential backoff with faster early retries
                    // 500ms -> 1s -> 2s -> 4s -> 8s -> 16s (capped at 60s)
                    backoffMs = Math.min(backoffMs * 2, MAX_BACKOFF_MS);
                } else {
                    throw e; // Re-throw if not a 503 or max retries reached
                }
            }
        }

        throw new RuntimeException("Failed to get response from Gemini API after " + MAX_RETRIES + " retries");
    }

    /**
     * Calls the Gemini API with the prepared prompt.
     */
    private String callGeminiAPI(String prompt, String userId) {
        aiAnalysisUsageService.reserveRequest(userId);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        String requestBody = String.format("""
            {
                "contents": [{
                    "parts": [{ "text": "%s" }]
                }],
                "generationConfig": {
                    "temperature": 0.7,
                    "maxOutputTokens": 4000
                }
            }
            """,
            escapeForJson(prompt)
        );

        HttpEntity<String> entity = new HttpEntity<>(requestBody, headers);
        String url = apiUrl + "?key=" + apiKey;

        ResponseEntity<String> response = restTemplate.postForEntity(url, entity, String.class);

        if (response.getStatusCode() != HttpStatus.OK) {
            throw new RuntimeException("Gemini API call failed: " + response.getStatusCode());
        }

        return extractTextFromResponse(response.getBody());
    }

    /**
     * Extracts only the text portion from Gemini's response.
     */
    private String extractTextFromResponse(String responseBody) {
        try {
            var jsonNode = objectMapper.readTree(responseBody);
            return jsonNode
                    .path("candidates")
                    .path(0)
                    .path("content")
                    .path("parts")
                    .path(0)
                    .path("text")
                    .asText();
        } catch (Exception e) {
            throw new RuntimeException("Failed to extract text from AI response", e);
        }
    }

    /**
     * Parses the AI's JSON output into GeminiResult.
     */
    private GeminiResult parseResponse(String aiResponse) {
        try {
            String cleanJson = cleanJsonResponse(aiResponse);
            log.debug("Cleaned JSON for parsing: {}", cleanJson);
            return objectMapper.readValue(cleanJson, GeminiResult.class);
        } catch (Exception e) {
            log.error("Failed to parse AI JSON: {}", e.getMessage(), e);
            throw new IllegalStateException("Gemini returned an invalid analysis response", e);
        }
    }

    /**
     * Removes any markdown fences or extra text and fixes common JSON issues.
     */
    private String cleanJsonResponse(String response) {
        String cleaned = response.trim();

        if (cleaned.startsWith("```json")) {
            cleaned = cleaned.substring(7);
        }
        if (cleaned.startsWith("```")) {
            cleaned = cleaned.substring(3);
        }
        if (cleaned.endsWith("```")) {
            cleaned = cleaned.substring(0, cleaned.length() - 3);
        }

        int start = cleaned.indexOf('{');
        int end = cleaned.lastIndexOf('}');
        if (start != -1 && end != -1) {
            cleaned = cleaned.substring(start, end + 1);
        }

        // Fix unclosed strings by closing them at the end
        cleaned = fixTruncatedJson(cleaned);
        
        return cleaned.trim();
    }
    
    /**
     * Attempts to fix truncated JSON by properly closing unclosed strings
     */
    private String fixTruncatedJson(String json) {
        // Count unescaped quotes
        int quoteCount = 0;
        for (int i = 0; i < json.length(); i++) {
            if (json.charAt(i) == '"' && (i == 0 || json.charAt(i - 1) != '\\')) {
                quoteCount++;
            }
        }
        
        // If odd number of quotes, add closing quote before final }
        if (quoteCount % 2 == 1) {
            int lastBrace = json.lastIndexOf('}');
            if (lastBrace > 0) {
                json = json.substring(0, lastBrace) + "\"" + json.substring(lastBrace);
            }
        }
        
        return json;
    }

    /**
     * Escapes special characters for safe JSON string embedding.
     */
    private String escapeForJson(String text) {
        return text.replace("\"", "\\\"").replace("\n", "\\n");
    }

    /**
     * Sanitizes nulls and trims spaces.
     */
    private String sanitize(String value) {
        return value == null ? "" : value.trim();
    }
}
