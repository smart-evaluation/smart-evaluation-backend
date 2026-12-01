
package com.smartexam.admin.controller;

import com.smartexam.user.service.AdminDashboardService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin/dashboard")
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
public class AdminDashboardController {

    private final AdminDashboardService adminDashboardService;

    public AdminDashboardController(
            AdminDashboardService adminDashboardService) {
        this.adminDashboardService = adminDashboardService;
    }

    @GetMapping("/summary")
    public Map<String, Long> getDashboardSummary() {

        long totalStudents =
                adminDashboardService.getTotalStudents();

        long totalAdmins =
                adminDashboardService.getTotalAdmins();
        long activeExams =
                adminDashboardService.getActiveExams();

        return Map.of(
                "totalStudents", totalStudents,
                "totalAdmins", totalAdmins,
                "activeExams", activeExams
        );
    }
}
