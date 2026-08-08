package com.massagereservation.backend.dto.response;

import java.time.LocalDate;
import java.time.LocalTime;
import lombok.Builder;

@Builder
public record TherapistAvailabilityResponse(
    Long therapistAvailabilityId,
    Long therapistUserId,
    Long dayOfWeekId,
    String dayCode,
    LocalTime startTimeLocal,
    LocalTime endTimeLocal,
    LocalDate validFrom,
    LocalDate validTo,
    String serviceLocationTypeCode,
    Boolean active
) {
}
