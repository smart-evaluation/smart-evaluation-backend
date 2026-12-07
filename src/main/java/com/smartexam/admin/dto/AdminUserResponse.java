
package com.smartexam.admin.dto;

import java.time.LocalDateTime;
import java.util.Set;

public record AdminUserResponse(
        Long id,
        String fullName,
        String email,
        String mobile,
        Set<String> roles,
        Boolean enabled,
        LocalDateTime createdAt
) {
}
