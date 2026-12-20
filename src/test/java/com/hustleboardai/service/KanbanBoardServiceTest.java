package com.hustleboardai.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.hustleboardai.exception.CustomExceptions.KanbanGenerationException;
import com.hustleboardai.exception.CustomExceptions.ResourceNotFoundException;
import com.hustleboardai.model.Idea;
import com.hustleboardai.model.KanbanTask;
import com.hustleboardai.model.KanbanTaskStatus;
import com.hustleboardai.repository.IdeaRepository;

@ExtendWith(MockitoExtension.class)
class KanbanBoardServiceTest {

    @Mock
    private IdeaRepository ideaRepository;

    @Mock
    private OpenRouterKanbanService openRouterKanbanService;

    @Test
    void getOrGenerateBoardReusesTasksAlreadySavedOnIdea() {
        List<KanbanTask> tasks = List.of(task("task-1"));
        Idea idea = Idea.builder()
                .id("idea-1")
                .status("COMPLETED")
                .kanbanTasks(tasks)
                .build();
        KanbanBoardService service = new KanbanBoardService(ideaRepository, openRouterKanbanService);
        when(ideaRepository.findByIdAndUserId("idea-1", "user-1")).thenReturn(Optional.of(idea));

        var response = service.getOrGenerateBoard("idea-1", "user-1");

        assertEquals(tasks, response.getTasks());
        assertEquals(false, response.isGenerated());
        verify(openRouterKanbanService, never()).generateTasks(any(Idea.class));
        verify(ideaRepository, never()).save(any(Idea.class));
    }

    @Test
    void getOrGenerateBoardPersistsGeneratedTasks() {
        Idea idea = Idea.builder().id("idea-1").status("COMPLETED").build();
        List<KanbanTask> tasks = List.of(task("task-1"));
        KanbanBoardService service = new KanbanBoardService(ideaRepository, openRouterKanbanService);
        when(ideaRepository.findByIdAndUserId("idea-1", "user-1")).thenReturn(Optional.of(idea));
        when(openRouterKanbanService.generateTasks(idea)).thenReturn(tasks);
        when(ideaRepository.save(idea)).thenReturn(idea);

        var response = service.getOrGenerateBoard("idea-1", "user-1");

        assertEquals(tasks, response.getTasks());
        assertEquals(true, response.isGenerated());
        verify(ideaRepository).save(idea);
    }

    @Test
    void getOrGenerateBoardDoesNotExposeAnotherUsersIdea() {
        KanbanBoardService service = new KanbanBoardService(ideaRepository, openRouterKanbanService);
        when(ideaRepository.findByIdAndUserId("idea-1", "user-1")).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> service.getOrGenerateBoard("idea-1", "user-1"));

        verify(openRouterKanbanService, never()).generateTasks(any(Idea.class));
    }

    @Test
    void getOrGenerateBoardWaitsForIdeaAnalysisToComplete() {
        Idea idea = Idea.builder().id("idea-1").status("ANALYZING").build();
        KanbanBoardService service = new KanbanBoardService(ideaRepository, openRouterKanbanService);
        when(ideaRepository.findByIdAndUserId("idea-1", "user-1")).thenReturn(Optional.of(idea));

        assertThrows(
                KanbanGenerationException.class,
                () -> service.getOrGenerateBoard("idea-1", "user-1"));

        verify(openRouterKanbanService, never()).generateTasks(any(Idea.class));
    }

    private KanbanTask task(String id) {
        return KanbanTask.builder()
                .id(id)
                .title("Define customer problem")
                .description("Document the primary customer pain point.")
                .status(KanbanTaskStatus.NOT_STARTED)
                .build();
    }
}
