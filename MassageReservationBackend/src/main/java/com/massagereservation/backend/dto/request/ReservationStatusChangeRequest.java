package com.massagereservation.backend.dto.request;

import jakarta.validation.constraints.NotBlank;

public record ReservationStatusChangeRequest(
    @NotBlank String statusCode,
    String therapistNotes
) {
}
