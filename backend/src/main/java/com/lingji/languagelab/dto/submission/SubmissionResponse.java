package com.lingji.languagelab.dto.submission;

import java.time.LocalDateTime;

public record SubmissionResponse(
        Long id,
        Long taskId,
        String taskTitle,
        Long studentId,
        String studentName,
        String audioUrl,
        String audioName,
        String studentComment,
        Integer score,
        String comment,
        LocalDateTime submittedAt,
        LocalDateTime updatedAt
) {
}
