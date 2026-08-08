package com.massagereservation.backend.dto.request;

public record CatalogUpsertRequest(
    String code,
    String name,
    String description,
    Boolean active,
    Short isoDayNumber,
    String settingKey,
    String settingValue
) {
}
