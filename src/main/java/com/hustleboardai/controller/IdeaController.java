package com.hustleboardai.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.hustleboardai.dto.ApiResponse;
import com.hustleboardai.dto.IdeaRequest;
import com.hustleboardai.dto.IdeaResponse;
import com.hustleboardai.dto.KanbanBoardResponse;
import com.hustleboardai.dto.PitchDeckGenerationResponse;
import com.hustleboardai.service.IdeaService;
import com.hustleboardai.service.KanbanBoardService;
import com.hustleboardai.service.PitchDeckGenerationService;
import com.hustleboardai.model.KanbanTask;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;


@Slf4j
@RestController
@RequestMapping("/api/ideas")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class IdeaController {

    private final IdeaService ideaService;
    private final KanbanBoardService kanbanBoardService;
    private final PitchDeckGenerationService pitchDeckGenerationService;

    @PostMapping("/submit")
    public ResponseEntity<ApiResponse<IdeaResponse>> submitIdea(
            @Valid @RequestBody IdeaRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        
        IdeaResponse response = ideaService.submitIdea(request, userDetails.getUsername());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Idea submitted! AI analysis in progress.", response));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<IdeaResponse>>> getUserIdeas(
            @AuthenticationPrincipal UserDetails userDetails) {
        
        List<IdeaResponse> ideas = ideaService.getUserIdeas(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Ideas fetched successfully", ideas));
    }

    @GetMapping("/{ideaId}")
    public ResponseEntity<ApiResponse<IdeaResponse>> getIdea(
            @PathVariable String ideaId,
            @AuthenticationPrincipal UserDetails userDetails) {
        
        IdeaResponse idea = ideaService.getIdeaById(ideaId, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Idea fetched successfully", idea));
    }

    @PostMapping("/{ideaId}/pitch-deck")
    public ResponseEntity<ApiResponse<PitchDeckGenerationResponse>> generatePitchDeck(
            @PathVariable String ideaId,
            @AuthenticationPrincipal UserDetails userDetails) {

        PitchDeckGenerationResponse response =
                pitchDeckGenerationService.generatePitchDeck(ideaId, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("AI pitch deck generated successfully", response));
    }

    @PostMapping("/{ideaId}/kanban-board")
    public ResponseEntity<ApiResponse<KanbanBoardResponse>> getOrGenerateKanbanBoard(
            @PathVariable String ideaId,
            @AuthenticationPrincipal UserDetails userDetails) {

        KanbanBoardResponse response =
                kanbanBoardService.getOrGenerateBoard(ideaId, userDetails.getUsername());
        String message = response.isGenerated()
                ? "AI Kanban tasks generated successfully"
                : "Saved Kanban board loaded successfully";
        return ResponseEntity.ok(ApiResponse.success(message, response));
    }

    @PutMapping("/{ideaId}/kanban-board")
    public ResponseEntity<ApiResponse<KanbanBoardResponse>> updateKanbanBoard(
            @PathVariable String ideaId,
            @RequestBody List<KanbanTask> tasks,
            @AuthenticationPrincipal UserDetails userDetails) {

        KanbanBoardResponse response =
                kanbanBoardService.updateBoard(ideaId, userDetails.getUsername(), tasks);
        return ResponseEntity.ok(ApiResponse.success("Kanban board updated successfully", response));
    }

    @PutMapping("/{ideaId}")
    public ResponseEntity<ApiResponse<IdeaResponse>> updateIdea(
            @PathVariable String ideaId,
            @Valid @RequestBody IdeaRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        
        IdeaResponse response = ideaService.updateIdea(ideaId, request, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Idea updated! Re-analyzing...", response));
    }

    @DeleteMapping("/{ideaId}")
    public ResponseEntity<ApiResponse<Void>> deleteIdea(
            @PathVariable String ideaId,
            @AuthenticationPrincipal UserDetails userDetails) {
        
        ideaService.deleteIdea(ideaId, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Idea deleted successfully", null));
    }
}
