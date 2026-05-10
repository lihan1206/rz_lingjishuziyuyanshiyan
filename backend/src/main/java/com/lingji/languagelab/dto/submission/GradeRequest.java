package com.lingji.languagelab.dto.submission;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record GradeRequest(
        @NotNull(message = "评分不能为空")
        @Min(value = 0, message = "评分不能小于0分")
        @Max(value = 5, message = "评分不能大于5分")
        Integer score,
        String comment
) {
}
