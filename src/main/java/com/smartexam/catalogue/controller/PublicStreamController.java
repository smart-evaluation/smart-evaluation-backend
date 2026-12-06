
package com.smartexam.catalogue.controller;

import com.smartexam.catalogue.entity.Stream;
import com.smartexam.catalogue.repository.ClassSessionExamLevelRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/public/class-sessions")
public class PublicStreamController {

    private final ClassSessionExamLevelRepository mappingRepository;

    @GetMapping("/{classSessionId}/streams")
    public List<StreamResponse> getStreamsByClassSession(
            @PathVariable Long classSessionId) {

        return mappingRepository
                .findActiveStreamsByClassSessionId(classSessionId)
                .stream()
                .map(stream -> new StreamResponse(
                        stream.getId(),
                        stream.getName(),
                        stream.getCode()
                ))
                .toList();
    }

    public record StreamResponse(
            Long id,
            String name,
            String code
    ) {}
}
