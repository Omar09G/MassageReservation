package com.massagereservation.backend.dto.response;

import lombok.Builder;

@Builder
public record TherapistProfileResponse(
    Long therapistUserId,
    String professionalLicense,
    Boolean canHomeService,
    Boolean canLocalService,
    Double homeServiceExtraPct,
    String baseCurrencyCode,
    Integer yearsOfExperience,
    String biography,
    Boolean approvalRequired) {}
