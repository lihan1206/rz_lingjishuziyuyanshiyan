package com.lingji.languagelab.service;

import com.lingji.languagelab.domain.Role;
import com.lingji.languagelab.dto.auth.LoggedInUser;
import com.lingji.languagelab.dto.common.StatCard;
import com.lingji.languagelab.dto.dashboard.DashboardResponse;
import com.lingji.languagelab.dto.submission.SubmissionResponse;
import com.lingji.languagelab.dto.task.TaskResponse;
import com.lingji.languagelab.dto.user.UserResponse;
import com.lingji.languagelab.repository.LearningRecordRepository;
import com.lingji.languagelab.repository.SubmissionRepository;
import com.lingji.languagelab.repository.TaskRepository;
import com.lingji.languagelab.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final TaskService taskService;
    private final SubmissionService submissionService;
    private final UserService userService;
    private final TaskRepository taskRepository;
    private final SubmissionRepository submissionRepository;
    private final LearningRecordRepository learningRecordRepository;
    private final UserRepository userRepository;
    private final AuthService authService;

    @Transactional(readOnly = true)
    public DashboardResponse dashboard(LoggedInUser currentUser) {
        Role role = currentUser.role();
        return switch (role) {
            case STUDENT -> studentDashboard(currentUser);
            case TEACHER -> teacherDashboard(currentUser);
            case ADMIN -> adminDashboard(currentUser);
        };
    }

    private DashboardResponse studentDashboard(LoggedInUser currentUser) {
        List<TaskResponse> tasks = taskService.listTasks(currentUser);
        List<SubmissionResponse> submissions = submissionService.listMine(currentUser);
        long totalTasks = tasks.size();
        long submittedCount = submissions.size();
        double averageScore = learningRecordRepository.findByStudentOrderBySubmittedAtDesc(userRepository.findById(currentUser.id()).orElseThrow())
                .stream()
                .mapToInt(record -> record.getScore() == null ? 0 : record.getScore())
                .average()
                .orElse(0.0);
        List<StatCard> stats = List.of(
                new StatCard("可见任务", String.valueOf(totalTasks), "当前公开任务总数"),
                new StatCard("已提交", String.valueOf(submittedCount), "我的录音提交数"),
                new StatCard("平均得分", String.format("%.1f 分", averageScore), "学习记录平均分")
        );
        return new DashboardResponse("学生工作台", stats, tasks, submissions, List.of());
    }

    private DashboardResponse teacherDashboard(LoggedInUser currentUser) {
        List<TaskResponse> tasks = taskService.listTasks(currentUser);
        List<SubmissionResponse> submissions = tasks.stream()
                .flatMap(task -> submissionService.listByTask(currentUser, task.id()).stream())
                .toList();
        long pendingGrading = submissions.stream().filter(item -> item.score() == null).count();
        double averageScore = submissions.stream()
                .map(SubmissionResponse::score)
                .filter(score -> score != null)
                .mapToInt(Integer::intValue)
                .average()
                .orElse(0.0);
        List<StatCard> stats = List.of(
                new StatCard("任务数量", String.valueOf(tasks.size()), "我发布的任务"),
                new StatCard("提交数量", String.valueOf(submissions.size()), "学生提交总数"),
                new StatCard("待评分", String.valueOf(pendingGrading), "尚未处理的作业"),
                new StatCard("平均分", String.format("%.1f 分", averageScore), "已评分作业平均分")
        );
        return new DashboardResponse("教师工作台", stats, tasks, submissions, List.of());
    }

    private DashboardResponse adminDashboard(LoggedInUser currentUser) {
        List<TaskResponse> tasks = taskService.listTasks(currentUser);
        List<UserResponse> users = userService.listUsers(currentUser, null);
        long activeStudents = users.stream().filter(user -> user.role() == Role.STUDENT && user.enabled()).count();
        long activeTeachers = users.stream().filter(user -> user.role() == Role.TEACHER && user.enabled()).count();
        long submissions = submissionRepository.count();
        List<StatCard> stats = List.of(
                new StatCard("用户总数", String.valueOf(users.size()), "系统中所有账号"),
                new StatCard("学生账号", String.valueOf(activeStudents), "已启用学生"),
                new StatCard("教师账号", String.valueOf(activeTeachers), "已启用教师"),
                new StatCard("提交总数", String.valueOf(submissions), "系统录音提交记录")
        );
        return new DashboardResponse("管理员工作台", stats, tasks, List.of(), users);
    }
}
