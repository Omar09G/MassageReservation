package com.massagereservation.backend.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.time.LocalDate;
import java.util.Set;

public record UserCreateRequest(
    @Email @NotBlank String email,
    @NotBlank String password,
    @NotBlank String firstName,
    @NotBlank String lastName,
    String phoneNumber,
    LocalDate birthDate,
    @NotBlank String userTypeCode,
    @NotBlank String userStatusCode,
    @NotEmpty Set<String> roleCodes
) {
}
