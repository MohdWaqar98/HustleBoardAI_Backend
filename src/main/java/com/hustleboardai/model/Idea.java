package com.hustleboardai.model;

import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "ideas")
public class Idea {

    @Id
    private String id;

    private String userId;

    private String title;
    private String category;       
    private String targetMarket;   
    private String budgetRange;   
    private String timeline;       
    private String description;

    
    private String marketAnalysis;
    private String targetAudience;
    private String revenueModel;
    private List<String> risks;
    private List<String> opportunities;
    private Double score;          

    private List<KanbanTask> kanbanTasks;

    
    private String status;

    @CreatedDate
    private LocalDateTime createdAt;

    @LastModifiedDate
    private LocalDateTime updatedAt;
}
