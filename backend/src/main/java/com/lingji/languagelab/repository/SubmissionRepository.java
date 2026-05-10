package com.lingji.languagelab.repository;

import com.lingji.languagelab.domain.Submission;
import com.lingji.languagelab.domain.Task;
import com.lingji.languagelab.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SubmissionRepository extends JpaRepository<Submission, Long> {
    List<Submission> findByStudentOrderBySubmittedAtDesc(User student);

    List<Submission> findByTaskOrderBySubmittedAtDesc(Task task);

    Optional<Submission> findByTaskAndStudent(Task task, User student);

    long countByTask(Task task);

    long countByStudent(User student);
}
