package com.lingji.languagelab.repository;

import com.lingji.languagelab.domain.Role;
import com.lingji.languagelab.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);

    List<User> findByRoleOrderByCreatedAtDesc(Role role);

    boolean existsByUsername(String username);
}
