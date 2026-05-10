package com.lingji.languagelab.domain;

public enum Role {
    STUDENT,
    TEACHER,
    ADMIN;

    public String getChineseName() {
        return switch (this) {
            case STUDENT -> "学生";
            case TEACHER -> "教师";
            case ADMIN -> "管理员";
        };
    }
}
