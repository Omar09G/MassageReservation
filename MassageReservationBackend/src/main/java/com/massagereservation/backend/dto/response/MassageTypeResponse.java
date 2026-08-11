package com.massagereservation.backend.dto.response;

import java.math.BigDecimal;
import lombok.Builder;

@Builder
public record MassageTypeResponse(
    Long massageTypeId,
    String categoryCode,
    String code,
    String name,
    String description,
    Short durationMinutes,
    BigDecimal localPrice,
    BigDecimal homeServiceExtraPct,
    String currencyCode,
    Boolean allowsLocalService,
    Boolean allowsHomeService,
    Boolean active) {}
