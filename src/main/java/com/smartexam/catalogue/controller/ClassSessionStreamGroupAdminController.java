
package com.smartexam.catalogue.controller;

import com.smartexam.catalogue.dto.request.ClassSessionStreamGroupRequest;
import com.smartexam.catalogue.dto.response.ClassSessionStreamGroupResponse;
import com.smartexam.catalogue.service.ClassSessionStreamGroupService;
import com.smartexam.common.response.ApiResponse;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/catalogue/class-session-stream-groups")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
public class ClassSessionStreamGroupAdminController {

    private final ClassSessionStreamGroupService service;

    // Get all Class Session -> Stream -> Academic Group mappings
    @GetMapping
    public ResponseEntity<ApiResponse<List<ClassSessionStreamGroupResponse>>>
    getAllMappings() {

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Mappings fetched successfully",
                        service.getAllMappings()
                )
        );
    }

    // Create a new mapping or reactivate an inactive mapping
    @PostMapping
    public ResponseEntity<ApiResponse<ClassSessionStreamGroupResponse>>
    createMapping(
            @Valid @RequestBody
            ClassSessionStreamGroupRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(
                        ApiResponse.success(
                                "Mapping created successfully",
                                service.createMapping(request)
                        )
                );
    }

    // Update an existing mapping
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ClassSessionStreamGroupResponse>>
    updateMapping(
            @PathVariable Long id,
            @Valid @RequestBody
            ClassSessionStreamGroupRequest request) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Mapping updated successfully",
                        service.updateMapping(id, request)
                )
        );
    }

    // Activate or deactivate a mapping
    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<ClassSessionStreamGroupResponse>>
    updateMappingStatus(
            @PathVariable Long id,
            @RequestParam boolean active) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        active
                                ? "Mapping activated successfully"
                                : "Mapping deactivated successfully",
                        service.updateMappingStatus(id, active)
                )
        );
    }
}
