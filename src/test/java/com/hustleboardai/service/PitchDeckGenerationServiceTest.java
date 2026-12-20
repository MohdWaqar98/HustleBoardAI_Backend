package com.hustleboardai.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import com.hustleboardai.exception.CustomExceptions.PitchDeckGenerationException;
import com.hustleboardai.exception.CustomExceptions.ResourceNotFoundException;
import com.hustleboardai.model.Idea;
import com.hustleboardai.repository.IdeaRepository;

@ExtendWith(MockitoExtension.class)
class PitchDeckGenerationServiceTest {

    @Mock
    private IdeaRepository ideaRepository;

    @Mock
    private OpenRouterPitchDeckService openRouterPitchDeckService;

    @Mock
    private PitchDeckUsageService pitchDeckUsageService;

    @Test
    void generatePitchDeckDoesNotAccessIdeasOwnedByAnotherUser() {
        PitchDeckGenerationService service =
                new PitchDeckGenerationService(ideaRepository, openRouterPitchDeckService, pitchDeckUsageService);
        when(ideaRepository.findByIdAndUserId("idea-1", "user-1")).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> service.generatePitchDeck("idea-1", "user-1"));

        verify(pitchDeckUsageService, never()).reserveGeneration("idea-1", "user-1");
        verify(openRouterPitchDeckService, never()).generateSlides(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void generatePitchDeckReleasesReservedUsageWhenProviderFails() {
        PitchDeckGenerationService service =
                new PitchDeckGenerationService(ideaRepository, openRouterPitchDeckService, pitchDeckUsageService);
        Idea idea = Idea.builder().id("idea-1").title("Test startup").build();
        when(ideaRepository.findByIdAndUserId("idea-1", "user-1")).thenReturn(Optional.of(idea));
        when(pitchDeckUsageService.reserveGeneration("idea-1", "user-1")).thenReturn(1);
        when(openRouterPitchDeckService.generateSlides(any(Idea.class)))
                .thenThrow(new PitchDeckGenerationException(HttpStatus.BAD_GATEWAY, "Provider failed"));

        assertThrows(
                PitchDeckGenerationException.class,
                () -> service.generatePitchDeck("idea-1", "user-1"));

        verify(pitchDeckUsageService).releaseGeneration("idea-1", "user-1");
    }
}
