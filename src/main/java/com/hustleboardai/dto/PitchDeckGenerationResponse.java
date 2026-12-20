package com.hustleboardai.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PitchDeckGenerationResponse {
    private String ideaId;
    private String ideaTitle;
    private int generation;
    private List<PitchDeckSlide> slides;
}
