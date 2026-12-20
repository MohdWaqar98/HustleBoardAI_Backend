package com.hustleboardai.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import com.hustleboardai.exception.CustomExceptions.PitchDeckGenerationException;
import com.hustleboardai.model.Idea;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
class OpenRouterPitchDeckServiceTest {

    private static final String API_URL = "https://openrouter.ai/api/v1/chat/completions";

    @Mock
    private RestTemplate restTemplate;

    @Test
    void generateSlidesParsesExactlyFiveSlides() throws JsonProcessingException {
        Idea idea = Idea.builder()
                .title("Test startup")
                .marketAnalysis("Saved market validation")
                .revenueModel("Subscription revenue")
                .build();
        OpenRouterPitchDeckService service =
                new OpenRouterPitchDeckService(restTemplate, new ObjectMapper(), "test-key", "openrouter/free");
        when(restTemplate.postForEntity(
                eq(API_URL),
                any(HttpEntity.class),
                eq(String.class)))
                .thenReturn(ResponseEntity.ok(openRouterResponse(5)));

        var slides = service.generateSlides(idea);

        assertEquals(5, slides.size());
        assertEquals("Slide 1", slides.get(0).getTitle());

        ArgumentCaptor<HttpEntity> requestCaptor = ArgumentCaptor.forClass(HttpEntity.class);
        verify(restTemplate).postForEntity(eq(API_URL), requestCaptor.capture(), eq(String.class));
        HttpEntity<?> request = requestCaptor.getValue();
        assertEquals("Bearer test-key", request.getHeaders().getFirst("Authorization"));
        Map<?, ?> body = (Map<?, ?>) request.getBody();
        assertEquals("openrouter/free", body.get("model"));
        List<?> messages = (List<?>) body.get("messages");
        Map<?, ?> userMessage = (Map<?, ?>) messages.get(1);
        assertTrue(userMessage.get("content").toString().contains("Saved market validation"));
    }

    @Test
    void generateSlidesRejectsResponseWithWrongSlideCount() throws JsonProcessingException {
        OpenRouterPitchDeckService service =
                new OpenRouterPitchDeckService(restTemplate, new ObjectMapper(), "test-key", "openrouter/free");
        when(restTemplate.postForEntity(
                eq(API_URL),
                any(HttpEntity.class),
                eq(String.class)))
                .thenReturn(ResponseEntity.ok(openRouterResponse(4)));

        PitchDeckGenerationException exception = assertThrows(
                PitchDeckGenerationException.class,
                () -> service.generateSlides(Idea.builder().title("Test startup").build()));

        assertEquals(HttpStatus.BAD_GATEWAY, exception.getStatus());
    }

    @Test
    void generateSlidesReportsWhenProviderTruncatesTheResponse() throws JsonProcessingException {
        OpenRouterPitchDeckService service =
                new OpenRouterPitchDeckService(restTemplate, new ObjectMapper(), "test-key", "openrouter/free");
        when(restTemplate.postForEntity(
                eq(API_URL),
                any(HttpEntity.class),
                eq(String.class)))
                .thenReturn(ResponseEntity.ok("""
                        {"model":"test-model","choices":[{"finish_reason":"length","message":{"content":"{\\"slides\\":["}}]}
                        """));

        PitchDeckGenerationException exception = assertThrows(
                PitchDeckGenerationException.class,
                () -> service.generateSlides(Idea.builder().title("Test startup").build()));

        assertEquals(HttpStatus.BAD_GATEWAY, exception.getStatus());
        assertEquals(
                "The AI response was cut off before all five slides were complete. Please retry.",
                exception.getMessage());
    }

    @Test
    void generateSlidesSurfacesOpenRouterRateLimits() {
        OpenRouterPitchDeckService service =
                new OpenRouterPitchDeckService(restTemplate, new ObjectMapper(), "test-key", "openrouter/free");
        when(restTemplate.postForEntity(
                eq(API_URL),
                any(HttpEntity.class),
                eq(String.class)))
                .thenThrow(HttpClientErrorException.TooManyRequests.create(
                        HttpStatus.TOO_MANY_REQUESTS, "rate limited", null, null, null));

        PitchDeckGenerationException exception = assertThrows(
                PitchDeckGenerationException.class,
                () -> service.generateSlides(Idea.builder().title("Test startup").build()));

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, exception.getStatus());
    }

    private String openRouterResponse(int slideCount) throws JsonProcessingException {
        List<Map<String, Object>> slides = new ArrayList<>();
        for (int index = 1; index <= slideCount; index++) {
            slides.add(Map.of(
                    "section", "Section " + index,
                    "title", "Slide " + index,
                    "body", "Body " + index,
                    "points", List.of("Point " + index)));
        }
        ObjectMapper mapper = new ObjectMapper();
        return mapper.writeValueAsString(Map.of(
                "choices", List.of(Map.of(
                        "message", Map.of(
                                "content", mapper.writeValueAsString(Map.of("slides", slides)))))));
    }
}
