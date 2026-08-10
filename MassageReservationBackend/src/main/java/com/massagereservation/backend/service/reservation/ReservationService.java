package com.massagereservation.backend.service.reservation;

import com.massagereservation.backend.dto.request.ReservationCreateRequest;
import com.massagereservation.backend.dto.request.ReservationStatusChangeRequest;
import com.massagereservation.backend.dto.response.ReservationResponse;
import java.util.List;

public interface ReservationService {

  ReservationResponse createReservation(
      Long customerUserId, ReservationCreateRequest request, String traceId);

  List<ReservationResponse> listForCustomer(Long customerUserId);

  List<ReservationResponse> listForTherapist(Long therapistUserId);

  ReservationResponse updateStatus(
      Long reservationId, Long actorUserId, ReservationStatusChangeRequest request, String traceId);
}
