package com.hustleboardai.dto;

import java.time.LocalDateTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IdeaResponse {
    
    private String id;
    private String title;
    private String category;
    private String targetMarket;
    private String budgetRange;
    private String timeline;
    private String description;

    // AI analysis fields
    private String marketAnalysis;
    private String targetAudience;
    private String revenueModel;
    private List<String> risks;
    private List<String> opportunities;
    private Double score;
    private int pitchDeckGenerations;

    // Workflow status
    private String status;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
