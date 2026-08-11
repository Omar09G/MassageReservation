package com.massagereservation.backend.dto.response;

import java.math.BigDecimal;
import lombok.Builder;

@Builder
public record MassagePackageResponse(
    Long massagePackageId,
    String code,
    String name,
    String description,
    Short totalDurationMinutes,
    BigDecimal localPrice,
    BigDecimal homeServiceExtraPct,
    String currencyCode,
    Boolean allowsLocalService,
    Boolean allowsHomeService,
    Boolean active) {}
