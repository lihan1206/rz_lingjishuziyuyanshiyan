package com.lingji.languagelab.service;

import com.lingji.languagelab.domain.Role;
import com.lingji.languagelab.domain.Task;
import com.lingji.languagelab.domain.User;
import com.lingji.languagelab.dto.auth.LoggedInUser;
import com.lingji.languagelab.dto.task.TaskResponse;
import com.lingji.languagelab.dto.task.TaskUpsertRequest;
import com.lingji.languagelab.exception.BusinessException;
import com.lingji.languagelab.exception.ForbiddenException;
import com.lingji.languagelab.exception.NotFoundException;
import com.lingji.languagelab.repository.SubmissionRepository;
import com.lingji.languagelab.repository.TaskRepository;
import com.lingji.languagelab.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TaskService {

    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final SubmissionRepository submissionRepository;
    private final FileStorageService fileStorageService;

    @Transactional(readOnly = true)
    public List<TaskResponse> listTasks(LoggedInUser currentUser) {
        List<Task> tasks;
        if (currentUser.role() == Role.TEACHER) {
            User teacher = userRepository.findById(currentUser.id()).orElseThrow(() -> new NotFoundException("用户不存在"));
            tasks = taskRepository.findByTeacherAndArchivedFalseOrderByCreatedAtDesc(teacher);
        } else {
            tasks = taskRepository.findByArchivedFalseOrderByCreatedAtDesc();
        }
        return tasks.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public TaskResponse getTask(LoggedInUser currentUser, Long id) {
        ensureReadable(currentUser);
        Task task = taskRepository.findById(id).orElseThrow(() -> new NotFoundException("未找到指定任务"));
        if (Boolean.TRUE.equals(task.getArchived())) {
            throw new NotFoundException("未找到指定任务");
        }
        return toResponse(task);
    }

    @Transactional
    public TaskResponse createTask(LoggedInUser currentUser, TaskUpsertRequest request, MultipartFile attachment) {
        User teacher = ensureTeacher(currentUser);
        Task task = new Task();
        task.setTitle(request.getTitle().trim());
        task.setDescription(request.getDescription().trim());
        task.setDueAt(request.getDueAt());
        task.setTeacher(teacher);
        if (attachment != null && !attachment.isEmpty()) {
            var stored = fileStorageService.save(attachment, "task-attachments");
            task.setAttachmentUrl(stored.url());
            task.setAttachmentName(stored.originalName());
        }
        return toResponse(taskRepository.save(task));
    }

    @Transactional
    public TaskResponse updateTask(LoggedInUser currentUser, Long id, TaskUpsertRequest request, MultipartFile attachment) {
        Task task = taskRepository.findById(id).orElseThrow(() -> new NotFoundException("未找到指定任务"));
        ensureOwnerOrAdmin(currentUser, task);
        task.setTitle(request.getTitle().trim());
        task.setDescription(request.getDescription().trim());
        task.setDueAt(request.getDueAt());
        if (attachment != null && !attachment.isEmpty()) {
            var stored = fileStorageService.save(attachment, "task-attachments");
            task.setAttachmentUrl(stored.url());
            task.setAttachmentName(stored.originalName());
        }
        return toResponse(taskRepository.save(task));
    }

    @Transactional
    public void archiveTask(LoggedInUser currentUser, Long id) {
        Task task = taskRepository.findById(id).orElseThrow(() -> new NotFoundException("未找到指定任务"));
        ensureOwnerOrAdmin(currentUser, task);
        task.setArchived(true);
        taskRepository.save(task);
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> listAllForTeacher(LoggedInUser currentUser) {
        ensureTeacherOrAdmin(currentUser);
        return taskRepository.findByArchivedFalseOrderByCreatedAtDesc().stream().map(this::toResponse).toList();
    }

    private TaskResponse toResponse(Task task) {
        long count = submissionRepository.countByTask(task);
        Double averageScore = submissionRepository.findByTaskOrderBySubmittedAtDesc(task).stream()
                .map(s -> s.getScore())
                .filter(score -> score != null)
                .mapToInt(Integer::intValue)
                .average()
                .orElse(0.0);
        return new TaskResponse(
                task.getId(),
                task.getTitle(),
                task.getDescription(),
                task.getTeacher().getId(),
                task.getTeacher().getName(),
                task.getAttachmentUrl(),
                task.getAttachmentName(),
                task.getDueAt(),
                Boolean.TRUE.equals(task.getArchived()),
                task.getCreatedAt(),
                task.getUpdatedAt(),
                count,
                Math.round(averageScore * 100.0) / 100.0
        );
    }

    private User ensureTeacher(LoggedInUser currentUser) {
        ensureTeacherOrAdmin(currentUser);
        return userRepository.findById(currentUser.id()).orElseThrow(() -> new NotFoundException("用户不存在"));
    }

    private void ensureTeacherOrAdmin(LoggedInUser currentUser) {
        if (currentUser == null || (currentUser.role() != Role.TEACHER && currentUser.role() != Role.ADMIN)) {
            throw new ForbiddenException("只有教师和管理员可以操作任务");
        }
    }

    private void ensureReadable(LoggedInUser currentUser) {
        if (currentUser == null) {
            throw new ForbiddenException("请先登录");
        }
    }

    private void ensureOwnerOrAdmin(LoggedInUser currentUser, Task task) {
        if (currentUser == null) {
            throw new ForbiddenException("请先登录");
        }
        if (currentUser.role() == Role.ADMIN) {
            return;
        }
        if (currentUser.role() != Role.TEACHER || !task.getTeacher().getId().equals(currentUser.id())) {
            throw new ForbiddenException("无权修改该任务");
        }
    }
}
