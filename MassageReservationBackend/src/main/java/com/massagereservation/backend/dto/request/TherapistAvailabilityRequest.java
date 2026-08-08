package com.massagereservation.backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalTime;

public record TherapistAvailabilityRequest(
    @NotNull Long therapistUserId,
    @NotNull Long dayOfWeekId,
    @NotNull LocalTime startTimeLocal,
    @NotNull LocalTime endTimeLocal,
    LocalDate validFrom,
    LocalDate validTo,
    @NotBlank String serviceLocationTypeCode,
    Boolean active
) {
}
