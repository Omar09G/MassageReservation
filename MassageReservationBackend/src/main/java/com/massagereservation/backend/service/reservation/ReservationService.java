package com.massagereservation.backend.service.reservation;

import com.massagereservation.backend.dto.request.ReservationCreateRequest;
import com.massagereservation.backend.dto.request.ReservationStatusChangeRequest;
import com.massagereservation.backend.dto.response.ReservationResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ReservationService {

  ReservationResponse createReservation(
      Long customerUserId, ReservationCreateRequest request, String traceId);

  Page<ReservationResponse> listForCustomer(Long customerUserId, Pageable pageable);

  Page<ReservationResponse> listForTherapist(Long therapistUserId, Pageable pageable);

  ReservationResponse updateStatus(
      Long reservationId, Long actorUserId, ReservationStatusChangeRequest request, String traceId);
}
