package com.hustleboardai.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "ai_analysis_usage")
public class AiAnalysisUsage {

    @Id
    private String id;

    private String userId;
    private String date;
    private long count;
}
