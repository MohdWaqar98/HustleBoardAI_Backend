package com.hustleboardai.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KanbanTask {
    private String id;
    private String title;
    private String description;
    private KanbanTaskStatus status;
}
