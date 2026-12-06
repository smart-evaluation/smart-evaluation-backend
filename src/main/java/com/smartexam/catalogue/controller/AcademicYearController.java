
package com.smartexam.catalogue.controller;

import com.smartexam.catalogue.dto.request.CreateAcademicYearRequest;
import com.smartexam.catalogue.dto.response.AcademicYearResponse;
import com.smartexam.catalogue.service.AcademicYearService;
import com.smartexam.common.response.ApiResponse;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/admin/academic-years")
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
public class AcademicYearController {

    private final AcademicYearService academicYearService;

    @PostMapping
    public ResponseEntity<ApiResponse<AcademicYearResponse>>
    createAcademicYear(
            @Valid @RequestBody CreateAcademicYearRequest request) {

        AcademicYearResponse response =
                academicYearService.createAcademicYear(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                        ApiResponse.success(
                                "Academic year created successfully",
                                response
                        )
                );
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<AcademicYearResponse>>>
    getAllAcademicYears() {

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Academic years fetched successfully",
                        academicYearService.getAllAcademicYears()
                )
        );
    }

    @GetMapping("/active")
    public ResponseEntity<ApiResponse<List<AcademicYearResponse>>>
    getActiveAcademicYears() {

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Active academic years fetched successfully",
                        academicYearService.getActiveAcademicYears()
                )
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<AcademicYearResponse>>
    getAcademicYearById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Academic year fetched successfully",
                        academicYearService.getAcademicYearById(id)
                )
        );
    }
}
