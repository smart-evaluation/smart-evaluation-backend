
package com.smartexam.catalogue.controller;

import com.smartexam.catalogue.dto.request.AcademicGroupRequest;
import com.smartexam.catalogue.dto.request.AcademicGroupSubjectsRequest;
import com.smartexam.catalogue.dto.response.AcademicGroupResponse;
import com.smartexam.catalogue.dto.response.AcademicGroupSubjectsResponse;
import com.smartexam.catalogue.service.AcademicGroupService;
import com.smartexam.common.response.ApiResponse;



import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/academic-groups")
public class AcademicGroupController {

    private final AcademicGroupService academicGroupService;

    public AcademicGroupController(
            AcademicGroupService academicGroupService) {

        this.academicGroupService = academicGroupService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<AcademicGroupResponse>>>
    getActiveAcademicGroups() {

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Academic groups fetched successfully",
                        academicGroupService.getActiveAcademicGroups()
                )
        );
    }

    @GetMapping("/by-class-session")
    public ResponseEntity<ApiResponse<List<AcademicGroupResponse>>>
    getAcademicGroupsByClassSession(
            @RequestParam Long classSessionId) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Academic groups fetched successfully",
                        academicGroupService
                                .getActiveAcademicGroupsByClassSession(
                                        classSessionId
                                )
                )
        );
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<AcademicGroupResponse>>
    createAcademicGroup(
            @Valid @RequestBody AcademicGroupRequest request) {

        AcademicGroupResponse response =
                academicGroupService.create(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                        ApiResponse.success(
                                "Academic group created successfully",
                                response
                        )
                );
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<AcademicGroupResponse>>
    updateAcademicGroup(
            @PathVariable Long id,
            @Valid @RequestBody AcademicGroupRequest request) {

        AcademicGroupResponse response =
                academicGroupService.update(id, request);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Academic group updated successfully",
                        response
                )
        );
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<AcademicGroupResponse>>
    updateAcademicGroupStatus(
            @PathVariable Long id,
            @RequestParam boolean active) {

        AcademicGroupResponse response =
                academicGroupService.updateStatus(id, active);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Academic group status updated successfully",
                        response
                )
        );
    }

    // Assign or replace subjects for an academic group
    @PutMapping("/{id}/subjects")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<AcademicGroupSubjectsResponse>>
    assignSubjects(
            @PathVariable Long id,
            @Valid @RequestBody AcademicGroupSubjectsRequest request) {

        AcademicGroupSubjectsResponse response =
                academicGroupService.assignSubjects(id, request);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Subjects assigned to academic group successfully",
                        response
                )
        );
    }

    // Get subjects assigned to an academic group
    @GetMapping("/{id}/subjects")
    public ResponseEntity<ApiResponse<AcademicGroupSubjectsResponse>>
    getSubjectsByAcademicGroup(
            @PathVariable Long id) {

        AcademicGroupSubjectsResponse response =
                academicGroupService
                        .getSubjectsByAcademicGroup(id);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Academic group subjects fetched successfully",
                        response
                )
        );
    }
}
