package com.lingji.languagelab.service;

import com.lingji.languagelab.domain.LearningRecord;
import com.lingji.languagelab.domain.Role;
import com.lingji.languagelab.domain.Submission;
import com.lingji.languagelab.domain.Task;
import com.lingji.languagelab.domain.User;
import com.lingji.languagelab.dto.auth.LoggedInUser;
import com.lingji.languagelab.dto.submission.GradeRequest;
import com.lingji.languagelab.dto.record.LearningRecordResponse;
import com.lingji.languagelab.dto.submission.SubmissionResponse;
import com.lingji.languagelab.exception.BusinessException;
import com.lingji.languagelab.exception.ForbiddenException;
import com.lingji.languagelab.exception.NotFoundException;
import com.lingji.languagelab.repository.LearningRecordRepository;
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
public class SubmissionService {

    private final SubmissionRepository submissionRepository;
    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final LearningRecordRepository learningRecordRepository;
    private final FileStorageService fileStorageService;

    @Transactional
    public SubmissionResponse submit(LoggedInUser currentUser, Long taskId, MultipartFile audio, String studentComment) {
        if (currentUser == null || currentUser.role() != Role.STUDENT) {
            throw new ForbiddenException("只有学生可以提交录音");
        }
        Task task = taskRepository.findById(taskId).orElseThrow(() -> new NotFoundException("未找到指定任务"));
        if (Boolean.TRUE.equals(task.getArchived())) {
            throw new BusinessException("该任务已归档，无法提交");
        }
        User student = userRepository.findById(currentUser.id()).orElseThrow(() -> new NotFoundException("用户不存在"));
        var stored = fileStorageService.save(audio, "submissions");
        Submission submission = submissionRepository.findByTaskAndStudent(task, student).orElseGet(Submission::new);
        submission.setTask(task);
        submission.setStudent(student);
        submission.setAudioUrl(stored.url());
        submission.setAudioName(stored.originalName());
        submission.setStudentComment(studentComment);
        submission.setScore(null);
        submission.setComment(null);
        Submission saved = submissionRepository.save(submission);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<SubmissionResponse> listMine(LoggedInUser currentUser) {
        User student = requireStudent(currentUser);
        return submissionRepository.findByStudentOrderBySubmittedAtDesc(student).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<SubmissionResponse> listByTask(LoggedInUser currentUser, Long taskId) {
        ensureTeacherOrAdmin(currentUser);
        Task task = taskRepository.findById(taskId).orElseThrow(() -> new NotFoundException("未找到指定任务"));
        if (currentUser.role() == Role.TEACHER && !task.getTeacher().getId().equals(currentUser.id())) {
            throw new ForbiddenException("无权查看该任务的提交");
        }
        return submissionRepository.findByTaskOrderBySubmittedAtDesc(task).stream().map(this::toResponse).toList();
    }

    @Transactional
    public SubmissionResponse grade(LoggedInUser currentUser, Long submissionId, GradeRequest request) {
        Submission submission = submissionRepository.findById(submissionId).orElseThrow(() -> new NotFoundException("未找到指定提交"));
        ensureTeacherOrAdmin(currentUser, submission.getTask());
        submission.setScore(request.score());
        submission.setComment(request.comment());
        Submission saved = submissionRepository.save(submission);
        upsertLearningRecord(saved);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public long countMine(LoggedInUser currentUser) {
        User student = requireStudent(currentUser);
        return submissionRepository.countByStudent(student);
    }

    @Transactional(readOnly = true)
    public List<LearningRecordResponse> learningRecords(LoggedInUser currentUser) {
        User student = requireStudent(currentUser);
        return learningRecordRepository.findByStudentOrderBySubmittedAtDesc(student).stream()
                .map(record -> new LearningRecordResponse(
                        record.getId(),
                        record.getTask().getId(),
                        record.getTask().getTitle(),
                        record.getScore(),
                        record.getSubmittedAt()
                ))
                .toList();
    }

    private void upsertLearningRecord(Submission submission) {
        if (submission.getScore() == null) {
            return;
        }
        LearningRecord record = learningRecordRepository.findByStudentAndTask(submission.getStudent(), submission.getTask())
                .orElseGet(LearningRecord::new);
        record.setStudent(submission.getStudent());
        record.setTask(submission.getTask());
        record.setScore(submission.getScore());
        learningRecordRepository.save(record);
    }

    private User requireStudent(LoggedInUser currentUser) {
        if (currentUser == null || currentUser.role() != Role.STUDENT) {
            throw new ForbiddenException("只有学生可以查看该内容");
        }
        return userRepository.findById(currentUser.id()).orElseThrow(() -> new NotFoundException("用户不存在"));
    }

    private void ensureTeacherOrAdmin(LoggedInUser currentUser) {
        if (currentUser == null || (currentUser.role() != Role.TEACHER && currentUser.role() != Role.ADMIN)) {
            throw new ForbiddenException("无权访问该功能");
        }
    }

    private void ensureTeacherOrAdmin(LoggedInUser currentUser, Task task) {
        ensureTeacherOrAdmin(currentUser);
        if (currentUser.role() == Role.TEACHER && !task.getTeacher().getId().equals(currentUser.id())) {
            throw new ForbiddenException("无权评分该任务的提交");
        }
    }

    private SubmissionResponse toResponse(Submission submission) {
        return new SubmissionResponse(
                submission.getId(),
                submission.getTask().getId(),
                submission.getTask().getTitle(),
                submission.getStudent().getId(),
                submission.getStudent().getName(),
                submission.getAudioUrl(),
                submission.getAudioName(),
                submission.getStudentComment(),
                submission.getScore(),
                submission.getComment(),
                submission.getSubmittedAt(),
                submission.getUpdatedAt()
        );
    }
}
