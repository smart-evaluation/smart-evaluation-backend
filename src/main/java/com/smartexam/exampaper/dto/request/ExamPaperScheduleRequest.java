package com.smartexam.exampaper.dto.request;

import java.time.LocalDateTime;

public record ExamPaperScheduleRequest(
        LocalDateTime startTime,
        LocalDateTime endTime
) {
}