package com.massagereservation.backend.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Builder;

@Builder
public record ReservationResponse(
    Long reservationId,
    String folio,
    Long customerUserId,
    Long therapistUserId,
    String reservationStatusCode,
    LocalDateTime scheduledStartAtLocal,
    LocalDateTime scheduledEndAtLocal,
    BigDecimal totalPrice,
    String customerNotes,
    String therapistNotes
) {
}
