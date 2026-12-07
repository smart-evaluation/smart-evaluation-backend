
package com.smartexam.admin.controller;

import com.smartexam.admin.dto.StudentActivityResponse;
import com.smartexam.auth.dto.RegistrationRequest;
import com.smartexam.auth.service.AuthenticationService;
import com.smartexam.user.dto.StudentDetailsResponse;
import com.smartexam.user.dto.StudentListResponse;
import com.smartexam.user.dto.UpdateUserProfileRequest;
import com.smartexam.user.service.UserService;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/students")
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
public class AdminStudentController {

    private final UserService userService;

    private final AuthenticationService authenticationService;

    public AdminStudentController(UserService userService, AuthenticationService authenticationService) {
        this.userService = userService;
        this.authenticationService = authenticationService;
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

    @PutMapping("/{studentId}")
    public StudentDetailsResponse updateStudent(
            @PathVariable Long studentId,
            @Valid @RequestBody UpdateUserProfileRequest request) {

        return userService.updateStudent(studentId, request);
    }

    @PostMapping
    public ResponseEntity<StudentDetailsResponse> createStudent(
            @Valid @RequestBody RegistrationRequest request) {

        StudentDetailsResponse response =
                authenticationService.createStudentForAdmin(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
}
