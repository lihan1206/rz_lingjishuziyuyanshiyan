package com.lingji.languagelab.dto.record;

import java.time.LocalDateTime;

public record LearningRecordResponse(
        Long id,
        Long taskId,
        String taskTitle,
        Integer score,
        LocalDateTime submittedAt
) {
}
