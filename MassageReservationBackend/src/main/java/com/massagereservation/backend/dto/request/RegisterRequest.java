package com.massagereservation.backend.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record RegisterRequest(
    @Email @NotBlank String email,
    @NotBlank @Size(min = 8, max = 64) String password,
    @NotBlank String firstName,
    @NotBlank String lastName,
    String phoneNumber,
    LocalDate birthDate
) {
}
