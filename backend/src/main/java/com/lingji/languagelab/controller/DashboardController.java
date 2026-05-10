package com.lingji.languagelab.controller;

import com.lingji.languagelab.config.CurrentUser;
import com.lingji.languagelab.dto.auth.LoggedInUser;
import com.lingji.languagelab.dto.dashboard.DashboardResponse;
import com.lingji.languagelab.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/dashboard")
    public DashboardResponse dashboard(@CurrentUser LoggedInUser currentUser) {
        return dashboardService.dashboard(currentUser);
    }
}
