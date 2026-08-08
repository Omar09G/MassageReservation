package com.massagereservation.backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;

public record UserUpdateRequest(
    @NotBlank String firstName,
    @NotBlank String lastName,
    String phoneNumber,
    LocalDate birthDate,
    Boolean active
) {
}
