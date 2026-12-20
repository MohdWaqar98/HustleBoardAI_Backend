package com.hustleboardai.dto;

import java.util.List;

import com.hustleboardai.model.KanbanTask;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KanbanBoardResponse {
    private String ideaId;
    private List<KanbanTask> tasks;
    private boolean generated;
}
