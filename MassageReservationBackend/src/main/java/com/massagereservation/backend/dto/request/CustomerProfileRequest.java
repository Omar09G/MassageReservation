package com.massagereservation.backend.dto.request;

import jakarta.validation.constraints.NotNull;

public record CustomerProfileRequest(
    @NotNull Long preferredNotificationChannelId,
    @NotNull String emergencyContactName,
    @NotNull String emergencyContactPhone,
    @NotNull String medicalNotes) {}
