package com.hustleboardai.service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import com.hustleboardai.dto.KanbanBoardResponse;
import com.hustleboardai.exception.CustomExceptions.KanbanGenerationException;
import com.hustleboardai.exception.CustomExceptions.ResourceNotFoundException;
import com.hustleboardai.model.Idea;
import com.hustleboardai.model.IdeaStatus;
import com.hustleboardai.model.KanbanTask;
import com.hustleboardai.repository.IdeaRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class KanbanBoardService {

    private static final int MAX_TASK_COUNT = 30;

    private final IdeaRepository ideaRepository;
    private final OpenRouterKanbanService openRouterKanbanService;

    public KanbanBoardResponse getOrGenerateBoard(String ideaId, String userId) {
        Idea idea = getOwnedIdea(ideaId, userId);
        if (!IdeaStatus.COMPLETED.name().equals(idea.getStatus())) {
            throw new KanbanGenerationException(
                    HttpStatus.CONFLICT,
                    "Complete AI validation for this idea before generating its Kanban tasks.");
        }
        if (idea.getKanbanTasks() != null && !idea.getKanbanTasks().isEmpty()) {
            return toResponse(idea, false);
        }

        List<KanbanTask> tasks = openRouterKanbanService.generateTasks(idea);
        idea.setKanbanTasks(tasks);
        Idea savedIdea = ideaRepository.save(idea);
        return toResponse(savedIdea, true);
    }

    public KanbanBoardResponse updateBoard(String ideaId, String userId, List<KanbanTask> tasks) {
        validateTasks(tasks);
        Idea idea = getOwnedIdea(ideaId, userId);
        idea.setKanbanTasks(tasks);
        return toResponse(ideaRepository.save(idea), false);
    }

    private Idea getOwnedIdea(String ideaId, String userId) {
        return ideaRepository.findByIdAndUserId(ideaId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Idea not found"));
    }

    private void validateTasks(List<KanbanTask> tasks) {
        if (tasks == null || tasks.isEmpty() || tasks.size() > MAX_TASK_COUNT) {
            throw new KanbanGenerationException(
                    HttpStatus.BAD_REQUEST,
                    "A Kanban board must contain between 1 and 30 tasks.");
        }

        Set<String> taskIds = new HashSet<>();
        for (KanbanTask task : tasks) {
            if (task == null
                    || !StringUtils.hasText(task.getId())
                    || !taskIds.add(task.getId())
                    || !StringUtils.hasText(task.getTitle())
                    || !StringUtils.hasText(task.getDescription())
                    || task.getStatus() == null) {
                throw new KanbanGenerationException(
                        HttpStatus.BAD_REQUEST,
                        "Each Kanban task must have a unique ID, title, description, and valid status.");
            }
        }
    }

    private KanbanBoardResponse toResponse(Idea idea, boolean generated) {
        return KanbanBoardResponse.builder()
                .ideaId(idea.getId())
                .tasks(idea.getKanbanTasks())
                .generated(generated)
                .build();
    }
}
