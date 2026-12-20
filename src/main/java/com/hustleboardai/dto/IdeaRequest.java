package com.hustleboardai.dto;

import org.hibernate.validator.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IdeaRequest {

    @NotBlank(message = "Title is required")
    private String title;

    @NotBlank(message = "Category is required")
    private String category;

    @NotBlank(message = "Target market is required")
    private String targetMarket;

    @NotBlank(message = "Budget range is required")
    private String budgetRange;

    @NotBlank(message = "Timeline is required")
    private String timeline;

    @NotBlank(message = "Description is required")
    private String description;
}
