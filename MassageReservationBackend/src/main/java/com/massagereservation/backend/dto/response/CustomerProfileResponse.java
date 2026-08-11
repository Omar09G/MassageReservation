package com.massagereservation.backend.dto.response;

import lombok.Builder;

@Builder
public record CustomerProfileResponse(
    Long preferredNotificationChannelId,
    String emergencyContactName,
    String emergencyContactPhone,
    String medicalNotes) {}
