package com.massagereservation.backend.dto.response;

import java.time.LocalDateTime;
import lombok.Builder;

@Builder
public record AuditEventResponse(
    Long auditEventId,
    Long actorUserId,
    Long actorRoleId,
    Long customerUserId,
    Long therapistUserId,
    Long reservationId,
    String entityTable,
    Long entityId,
    String actionCode,
    String eventDescription,
    String oldValuesJson,
    String newValuesJson,
    String ipAddress,
    Boolean adminOnly,
    LocalDateTime createdAtLocal) {}
