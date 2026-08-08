package com.massagereservation.backend.dto.request;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public record ReservationCreateRequest(
    @NotNull Long therapistUserId,
    Long massageTypeId,
    Long massagePackageId,
    @NotBlank String serviceLocationTypeCode,
    @NotNull @Future LocalDateTime scheduledStartAtLocal,
    @NotNull @Future LocalDateTime scheduledEndAtLocal,
    String serviceAddressLine,
    String serviceNeighborhood,
    String serviceCity,
    String serviceState,
    String servicePostalCode,
    String serviceReference,
    String customerNotes
) {
}
