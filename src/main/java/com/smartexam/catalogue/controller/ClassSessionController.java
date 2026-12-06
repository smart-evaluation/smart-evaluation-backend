
package com.smartexam.catalogue.controller;

import com.smartexam.catalogue.dto.request.ClassSessionRequest;
import com.smartexam.catalogue.dto.response.ClassSessionResponse;
import com.smartexam.catalogue.service.ClassSessionService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/admin/class-sessions")
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
public class ClassSessionController {

    private final ClassSessionService classSessionService;

    @GetMapping
    public List<ClassSessionResponse> getAll() {
        return classSessionService.getAll();
    }

    @GetMapping("/active")
    public List<ClassSessionResponse> getActive() {
        return classSessionService.getActive();
    }

    @GetMapping("/{id}")
    public ClassSessionResponse getById(
            @PathVariable Long id
    ) {
        return classSessionService.getById(id);
    }

    @PostMapping
    public ClassSessionResponse create(
            @Valid @RequestBody ClassSessionRequest request
    ) {
        return classSessionService.create(request);
    }

    @PutMapping("/{id}")
    public ClassSessionResponse update(
            @PathVariable Long id,
            @Valid @RequestBody ClassSessionRequest request
    ) {
        return classSessionService.update(id, request);
    }

    @PatchMapping("/{id}/status")
    public ClassSessionResponse updateStatus(
            @PathVariable Long id,
            @RequestParam boolean active
    ) {
        return classSessionService.updateStatus(
                id,
                active
        );
    }
}
