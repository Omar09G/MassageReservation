package com.massagereservation.backend.dto.response;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Set;
import lombok.Builder;

@Builder
public record UserResponse(
    Long userId,
    String email,
    String firstName,
    String lastName,
    String phoneNumber,
    LocalDate birthDate,
    String userTypeCode,
    String userStatusCode,
    Boolean active,
    Set<String> roles,
    HashMap<String, String> details) {}
