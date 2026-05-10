package com.lingji.languagelab.controller;

import com.lingji.languagelab.config.CurrentUser;
import com.lingji.languagelab.domain.Role;
import com.lingji.languagelab.dto.auth.LoggedInUser;
import com.lingji.languagelab.dto.record.LearningRecordResponse;
import com.lingji.languagelab.service.SubmissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/learning-records")
@RequiredArgsConstructor
public class LearningRecordController {

    private final SubmissionService submissionService;

    @GetMapping("/mine")
    public List<LearningRecordResponse> mine(@CurrentUser LoggedInUser currentUser) {
        if (currentUser == null || currentUser.role() != Role.STUDENT) {
            throw new com.lingji.languagelab.exception.ForbiddenException("只有学生可以查看学习记录");
        }
        return submissionService.learningRecords(currentUser);
    }
}
