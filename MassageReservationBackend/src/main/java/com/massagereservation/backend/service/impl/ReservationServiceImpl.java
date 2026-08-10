package com.massagereservation.backend.service.impl;

import com.massagereservation.backend.dto.request.ReservationCreateRequest;
import com.massagereservation.backend.dto.request.ReservationStatusChangeRequest;
import com.massagereservation.backend.dto.response.ReservationResponse;
import com.massagereservation.backend.entity.AppUser;
import com.massagereservation.backend.entity.Reservation;
import com.massagereservation.backend.entity.ReservationStatusCatalog;
import com.massagereservation.backend.exception.BusinessException;
import com.massagereservation.backend.exception.ResourceNotFoundException;
import com.massagereservation.backend.mapper.ReservationMapper;
import com.massagereservation.backend.repository.AppUserRepository;
import com.massagereservation.backend.repository.MassagePackageRepository;
import com.massagereservation.backend.repository.MassageTypeRepository;
import com.massagereservation.backend.repository.ReservationRepository;
import com.massagereservation.backend.repository.ReservationStatusCatalogRepository;
import com.massagereservation.backend.repository.ServiceLocationTypeCatalogRepository;
import com.massagereservation.backend.service.reservation.ReservationService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReservationServiceImpl implements ReservationService {

  private final ReservationRepository reservationRepository;
  private final AppUserRepository appUserRepository;
  private final MassageTypeRepository massageTypeRepository;
  private final MassagePackageRepository massagePackageRepository;
  private final ServiceLocationTypeCatalogRepository serviceLocationTypeCatalogRepository;
  private final ReservationStatusCatalogRepository reservationStatusCatalogRepository;
  private final ReservationMapper reservationMapper;
  private final AuditService auditService;

  @Override
  @Transactional
  public ReservationResponse createReservation(
      Long customerUserId, ReservationCreateRequest request, String traceId) {
    AppUser customer =
        appUserRepository
            .findById(Objects.requireNonNull(customerUserId))
            .orElseThrow(() -> new ResourceNotFoundException("Cliente no encontrado"));
    AppUser therapist =
        appUserRepository
            .findById(Objects.requireNonNull(request.therapistUserId()))
            .orElseThrow(() -> new ResourceNotFoundException("Masajista no encontrado"));

    if ((request.massageTypeId() == null && request.massagePackageId() == null)
        || (request.massageTypeId() != null && request.massagePackageId() != null)) {
      throw new BusinessException(
          "INVALID_RESERVATION_SERVICE",
          "Debes indicar un masaje o un paquete, pero no ambos",
          HttpStatus.BAD_REQUEST);
    }

    Reservation reservation = new Reservation();
    reservation.setFolio(generateFolio());
    reservation.setCustomerUser(customer);
    reservation.setTherapistUser(therapist);
    reservation.setMassageType(
        request.massageTypeId() == null
            ? null
            : massageTypeRepository
                .findById(Objects.requireNonNull(request.massageTypeId()))
                .orElseThrow(() -> new ResourceNotFoundException("Tipo de masaje no encontrado")));
    reservation.setMassagePackage(
        request.massagePackageId() == null
            ? null
            : massagePackageRepository
                .findById(Objects.requireNonNull(request.massagePackageId()))
                .orElseThrow(() -> new ResourceNotFoundException("Paquete no encontrado")));
    reservation.setServiceLocationType(
        serviceLocationTypeCatalogRepository
            .findByCode(request.serviceLocationTypeCode())
            .orElseThrow(() -> new ResourceNotFoundException("Tipo de ubicación no encontrado")));
    reservation.setServiceAddressLine(request.serviceAddressLine());
    reservation.setServiceNeighborhood(request.serviceNeighborhood());
    reservation.setServiceCity(request.serviceCity());
    reservation.setServiceState(request.serviceState());
    reservation.setServicePostalCode(request.servicePostalCode());
    reservation.setServiceReference(request.serviceReference());
    reservation.setScheduledStartAtLocal(request.scheduledStartAtLocal());
    reservation.setScheduledEndAtLocal(request.scheduledEndAtLocal());
    reservation.setRequestedDurationMinutes(
        (short)
            java.time.Duration.between(
                    request.scheduledStartAtLocal(), request.scheduledEndAtLocal())
                .toMinutes());
    reservation.setBasePrice(BigDecimal.ZERO);
    reservation.setHomeServiceExtraPct(BigDecimal.ZERO);
    reservation.setHomeServiceExtraAmount(BigDecimal.ZERO);
    reservation.setTotalPrice(BigDecimal.ZERO);
    ReservationStatusCatalog pending =
        reservationStatusCatalogRepository
            .findByCode("PENDING_APPROVAL")
            .orElseThrow(
                () -> new ResourceNotFoundException("Estatus de reservación no encontrado"));
    reservation.setReservationStatus(pending);
    reservation.setCustomerNotes(request.customerNotes());
    reservation.setCreatedByUserId(customerUserId);
    reservation.setUpdatedByUserId(customerUserId);
    Reservation saved = reservationRepository.save(reservation);
    auditService.log(
        customerUserId,
        null,
        customerUserId,
        therapist.getUserId(),
        saved.getReservationId(),
        "reservation",
        saved.getReservationId(),
        "RESERVATION.CREATE",
        "Creación de reservación",
        null,
        saved.getFolio());
    return reservationMapper.toResponse(saved);
  }

  @Override
  @Transactional(readOnly = true)
  public List<ReservationResponse> listForCustomer(Long customerUserId) {

    List<Reservation> reservations = reservationRepository.findByCustomerUserUserId(customerUserId);
    if (reservations.isEmpty()) {
      throw new ResourceNotFoundException(
          "No se encontraron reservaciones para el cliente: " + customerUserId);
    }
    return reservations.stream().map(reservationMapper::toResponse).toList();
  }

  @Override
  @Transactional(readOnly = true)
  public List<ReservationResponse> listForTherapist(Long therapistUserId) {
    return reservationRepository.findByTherapistUserUserId(therapistUserId).stream()
        .map(reservationMapper::toResponse)
        .toList();
  }

  @Override
  @Transactional
  public ReservationResponse updateStatus(
      Long reservationId,
      Long actorUserId,
      ReservationStatusChangeRequest request,
      String traceId) {
    Reservation reservation =
        reservationRepository
            .findById(Objects.requireNonNull(reservationId))
            .orElseThrow(() -> new ResourceNotFoundException("Reservación no encontrada"));
    ReservationStatusCatalog status =
        reservationStatusCatalogRepository
            .findByCode(request.statusCode())
            .orElseThrow(
                () -> new ResourceNotFoundException("Estatus de reservación no encontrado"));
    reservation.setReservationStatus(status);
    reservation.setTherapistNotes(request.therapistNotes());
    reservation.setUpdatedByUserId(actorUserId);
    if ("APPROVED".equals(status.getCode())) {
      reservation.setApprovedAtLocal(LocalDateTime.now());
    }
    if (status.getCode().startsWith("CANCELLED")) {
      reservation.setCancelledAtLocal(LocalDateTime.now());
    }
    auditService.log(
        actorUserId,
        null,
        reservation.getCustomerUser().getUserId(),
        reservation.getTherapistUser().getUserId(),
        reservation.getReservationId(),
        "reservation",
        reservation.getReservationId(),
        "RESERVATION.STATUS_UPDATED",
        "Cambio de estatus de reservación",
        null,
        status.getCode());
    return reservationMapper.toResponse(reservationRepository.save(reservation));
  }

  private String generateFolio() {
    return "RES-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
  }
}
