
package com.smartexam.user.controller;

import com.smartexam.catalogue.entity.AcademicGroup;
import com.smartexam.catalogue.repository.AcademicGroupRepository;
import com.smartexam.user.dto.UpdateEnrollmentAcademicGroupRequest;
import com.smartexam.user.entity.StudentAcademicEnrollment;
import com.smartexam.user.repository.StudentAcademicEnrollmentRepository;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin/student-academic-enrollments")
public class StudentAcademicEnrollmentController {

    private final StudentAcademicEnrollmentRepository enrollmentRepository;
    private final AcademicGroupRepository academicGroupRepository;

    public StudentAcademicEnrollmentController(
            StudentAcademicEnrollmentRepository enrollmentRepository,
            AcademicGroupRepository academicGroupRepository) {

        this.enrollmentRepository = enrollmentRepository;
        this.academicGroupRepository = academicGroupRepository;
    }

    @PutMapping("/{enrollmentId}/academic-group")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Transactional
    public ResponseEntity<Map<String, Object>> updateAcademicGroup(
            @PathVariable Long enrollmentId,
            @Valid @RequestBody UpdateEnrollmentAcademicGroupRequest request) {

        StudentAcademicEnrollment enrollment =
                enrollmentRepository.findById(enrollmentId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Student enrollment not found"
                                )
                        );

        AcademicGroup academicGroup =
                academicGroupRepository
                        .findByIdAndActiveTrue(request.academicGroupId())
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Active Academic Group not found"
                                )
                        );

        enrollment.setAcademicGroup(academicGroup);

        StudentAcademicEnrollment updated =
                enrollmentRepository.save(enrollment);

        return ResponseEntity.ok(
                Map.of(
                        "success", true,
                        "message", "Student Academic Group updated successfully",
                        "enrollmentId", updated.getId(),
                        "studentId", updated.getStudent().getId(),
                        "academicGroupId",
                        updated.getAcademicGroup().getId(),
                        "enrollmentStatus",
                        updated.getEnrollmentStatus()
                )
        );
    }
}
