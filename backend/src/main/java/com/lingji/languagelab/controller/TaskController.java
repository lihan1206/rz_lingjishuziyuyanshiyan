package com.lingji.languagelab.controller;

import com.lingji.languagelab.config.CurrentUser;
import com.lingji.languagelab.dto.auth.LoggedInUser;
import com.lingji.languagelab.dto.task.TaskResponse;
import com.lingji.languagelab.dto.task.TaskUpsertRequest;
import com.lingji.languagelab.service.TaskService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
public class TaskController {

    private final TaskService taskService;

    @GetMapping
    public List<TaskResponse> list(@CurrentUser LoggedInUser currentUser) {
        return taskService.listTasks(currentUser);
    }

    @GetMapping("/{id}")
    public TaskResponse detail(@CurrentUser LoggedInUser currentUser, @PathVariable Long id) {
        return taskService.getTask(currentUser, id);
    }

    @PostMapping
    public TaskResponse create(@CurrentUser LoggedInUser currentUser,
                               @Valid @ModelAttribute TaskUpsertRequest request,
                               @RequestPart(value = "attachment", required = false) MultipartFile attachment) {
        return taskService.createTask(currentUser, request, attachment);
    }

    @PutMapping("/{id}")
    public TaskResponse update(@CurrentUser LoggedInUser currentUser,
                               @PathVariable Long id,
                               @Valid @ModelAttribute TaskUpsertRequest request,
                               @RequestPart(value = "attachment", required = false) MultipartFile attachment) {
        return taskService.updateTask(currentUser, id, request, attachment);
    }

    @DeleteMapping("/{id}")
    public void archive(@CurrentUser LoggedInUser currentUser, @PathVariable Long id) {
        taskService.archiveTask(currentUser, id);
    }
}
