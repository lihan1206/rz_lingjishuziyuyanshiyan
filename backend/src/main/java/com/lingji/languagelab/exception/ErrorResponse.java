package com.lingji.languagelab.exception;

import java.time.LocalDateTime;

public record ErrorResponse(int code, String message, LocalDateTime timestamp) {
}
