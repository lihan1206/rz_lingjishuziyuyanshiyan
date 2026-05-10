package com.lingji.languagelab.controller;

import com.lingji.languagelab.config.CurrentUser;
import com.lingji.languagelab.dto.auth.LoggedInUser;
import com.lingji.languagelab.dto.submission.GradeRequest;
import com.lingji.languagelab.dto.submission.SubmissionResponse;
import com.lingji.languagelab.service.SubmissionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class SubmissionController {

    private final SubmissionService submissionService;

    @GetMapping("/submissions/mine")
    public List<SubmissionResponse> mine(@CurrentUser LoggedInUser currentUser) {
        return submissionService.listMine(currentUser);
    }

    @GetMapping("/tasks/{taskId}/submissions")
    public List<SubmissionResponse> listByTask(@CurrentUser LoggedInUser currentUser, @PathVariable Long taskId) {
        return submissionService.listByTask(currentUser, taskId);
    }

    @PostMapping(value = "/tasks/{taskId}/submissions", consumes = {"multipart/form-data"})
    public SubmissionResponse submit(@CurrentUser LoggedInUser currentUser,
                                     @PathVariable Long taskId,
                                     @RequestParam("audio") MultipartFile audio,
                                     @RequestParam(value = "comment", required = false) String comment) {
        return submissionService.submit(currentUser, taskId, audio, comment);
    }

    @PatchMapping("/submissions/{submissionId}/grade")
    public SubmissionResponse grade(@CurrentUser LoggedInUser currentUser,
                                    @PathVariable Long submissionId,
                                    @Valid @RequestBody GradeRequest request) {
        return submissionService.grade(currentUser, submissionId, request);
    }
}
