package com.hustleboardai.service;

import com.hustleboardai.dto.GeminiResult;
import com.hustleboardai.dto.IdeaRequest;
import com.hustleboardai.dto.IdeaResponse;
import com.hustleboardai.model.Idea;
import com.hustleboardai.model.IdeaStatus;
import com.hustleboardai.repository.IdeaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class IdeaService {

    private final IdeaRepository ideaRepository;
    private final GeminiService geminiService;
    private final AiAnalysisUsageService aiAnalysisUsageService;
    private final PitchDeckUsageService pitchDeckUsageService;

    public IdeaResponse submitIdea(IdeaRequest request, String userId) {
        aiAnalysisUsageService.ensureCanRequest(userId);

        Idea idea = Idea.builder()
                .userId(userId)
                .title(request.getTitle())
                .description(request.getDescription())
                .category(request.getCategory())
                .targetMarket(request.getTargetMarket())
                .budgetRange(request.getBudgetRange())
                .timeline(request.getTimeline())
                .status(IdeaStatus.ANALYZING.name())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        Idea savedIdea = ideaRepository.save(idea);
        log.info("Idea [{}] submitted by user [{}]", savedIdea.getId(), userId);

        analyzeIdeaAsync(savedIdea.getId());

        return toResponse(savedIdea, 0);
    }

    @Async
    public void analyzeIdeaAsync(String ideaId) {
        try {
            log.info("Async analysis started for idea [{}]", ideaId);

            Idea idea = ideaRepository.findById(ideaId)
                    .orElseThrow(() -> new RuntimeException("Idea not found"));

            GeminiResult result = geminiService.analyzeIdea(idea);
            applyGeminiResult(idea, result, IdeaStatus.COMPLETED.name());

            ideaRepository.save(idea);
            log.info("Async analysis completed for idea [{}]", ideaId);

        } catch (Exception e) {
            log.error("Error analyzing idea [{}]: {}", ideaId, e.getMessage());
            ideaRepository.findById(ideaId).ifPresent(idea -> {
                idea.setStatus(IdeaStatus.FAILED.name());
                idea.setUpdatedAt(LocalDateTime.now());
                ideaRepository.save(idea);
            });
        }
    }

    public List<IdeaResponse> getUserIdeas(String userId) {
        List<Idea> ideas = ideaRepository.findByUserIdOrderByCreatedAtDesc(userId);
        List<String> ideaIds = ideas.stream().map(Idea::getId).toList();
        Map<String, Integer> generationsByIdea =
                pitchDeckUsageService.getGenerationCounts(userId, ideaIds);
        return ideas.stream()
                .map(idea -> toResponse(idea, generationsByIdea.getOrDefault(idea.getId(), 0)))
                .collect(Collectors.toList());
    }

    public IdeaResponse getIdeaById(String ideaId, String userId) {
        Idea idea = ideaRepository.findByIdAndUserId(ideaId, userId)
                .orElseThrow(() -> new RuntimeException("Idea not found"));
        return toResponse(idea, pitchDeckUsageService.getGenerationCount(ideaId, userId));
    }

    public void deleteIdea(String ideaId, String userId) {
        Idea idea = ideaRepository.findByIdAndUserId(ideaId, userId)
                .orElseThrow(() -> new RuntimeException("Idea not found"));

        ideaRepository.delete(idea);
        pitchDeckUsageService.deleteUsage(ideaId, userId);
        log.info("Idea [{}] deleted by user [{}]", ideaId, userId);
    }

    public IdeaResponse updateIdea(String ideaId, IdeaRequest request, String userId) {
        Idea idea = ideaRepository.findByIdAndUserId(ideaId, userId)
                .orElseThrow(() -> new RuntimeException("Idea not found"));

        aiAnalysisUsageService.ensureCanRequest(userId);
        updateBasicFields(idea, request);
        clearAIResults(idea);

        Idea updatedIdea = ideaRepository.save(idea);
        analyzeIdeaAsync(updatedIdea.getId());

        return toResponse(
                updatedIdea,
                pitchDeckUsageService.getGenerationCount(updatedIdea.getId(), userId));
    }

    // --- Helper Methods ---

    private void updateBasicFields(Idea idea, IdeaRequest request) {
        idea.setTitle(request.getTitle());
        idea.setDescription(request.getDescription());
        idea.setCategory(request.getCategory());
        idea.setTargetMarket(request.getTargetMarket());
        idea.setBudgetRange(request.getBudgetRange());
        idea.setTimeline(request.getTimeline());
        idea.setStatus(IdeaStatus.ANALYZING.name());
        idea.setUpdatedAt(LocalDateTime.now());
    }

    private void clearAIResults(Idea idea) {
        idea.setMarketAnalysis(null);
        idea.setTargetAudience(null);
        idea.setRevenueModel(null);
        idea.setRisks(null);
        idea.setOpportunities(null);
        idea.setScore(null);
        idea.setKanbanTasks(null);
    }

    private void applyGeminiResult(Idea idea, GeminiResult result, String status) {
        idea.setMarketAnalysis(result.getMarketAnalysis());
        idea.setTargetAudience(result.getTargetAudience());
        idea.setRevenueModel(result.getRevenueModel());
        idea.setRisks(result.getRisks());
        idea.setOpportunities(result.getOpportunities());
        idea.setScore(result.getScore());
        idea.setStatus(status);
        idea.setUpdatedAt(LocalDateTime.now());
    }

    private IdeaResponse toResponse(Idea idea, int pitchDeckGenerations) {
        return IdeaResponse.builder()
                .id(idea.getId())
                .title(idea.getTitle())
                .description(idea.getDescription())
                .category(idea.getCategory())
                .budgetRange(idea.getBudgetRange())
                .timeline(idea.getTimeline())
                .targetMarket(idea.getTargetMarket())
                .marketAnalysis(idea.getMarketAnalysis())
                .targetAudience(idea.getTargetAudience())
                .revenueModel(idea.getRevenueModel())
                .risks(idea.getRisks())
                .opportunities(idea.getOpportunities())
                .score(idea.getScore())
                .pitchDeckGenerations(pitchDeckGenerations)
                .status(idea.getStatus())
                .createdAt(idea.getCreatedAt())
                .updatedAt(idea.getUpdatedAt())
                .build();
    }
}
