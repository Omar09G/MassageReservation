package com.massagereservation.backend.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.massagereservation.backend.dto.notification.NotificationCommand;
import com.massagereservation.backend.dto.request.ReservationCreateRequest;
import com.massagereservation.backend.dto.request.ReservationStatusChangeRequest;
import com.massagereservation.backend.dto.response.ReservationResponse;
import com.massagereservation.backend.entity.AppUser;
import com.massagereservation.backend.entity.MassageType;
import com.massagereservation.backend.entity.Reservation;
import com.massagereservation.backend.entity.ReservationStatusCatalog;
import com.massagereservation.backend.entity.ServiceLocationTypeCatalog;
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
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class ReservationServiceImplTest {

  @Mock private ReservationRepository reservationRepository;
  @Mock private AppUserRepository appUserRepository;
  @Mock private MassageTypeRepository massageTypeRepository;
  @Mock private MassagePackageRepository massagePackageRepository;
  @Mock private ServiceLocationTypeCatalogRepository serviceLocationTypeCatalogRepository;
  @Mock private ReservationStatusCatalogRepository reservationStatusCatalogRepository;
  @Mock private ReservationMapper reservationMapper;
  @Mock private AuditService auditService;
  @Mock private NotificationService notificationService;

  @InjectMocks private ReservationServiceImpl service;

  @Test
  void createReservation_validRequest_persistsAndNotifies() {
    AppUser customer = user(1L);
    AppUser therapist = user(2L);
    when(appUserRepository.findById(1L)).thenReturn(Optional.of(customer));
    when(appUserRepository.findById(2L)).thenReturn(Optional.of(therapist));

    ServiceLocationTypeCatalog location = new ServiceLocationTypeCatalog();
    location.setCode("LOCAL");

    MassageType massageType = new MassageType();
    massageType.setMassageTypeId(10L);

    ReservationStatusCatalog pending = new ReservationStatusCatalog();
    pending.setCode("PENDING_APPROVAL");

    when(serviceLocationTypeCatalogRepository.findByCode("LOCAL"))
        .thenReturn(Optional.of(location));
    when(massageTypeRepository.findById(10L)).thenReturn(Optional.of(massageType));
    when(reservationStatusCatalogRepository.findByCode(any())).thenReturn(Optional.of(pending));
    when(reservationRepository.save(any(Reservation.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    when(reservationMapper.toResponse(any(Reservation.class)))
        .thenReturn(
            ReservationResponse.builder().reservationId(1L).folio("RES-20260811093000").build());

    ReservationCreateRequest request =
        new ReservationCreateRequest(
            2L,
            10L,
            null,
            "LOCAL",
            LocalDateTime.of(2026, 8, 15, 10, 0),
            LocalDateTime.of(2026, 8, 15, 11, 0),
            null,
            null,
            null,
            null,
            null,
            null,
            null);

    ReservationResponse result = service.createReservation(1L, request, "trace-1");

    assertThat(result.folio()).startsWith("RES-");
    verify(reservationRepository).save(any(Reservation.class));
    verify(notificationService, org.mockito.Mockito.times(2))
        .create(any(NotificationCommand.class), eq("trace-1"));
  }

  @Test
  void createReservation_invalidServiceCombination_throwsBusinessException() {
    when(appUserRepository.findById(1L)).thenReturn(Optional.of(user(1L)));
    when(appUserRepository.findById(2L)).thenReturn(Optional.of(user(2L)));

    ReservationCreateRequest request =
        new ReservationCreateRequest(
            2L,
            10L,
            5L,
            "LOCAL",
            LocalDateTime.of(2026, 8, 15, 10, 0),
            LocalDateTime.of(2026, 8, 15, 11, 0),
            null,
            null,
            null,
            null,
            null,
            null,
            null);

    assertThatThrownBy(() -> service.createReservation(1L, request, "trace-1"))
        .isInstanceOf(BusinessException.class);

    verify(reservationRepository, never()).save(any(Reservation.class));
  }

  @Test
  void createReservation_therapistNotFound_throwsNotFound() {
    when(appUserRepository.findById(1L)).thenReturn(Optional.of(user(1L)));
    when(appUserRepository.findById(2L)).thenReturn(Optional.empty());

    ReservationCreateRequest request =
        new ReservationCreateRequest(
            2L,
            10L,
            null,
            "LOCAL",
            LocalDateTime.of(2026, 8, 15, 10, 0),
            LocalDateTime.of(2026, 8, 15, 11, 0),
            null,
            null,
            null,
            null,
            null,
            null,
            null);

    assertThatThrownBy(() -> service.createReservation(1L, request, "trace-1"))
        .isInstanceOf(ResourceNotFoundException.class);
  }

  @Test
  void listForCustomer_returnsReservations() {
    Reservation reservation = new Reservation();
    reservation.setReservationId(1L);
    Pageable pageable = PageRequest.of(0, 20);
    when(reservationRepository.findByCustomerUserUserId(1L, pageable))
        .thenReturn(new PageImpl<>(List.of(reservation), pageable, 1));
    when(reservationMapper.toResponse(reservation))
        .thenReturn(
            ReservationResponse.builder().reservationId(1L).folio("RES-20260811093000").build());

    Page<ReservationResponse> result = service.listForCustomer(1L, pageable);

    assertThat(result.getContent()).hasSize(1);
    assertThat(result.getContent().get(0).reservationId()).isEqualTo(1L);
  }

  @Test
  void listForCustomer_noReservations_returnsEmptyPage() {
    Pageable pageable = PageRequest.of(0, 20);
    when(reservationRepository.findByCustomerUserUserId(1L, pageable)).thenReturn(Page.empty());

    Page<ReservationResponse> result = service.listForCustomer(1L, pageable);

    assertThat(result).isEmpty();
  }

  @Test
  void updateStatus_approved_setsApprovedAt() {
    Reservation reservation = new Reservation();
    reservation.setReservationId(1L);
    reservation.setCustomerUser(user(1L));
    reservation.setTherapistUser(user(2L));

    ReservationStatusCatalog approved = new ReservationStatusCatalog();
    approved.setCode("APPROVED");

    when(reservationRepository.findById(1L)).thenReturn(Optional.of(reservation));
    when(reservationStatusCatalogRepository.findByCode("APPROVED"))
        .thenReturn(Optional.of(approved));
    when(reservationRepository.save(any(Reservation.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    when(reservationMapper.toResponse(any(Reservation.class)))
        .thenReturn(
            ReservationResponse.builder().reservationId(1L).folio("RES-20260811093000").build());

    ReservationStatusChangeRequest statusRequest =
        new ReservationStatusChangeRequest("APPROVED", "ok");

    ReservationResponse result = service.updateStatus(1L, 2L, statusRequest, "trace-1");

    assertThat(result).isNotNull();
    assertThat(reservation.getApprovedAtLocal()).isNotNull();
    verify(notificationService).create(any(NotificationCommand.class), eq("trace-1"));
  }

  @Test
  void updateStatus_reservationNotFound_throwsNotFound() {
    when(reservationRepository.findById(99L)).thenReturn(Optional.empty());

    ReservationStatusChangeRequest statusRequest =
        new ReservationStatusChangeRequest("APPROVED", "ok");

    assertThatThrownBy(() -> service.updateStatus(99L, 1L, statusRequest, "trace-1"))
        .isInstanceOf(ResourceNotFoundException.class);
  }

  private AppUser user(Long id) {
    AppUser user = new AppUser();
    user.setUserId(id);
    return user;
  }
}
