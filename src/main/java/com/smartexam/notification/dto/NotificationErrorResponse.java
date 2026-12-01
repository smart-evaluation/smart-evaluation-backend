
package com.smartexam.notification.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class NotificationErrorResponse {

    private int status;
    private String error;
    private String message;
    private LocalDateTime timestamp;
}
