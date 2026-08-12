package com.massagereservation.backend.service.impl;

import com.massagereservation.backend.dto.notification.NotificationCommand;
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
import com.massagereservation.backend.service.NotificationService;
import com.massagereservation.backend.service.reservation.ReservationService;
import com.massagereservation.backend.util.GenericMessageCode;
import com.massagereservation.backend.util.GenericMessageCodeError;
import com.massagereservation.backend.util.GenericMessageMQ;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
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
  private final NotificationService notificationService;

  @Override
  @Transactional
  public ReservationResponse createReservation(
      Long customerUserId, ReservationCreateRequest request, String traceId) {
    AppUser customer =
        appUserRepository
            .findById(Objects.requireNonNull(customerUserId))
            .orElseThrow(
                () ->
                    new ResourceNotFoundException(
                        GenericMessageCodeError.RESERVATION_USER_NOT_FOUND));
    AppUser therapist =
        appUserRepository
            .findById(Objects.requireNonNull(request.therapistUserId()))
            .orElseThrow(
                () ->
                    new ResourceNotFoundException(
                        GenericMessageCodeError.RESERVATION_USER_NOT_FOUND));

    if ((request.massageTypeId() == null && request.massagePackageId() == null)
        || (request.massageTypeId() != null && request.massagePackageId() != null)) {
      throw new BusinessException(
          GenericMessageCodeError.INVALID_RESERVATION_SERVICE,
          GenericMessageCodeError.INVALID_RESERVATION_SERVICE_MASSAGE,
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
                .orElseThrow(
                    () ->
                        new ResourceNotFoundException(
                            GenericMessageCodeError.RESERVATION_TYPE_MASSAGE_NOT_FOUND)));
    reservation.setMassagePackage(
        request.massagePackageId() == null
            ? null
            : massagePackageRepository
                .findById(Objects.requireNonNull(request.massagePackageId()))
                .orElseThrow(
                    () ->
                        new ResourceNotFoundException(
                            GenericMessageCodeError.RESERVATION_TYPE_MASSAGE_NOT_FOUND)));
    reservation.setServiceLocationType(
        serviceLocationTypeCatalogRepository
            .findByCode(request.serviceLocationTypeCode())
            .orElseThrow(
                () ->
                    new ResourceNotFoundException(
                        GenericMessageCodeError.RESERVATION_TYPE_MASSAGE_NOT_FOUND)));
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
            .findByCode(GenericMessageCode.CODE_PENDING_APPROVAL)
            .orElseThrow(
                () ->
                    new ResourceNotFoundException(
                        GenericMessageCodeError.RESERVATION_STATUS_NOT_FOUND));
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
        GenericMessageCode.AUDIT_LOG_TABLA_RESERVATION,
        saved.getReservationId(),
        GenericMessageCodeError.RESERVATION_CREATE,
        GenericMessageCode.RESERVATION_CREATE,
        null,
        saved.getFolio());
    notifyReservationCreated(saved, customerUserId, therapist.getUserId(), traceId);
    return reservationMapper.toResponse(saved);
  }

  @Override
  @Transactional(readOnly = true)
  public List<ReservationResponse> listForCustomer(Long customerUserId) {

    List<Reservation> reservations = reservationRepository.findByCustomerUserUserId(customerUserId);
    if (reservations.isEmpty()) {
      throw new ResourceNotFoundException(
          GenericMessageCodeError.RESERVATION_NOT_FOUND_FOR_CUSTOMER + ": " + customerUserId);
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
            .orElseThrow(
                () -> new ResourceNotFoundException(GenericMessageCodeError.RESERVATION_NOT_FOUND));
    ReservationStatusCatalog status =
        reservationStatusCatalogRepository
            .findByCode(request.statusCode())
            .orElseThrow(
                () ->
                    new ResourceNotFoundException(
                        GenericMessageCodeError.RESERVATION_STATUS_NOT_FOUND));
    reservation.setReservationStatus(status);
    reservation.setTherapistNotes(request.therapistNotes());
    reservation.setUpdatedByUserId(actorUserId);
    if (GenericMessageCode.CODE_APPROVED.equals(status.getCode())) {
      reservation.setApprovedAtLocal(
          LocalDateTime.now(ZoneId.of(GenericMessageCode.ZONE_ID_DEFAULT)));
    }
    if (GenericMessageCode.CODE_CANCELLED.equals(status.getCode())) {
      reservation.setCancelledAtLocal(
          LocalDateTime.now(ZoneId.of(GenericMessageCode.ZONE_ID_DEFAULT)));
    }
    auditService.log(
        actorUserId,
        null,
        reservation.getCustomerUser().getUserId(),
        reservation.getTherapistUser().getUserId(),
        reservation.getReservationId(),
        GenericMessageCode.AUDIT_LOG_TABLA_RESERVATION,
        reservation.getReservationId(),
        GenericMessageCodeError.RESERVATION_STATUS_UPDATED,
        GenericMessageCodeError.RESERVATION_STATUS_CHANGE,
        null,
        status.getCode());
    notifyStatusChanged(reservation, actorUserId, status.getCode(), traceId);
    return reservationMapper.toResponse(reservationRepository.save(reservation));
  }

  private String generateFolio() {
    return "RES-"
        + LocalDateTime.now(ZoneId.of(GenericMessageCode.ZONE_ID_DEFAULT))
            .format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
  }

  private void notifyReservationCreated(
      Reservation reservation, Long customerUserId, Long therapistUserId, String traceId) {
    String payloadJson = "{\"folio\":\"" + reservation.getFolio() + "\"}";
    notificationService.create(
        new NotificationCommand(
            customerUserId,
            customerUserId,
            customerUserId,
            therapistUserId,
            reservation.getReservationId(),
            GenericMessageMQ.NOTIFICATION_CHANNEL_IN_APP,
            GenericMessageCode.NOTIFICATION_TYPE_RESERVATION_CREATED,
            "Reservation created",
            "Your massage reservation " + reservation.getFolio() + " has been created.",
            payloadJson),
        traceId);
    notificationService.create(
        new NotificationCommand(
            customerUserId,
            therapistUserId,
            customerUserId,
            therapistUserId,
            reservation.getReservationId(),
            GenericMessageMQ.NOTIFICATION_CHANNEL_EMAIL,
            GenericMessageCode.NOTIFICATION_TYPE_RESERVATION_CREATED,
            "New reservation assigned",
            "A new massage reservation " + reservation.getFolio() + " has been assigned to you.",
            payloadJson),
        traceId);
  }

  private void notifyStatusChanged(
      Reservation reservation, Long actorUserId, String statusCode, String traceId) {
    String payloadJson =
        "{\"folio\":\"" + reservation.getFolio() + "\",\"status\":\"" + statusCode + "\"}";
    notificationService.create(
        new NotificationCommand(
            actorUserId,
            reservation.getCustomerUser().getUserId(),
            reservation.getCustomerUser().getUserId(),
            reservation.getTherapistUser().getUserId(),
            reservation.getReservationId(),
            GenericMessageMQ.NOTIFICATION_CHANNEL_EMAIL,
            GenericMessageCode.NOTIFICATION_TYPE_RESERVATION_STATUS,
            "Reservation status updated",
            "Your reservation " + reservation.getFolio() + " is now " + statusCode + ".",
            payloadJson),
        traceId);
  }
}
