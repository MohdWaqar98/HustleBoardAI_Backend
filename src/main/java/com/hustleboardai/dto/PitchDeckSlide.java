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
public class PitchDeckSlide {
    private String section;
    private String title;
    private String body;
    private List<String> points;
}
