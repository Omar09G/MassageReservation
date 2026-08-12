package com.massagereservation.backend.dto.response;

import java.time.LocalDateTime;
import lombok.Builder;

@Builder
public record NotificationResponse(
    Long notificationId,
    Long reservationId,
    Long senderUserId,
    Long recipientUserId,
    Long therapistUserId,
    Long customerUserId,
    String channelCode,
    String statusCode,
    String type,
    String title,
    String message,
    String payloadJson,
    LocalDateTime sentAtLocal,
    LocalDateTime readAtLocal,
    LocalDateTime createdAtLocal) {}
