package com.massagereservation.backend.dto.response;

import java.util.Set;
import lombok.Builder;

@Builder
public record LoginResponse(
    String accessToken,
    String refreshToken,
    Long userId,
    String email,
    String userType,
    Set<String> roles,
    Set<String> permissions
) {
}
