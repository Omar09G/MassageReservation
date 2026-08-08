package com.massagereservation.backend.security.jwt;

import com.massagereservation.backend.enums.TokenType;
import java.time.Instant;
import java.util.Set;
import lombok.Builder;

@Builder
public record JwtClaims(
    String tokenId,
    Long userId,
    String email,
    String userType,
    String sessionId,
    TokenType tokenType,
    Set<String> roles,
    Set<String> permissions,
    Instant issuedAt,
    Instant expiresAt
) {
}
