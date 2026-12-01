
package com.smartexam.user.dto;

import java.time.LocalDateTime;

public record StudentListResponse(
        Long studentId,
        String fullName,
        String email,
        String mobile,
        Boolean enabled,
        LocalDateTime registeredAt
) {
}
