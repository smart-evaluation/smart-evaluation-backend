
package com.smartexam.catalogue.controller;

import com.smartexam.catalogue.dto.response.ClassSessionResponse;
import com.smartexam.catalogue.service.ClassSessionService;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/public/class-sessions")
public class PublicClassSessionController {

    private final ClassSessionService classSessionService;

    @GetMapping("/active")
    public List<ClassSessionResponse> getActiveClassSessions() {
        return classSessionService.getActive();
    }
}
