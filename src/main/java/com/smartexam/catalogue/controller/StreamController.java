
package com.smartexam.catalogue.controller;

import com.smartexam.common.response.ApiResponse;
import com.smartexam.catalogue.dto.request.CreateStreamRequest;
import com.smartexam.catalogue.dto.response.StreamResponse;
import com.smartexam.catalogue.service.StreamService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/catalogue/streams")
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
public class StreamController {

    private final StreamService streamService;

    public StreamController(StreamService streamService) {
        this.streamService = streamService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<StreamResponse>> createStream(
            @Valid @RequestBody CreateStreamRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        "Stream created successfully",
                        streamService.createStream(request)
                ));
    }

    @GetMapping("/exam-levels/{examLevelId}")
    public ResponseEntity<ApiResponse<List<StreamResponse>>>
    getStreamsByExamLevel(
            @PathVariable Long examLevelId) {

        return ResponseEntity.ok(ApiResponse.success(
                "Streams fetched successfully",
                streamService.getStreamsByExamLevel(examLevelId)
        ));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<StreamResponse>> getStreamById(
            @PathVariable Long id) {

        return ResponseEntity.ok(ApiResponse.success(
                "Stream fetched successfully",
                streamService.getStreamById(id)
        ));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<StreamResponse>> updateStream(
            @PathVariable Long id,
            @Valid @RequestBody CreateStreamRequest request) {

        return ResponseEntity.ok(ApiResponse.success(
                "Stream updated successfully",
                streamService.updateStream(id, request)
        ));
    }

    @PatchMapping("/{id}/activate")
    public ResponseEntity<ApiResponse<Void>> activateStream(
            @PathVariable Long id) {

        streamService.activateStream(id);

        return ResponseEntity.ok(ApiResponse.success(
                "Stream activated successfully",
                null
        ));
    }

    @PatchMapping("/{id}/deactivate")
    public ResponseEntity<ApiResponse<Void>> deactivateStream(
            @PathVariable Long id) {

        streamService.deactivateStream(id);

        return ResponseEntity.ok(ApiResponse.success(
                "Stream deactivated successfully",
                null
        ));
    }
}
