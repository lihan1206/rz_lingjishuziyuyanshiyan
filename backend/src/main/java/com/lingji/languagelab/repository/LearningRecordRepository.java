package com.lingji.languagelab.repository;

import com.lingji.languagelab.domain.LearningRecord;
import com.lingji.languagelab.domain.Task;
import com.lingji.languagelab.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LearningRecordRepository extends JpaRepository<LearningRecord, Long> {
    List<LearningRecord> findByStudentOrderBySubmittedAtDesc(User student);

    Optional<LearningRecord> findByStudentAndTask(User student, Task task);

    long countByStudent(User student);
}
