package com.lingji.languagelab.dto.dashboard;

import com.lingji.languagelab.dto.common.StatCard;
import com.lingji.languagelab.dto.submission.SubmissionResponse;
import com.lingji.languagelab.dto.task.TaskResponse;
import com.lingji.languagelab.dto.user.UserResponse;

import java.util.List;

public record DashboardResponse(
        String roleName,
        List<StatCard> stats,
        List<TaskResponse> tasks,
        List<SubmissionResponse> submissions,
        List<UserResponse> users
) {
}
