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
public class GeminiResult {
    private String marketAnalysis;
    private String targetAudience;
    private String revenueModel;
    private List<String> risks;
    private List<String> opportunities;
    private Double score;
}
