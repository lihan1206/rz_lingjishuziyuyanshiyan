package com.lingji.languagelab.repository;

import com.lingji.languagelab.domain.Task;
import com.lingji.languagelab.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TaskRepository extends JpaRepository<Task, Long> {
    List<Task> findByArchivedFalseOrderByCreatedAtDesc();

    List<Task> findByTeacherAndArchivedFalseOrderByCreatedAtDesc(User teacher);
}
