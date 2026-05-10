package com.lingji.languagelab.dto.task;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public class TaskUpsertRequest {
    @NotBlank(message = "任务标题不能为空")
    @Size(max = 120, message = "任务标题不能超过120个字符")
    private String title;

    @NotBlank(message = "任务内容不能为空")
    private String description;

    private LocalDateTime dueAt;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDateTime getDueAt() {
        return dueAt;
    }

    public void setDueAt(LocalDateTime dueAt) {
        this.dueAt = dueAt;
    }
}
