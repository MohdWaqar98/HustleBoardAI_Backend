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
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hustleboardai.exception.CustomExceptions.KanbanGenerationException;
import com.hustleboardai.model.Idea;
import com.hustleboardai.model.KanbanTaskStatus;

@ExtendWith(MockitoExtension.class)
class OpenRouterKanbanServiceTest {

    private static final String API_URL = "https://openrouter.ai/api/v1/chat/completions";

    @Mock
    private RestTemplate restTemplate;

    @Test
    void generateTasksCreatesFifteenNotStartedTasksFromTheIdeaAnalysis() throws JsonProcessingException {
        Idea idea = Idea.builder()
                .title("Test startup")
                .marketAnalysis("Saved market validation")
                .revenueModel("Subscription revenue")
                .build();
        OpenRouterKanbanService service =
                new OpenRouterKanbanService(restTemplate, new ObjectMapper(), "test-key", "openrouter/free");
        when(restTemplate.postForEntity(eq(API_URL), any(HttpEntity.class), eq(String.class)))
                .thenReturn(ResponseEntity.ok(openRouterResponse(15)));

        var tasks = service.generateTasks(idea);

        assertEquals(15, tasks.size());
        assertEquals(KanbanTaskStatus.NOT_STARTED, tasks.get(0).getStatus());
        assertTrue(tasks.get(0).getId() != null && !tasks.get(0).getId().isBlank());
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
    void generateTasksRejectsListOutsideRequiredRange() throws JsonProcessingException {
        OpenRouterKanbanService service =
                new OpenRouterKanbanService(restTemplate, new ObjectMapper(), "test-key", "openrouter/free");
        when(restTemplate.postForEntity(eq(API_URL), any(HttpEntity.class), eq(String.class)))
                .thenReturn(ResponseEntity.ok(openRouterResponse(14)));

        KanbanGenerationException exception = assertThrows(
                KanbanGenerationException.class,
                () -> service.generateTasks(Idea.builder().title("Test startup").build()));

        assertEquals(HttpStatus.BAD_GATEWAY, exception.getStatus());
    }

    private String openRouterResponse(int taskCount) throws JsonProcessingException {
        List<Map<String, String>> tasks = new ArrayList<>();
        for (int index = 1; index <= taskCount; index++) {
            tasks.add(Map.of("title", "Task " + index, "description", "Description " + index));
        }
        ObjectMapper mapper = new ObjectMapper();
        return mapper.writeValueAsString(Map.of(
                "choices", List.of(Map.of(
                        "message", Map.of(
                                "content", mapper.writeValueAsString(Map.of("tasks", tasks)))))));
    }
}
