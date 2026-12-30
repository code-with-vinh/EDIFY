package com.edify.api.progress;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.edify.api.progress.dto.DashboardResponse;
import com.edify.api.security.CurrentUser;

@RestController
@RequestMapping({"/api/v1/dashboard", "/api/v1/me/dashboard"})
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    public DashboardResponse dashboard(@AuthenticationPrincipal CurrentUser currentUser) {
        return dashboardService.getDashboard(currentUser.id());
    }
}
