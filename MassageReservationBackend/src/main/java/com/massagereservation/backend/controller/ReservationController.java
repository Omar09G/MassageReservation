package com.massagereservation.backend.controller;

import com.massagereservation.backend.dto.common.ApiResponse;
import com.massagereservation.backend.dto.request.ReservationCreateRequest;
import com.massagereservation.backend.dto.request.ReservationStatusChangeRequest;
import com.massagereservation.backend.dto.response.ReservationResponse;
import com.massagereservation.backend.service.reservation.ReservationService;
import com.massagereservation.backend.util.GenericMessageCode;
import com.massagereservation.backend.util.SecurityUtils;
import com.massagereservation.backend.util.TraceIdUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/reservations")
@RequiredArgsConstructor
public class ReservationController {

  private final ReservationService reservationService;

  @PostMapping
  @PreAuthorize("hasAuthority('RESERVATIONS.CREATE')")
  public ApiResponse<ReservationResponse> create(
      @Valid @RequestBody ReservationCreateRequest request, HttpServletRequest httpRequest) {
    String traceId = TraceIdUtils.getOrCreate(httpRequest);
    return ApiResponse.success(
        GenericMessageCode.RESERVATION_CREATED,
        reservationService.createReservation(
            SecurityUtils.currentUser().userId(), request, traceId),
        traceId);
  }

  @GetMapping("/me")
  @PreAuthorize("hasAuthority('RESERVATIONS.VIEW_OWN')")
  public ApiResponse<List<ReservationResponse>> myReservations(HttpServletRequest httpRequest) {
    String traceId = TraceIdUtils.getOrCreate(httpRequest);
    return ApiResponse.success(
        GenericMessageCode.RESERVATIONS_CONSULTED,
        reservationService.listForCustomer(SecurityUtils.currentUser().userId()),
        traceId);
  }

  @GetMapping("/assigned")
  @PreAuthorize("hasAuthority('RESERVATIONS.APPROVE')")
  public ApiResponse<List<ReservationResponse>> assignedReservations(
      HttpServletRequest httpRequest) {
    String traceId = TraceIdUtils.getOrCreate(httpRequest);
    return ApiResponse.success(
        GenericMessageCode.ASSIGNED_RESERVATIONS_CONSULTED,
        reservationService.listForTherapist(SecurityUtils.currentUser().userId()),
        traceId);
  }

  @PutMapping("/{reservationId}/status")
  @PreAuthorize(
      "hasAuthority('RESERVATIONS.APPROVE') or hasAuthority('RESERVATIONS.CANCEL') or hasAuthority('RESERVATIONS.RESCHEDULE')")
  public ApiResponse<ReservationResponse> updateStatus(
      @PathVariable("reservationId") Long reservationId,
      @Valid @RequestBody ReservationStatusChangeRequest request,
      HttpServletRequest httpRequest) {
    String traceId = TraceIdUtils.getOrCreate(httpRequest);
    return ApiResponse.success(
        GenericMessageCode.RESERVATION_STATUS_UPDATED,
        reservationService.updateStatus(
            reservationId, SecurityUtils.currentUser().userId(), request, traceId),
        traceId);
  }
}
