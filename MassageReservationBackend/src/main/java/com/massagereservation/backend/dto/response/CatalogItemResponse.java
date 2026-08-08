package com.massagereservation.backend.dto.response;

import lombok.Builder;

@Builder
public record CatalogItemResponse(
    Long id,
    String code,
    String name,
    String description,
    Boolean active,
    Short isoDayNumber,
    String settingKey,
    String settingValue
) {
}
