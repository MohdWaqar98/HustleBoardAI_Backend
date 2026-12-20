package com.hustleboardai.service;

import org.springframework.stereotype.Service;

import com.hustleboardai.dto.PitchDeckGenerationResponse;
import com.hustleboardai.exception.CustomExceptions.PitchDeckGenerationException;
import com.hustleboardai.exception.CustomExceptions.ResourceNotFoundException;
import com.hustleboardai.model.Idea;
import com.hustleboardai.repository.IdeaRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PitchDeckGenerationService {

    private final IdeaRepository ideaRepository;
    private final OpenRouterPitchDeckService openRouterPitchDeckService;
    private final PitchDeckUsageService pitchDeckUsageService;

    public PitchDeckGenerationResponse generatePitchDeck(String ideaId, String userId) {
        Idea idea = ideaRepository.findByIdAndUserId(ideaId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Idea not found"));

        int generation = pitchDeckUsageService.reserveGeneration(ideaId, userId);
        try {
            return PitchDeckGenerationResponse.builder()
                    .ideaId(idea.getId())
                    .ideaTitle(idea.getTitle())
                    .generation(generation)
                    .slides(openRouterPitchDeckService.generateSlides(idea))
                    .build();
        } catch (PitchDeckGenerationException exception) {
            pitchDeckUsageService.releaseGeneration(ideaId, userId);
            throw exception;
        }
    }
}
