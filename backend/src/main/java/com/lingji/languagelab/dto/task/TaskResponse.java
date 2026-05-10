package com.lingji.languagelab.dto.task;

import java.time.LocalDateTime;

public record TaskResponse(
        Long id,
        String title,
        String description,
        Long teacherId,
        String teacherName,
        String attachmentUrl,
        String attachmentName,
        LocalDateTime dueAt,
        boolean archived,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        long submissionCount,
        Double averageScore
) {
}
