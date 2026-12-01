
package com.smartexam.admin.controller;

import com.smartexam.admin.dto.StudentActivityResponse;
import com.smartexam.user.dto.StudentDetailsResponse;
import com.smartexam.user.dto.StudentListResponse;
import com.smartexam.user.service.UserService;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/students")
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
public class AdminStudentController {

    private final UserService userService;

    public AdminStudentController(UserService userService) {
        this.userService = userService;
    }
    @GetMapping
    public Page<StudentListResponse> getAllStudents(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean enabled,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException(
                    "Invalid pagination parameters");
        }

        Pageable pageable = PageRequest.of(page, size);

        return userService.searchStudents(
                search,
                enabled,
                pageable
        );
    }

    @GetMapping("/{studentId}")
    public StudentDetailsResponse getStudentById(
            @PathVariable Long studentId) {

        return userService.getStudentById(studentId);
    }

    @PatchMapping("/{studentId}/activate")
    public ResponseEntity<Void> activateStudent(
            @PathVariable Long studentId) {

        userService.activateStudent(studentId);

        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{studentId}/deactivate")
    public ResponseEntity<Void> deactivateStudent(
            @PathVariable Long studentId) {

        userService.deactivateStudent(studentId);

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{studentId}/activity")
    public StudentActivityResponse getStudentActivity(
            @PathVariable Long studentId) {

        return userService.getStudentActivity(studentId);
    }
}
