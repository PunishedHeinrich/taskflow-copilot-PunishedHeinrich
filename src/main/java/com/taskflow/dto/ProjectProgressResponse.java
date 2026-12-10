package com.taskflow.dto;

/**
 * Respuesta de avance de un proyecto para GET /reports/progress.
 */
public record ProjectProgressResponse(
        Long projectId,
        String projectName,
        long totalTasks,
        long doneTasks,
        double percentDone
) {
}
