package com.hustleboardai.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hustleboardai.exception.CustomExceptions.AnalysisLimitExceededException;
import com.hustleboardai.model.Idea;

class GeminiServiceTest {

    @Test
    void analyzeIdeaPropagatesGeminiQuotaErrors() {
        RestTemplate restTemplate = mock(RestTemplate.class);
        AiAnalysisUsageService usageService = mock(AiAnalysisUsageService.class);
        GeminiService service = new GeminiService(restTemplate, new ObjectMapper(), usageService);
        org.springframework.test.util.ReflectionTestUtils.setField(service, "apiKey", "test-key");
        org.springframework.test.util.ReflectionTestUtils.setField(
                service,
                "apiUrl",
                "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent");
        when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(String.class)))
                .thenThrow(new HttpClientErrorException(HttpStatus.TOO_MANY_REQUESTS));

        assertThrows(
                HttpClientErrorException.class,
                () -> service.analyzeIdea(Idea.builder().userId("user-1").title("Test idea").build()));
        verify(usageService).reserveRequest("user-1");
    }

    @Test
    void analyzeIdeaStopsBeforeGeminiCallWhenDailyRequestLimitIsReached() {
        RestTemplate restTemplate = mock(RestTemplate.class);
        AiAnalysisUsageService usageService = mock(AiAnalysisUsageService.class);
        GeminiService service = new GeminiService(restTemplate, new ObjectMapper(), usageService);
        org.springframework.test.util.ReflectionTestUtils.setField(service, "apiKey", "test-key");
        org.springframework.test.util.ReflectionTestUtils.setField(
                service,
                "apiUrl",
                "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent");
        doThrow(new AnalysisLimitExceededException(5)).when(usageService).reserveRequest("user-1");

        assertThrows(
                AnalysisLimitExceededException.class,
                () -> service.analyzeIdea(Idea.builder().userId("user-1").title("Test idea").build()));
        verify(restTemplate, never()).postForEntity(anyString(), any(HttpEntity.class), eq(String.class));
    }
}
