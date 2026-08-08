package com.massagereservation.backend.dto.common;

import lombok.Builder;

@Builder
public record ApiErrorDetail(
    String code,
    String message,
    String field
) {
}
