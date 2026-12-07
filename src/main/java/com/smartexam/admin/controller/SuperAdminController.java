
package com.smartexam.admin.controller;

import com.smartexam.admin.dto.AdminUserResponse;
import com.smartexam.admin.dto.CreateAdminRequest;
import com.smartexam.admin.dto.UpdateAdminRequest;
import com.smartexam.admin.service.AdminUserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/super-admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class SuperAdminController {

    private final AdminUserService adminUserService;

    @GetMapping("/dashboard")
    public Map<String, String> getDashboard() {

        return Map.of(
                "message",
                "Welcome to SmartExam Super Admin Dashboard"
        );
    }

    // Create Admin
    @PostMapping("/create-admin")
    public ResponseEntity<AdminUserResponse> createAdmin(
            @Valid @RequestBody CreateAdminRequest request
    ) {

        AdminUserResponse response =
                adminUserService.createAdmin(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // Get all Admins
    @GetMapping("/admins")
    public ResponseEntity<List<AdminUserResponse>> getAllAdmins() {

        return ResponseEntity.ok(
                adminUserService.getAllAdmins()
        );
    }

    // Get Admin by ID
    @GetMapping("/admins/{id}")
    public ResponseEntity<AdminUserResponse> getAdminById(
            @PathVariable Long id
    ) {

        return ResponseEntity.ok(
                adminUserService.getAdminById(id)
        );
    }

    // Update Admin details
    @PutMapping("/admins/{id}")
    public ResponseEntity<AdminUserResponse> updateAdmin(
            @PathVariable Long id,
            @Valid @RequestBody UpdateAdminRequest request
    ) {

        return ResponseEntity.ok(
                adminUserService.updateAdmin(id, request)
        );
    }

    // Enable or disable Admin
    @PatchMapping("/admins/{id}/status")
    public ResponseEntity<AdminUserResponse> updateAdminStatus(
            @PathVariable Long id,
            @RequestBody Map<String, Boolean> request
    ) {

        Boolean enabled = request.get("enabled");

        return ResponseEntity.ok(
                adminUserService.updateAdminStatus(id, enabled)
        );
    }

    // Soft delete Admin
    @DeleteMapping("/admins/{id}")
    public ResponseEntity<Void> deleteAdmin(
            @PathVariable Long id
    ) {

        adminUserService.deleteAdmin(id);

        return ResponseEntity.noContent().build();
    }
}
