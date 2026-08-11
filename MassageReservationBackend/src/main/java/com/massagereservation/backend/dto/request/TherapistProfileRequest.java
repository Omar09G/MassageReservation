package com.massagereservation.backend.dto.request;

import jakarta.validation.constraints.NotNull;

public record TherapistProfileRequest(
    @NotNull Long therapistUserId,
    @NotNull String professionalLicense,
    @NotNull Boolean canHomeService,
    @NotNull Boolean canLocalService,
    @NotNull Double homeServiceExtraPct,
    @NotNull String baseCurrencyCode,
    @NotNull Integer yearsOfExperience,
    @NotNull String biography,
    @NotNull Boolean approvalRequired) {}
