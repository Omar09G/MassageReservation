package com.massagereservation.backend.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.massagereservation.backend.dto.request.TherapistAvailabilityRequest;
import com.massagereservation.backend.dto.response.TherapistAvailabilityResponse;
import com.massagereservation.backend.entity.DayOfWeekCatalog;
import com.massagereservation.backend.entity.ServiceLocationTypeCatalog;
import com.massagereservation.backend.entity.TherapistAvailability;
import com.massagereservation.backend.exception.BusinessException;
import com.massagereservation.backend.exception.ResourceNotFoundException;
import com.massagereservation.backend.mapper.TherapistAvailabilityMapper;
import com.massagereservation.backend.repository.DayOfWeekCatalogRepository;
import com.massagereservation.backend.repository.ServiceLocationTypeCatalogRepository;
import com.massagereservation.backend.repository.TherapistAvailabilityRepository;
import java.time.LocalDate;
import java.time.LocalTime;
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
class TherapistAvailabilityServiceImplTest {

  @Mock private TherapistAvailabilityRepository therapistAvailabilityRepository;
  @Mock private DayOfWeekCatalogRepository dayOfWeekCatalogRepository;
  @Mock private ServiceLocationTypeCatalogRepository serviceLocationTypeCatalogRepository;
  @Mock private TherapistAvailabilityMapper therapistAvailabilityMapper;
  @Mock private AuditService auditService;

  @InjectMocks private TherapistAvailabilityServiceImpl service;

  @Test
  void create_validRequest_persistsAndAudits() {
    TherapistAvailability saved = new TherapistAvailability();
    saved.setTherapistAvailabilityId(5L);

    when(dayOfWeekCatalogRepository.findById(1L)).thenReturn(Optional.of(dayOfWeek()));
    when(serviceLocationTypeCatalogRepository.findByCode("LOCAL"))
        .thenReturn(Optional.of(location("LOCAL")));
    when(therapistAvailabilityRepository.save(any(TherapistAvailability.class))).thenReturn(saved);
    when(therapistAvailabilityMapper.toResponse(any(TherapistAvailability.class)))
        .thenReturn(TherapistAvailabilityResponse.builder().therapistAvailabilityId(5L).build());

    TherapistAvailabilityResponse result =
        service.create(request(LocalTime.of(9, 0), LocalTime.of(17, 0), "LOCAL"), 10L, "trace");

    assertThat(result.therapistAvailabilityId()).isEqualTo(5L);
    verify(auditService)
        .log(
            org.mockito.ArgumentMatchers.eq(10L),
            org.mockito.ArgumentMatchers.isNull(),
            org.mockito.ArgumentMatchers.isNull(),
            org.mockito.ArgumentMatchers.eq(7L),
            org.mockito.ArgumentMatchers.isNull(),
            org.mockito.ArgumentMatchers.eq("therapist_availability"),
            org.mockito.ArgumentMatchers.eq(5L),
            org.mockito.ArgumentMatchers.eq("THERAPIST_AVAILABILITY.CREATE"),
            any(),
            org.mockito.ArgumentMatchers.isNull(),
            org.mockito.ArgumentMatchers.eq(5L));
  }

  @Test
  void create_invalidTimeRange_throwsBusinessException() {
    assertThatThrownBy(
            () ->
                service.create(
                    request(LocalTime.of(17, 0), LocalTime.of(9, 0), "LOCAL"), 10L, "trace"))
        .isInstanceOf(BusinessException.class)
        .hasMessageContaining("hora inicial");

    verify(therapistAvailabilityRepository, never()).save(any());
  }

  @Test
  void create_dayOfWeekNotFound_throwsNotFound() {
    when(dayOfWeekCatalogRepository.findById(1L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.create(request(9, 17, "LOCAL"), 10L, "trace"))
        .isInstanceOf(ResourceNotFoundException.class);

    verify(therapistAvailabilityRepository, never()).save(any());
  }

  @Test
  void create_locationNotFound_throwsNotFound() {
    when(dayOfWeekCatalogRepository.findById(1L)).thenReturn(Optional.of(dayOfWeek()));
    when(serviceLocationTypeCatalogRepository.findByCode("HOME")).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.create(request(9, 17, "HOME"), 10L, "trace"))
        .isInstanceOf(ResourceNotFoundException.class);

    verify(therapistAvailabilityRepository, never()).save(any());
  }

  @Test
  void create_nullActiveDefaultsToTrue() {
    TherapistAvailability saved = new TherapistAvailability();
    saved.setTherapistAvailabilityId(6L);

    when(dayOfWeekCatalogRepository.findById(1L)).thenReturn(Optional.of(dayOfWeek()));
    when(serviceLocationTypeCatalogRepository.findByCode("LOCAL"))
        .thenReturn(Optional.of(location("LOCAL")));
    when(therapistAvailabilityRepository.save(any(TherapistAvailability.class))).thenReturn(saved);
    when(therapistAvailabilityMapper.toResponse(any(TherapistAvailability.class)))
        .thenReturn(TherapistAvailabilityResponse.builder().therapistAvailabilityId(6L).build());

    TherapistAvailabilityRequest request =
        new TherapistAvailabilityRequest(
            7L, 1L, LocalTime.of(9, 0), LocalTime.of(17, 0), null, null, "LOCAL", null);

    service.create(request, 10L, "trace");

    var captor = org.mockito.ArgumentCaptor.forClass(TherapistAvailability.class);
    verify(therapistAvailabilityRepository).save(captor.capture());
    assertThat(captor.getValue().getActive()).isTrue();
    assertThat(captor.getValue().getCreatedByUserId()).isEqualTo(10L);
    assertThat(captor.getValue().getUpdatedByUserId()).isEqualTo(10L);
  }

  @Test
  void listByTherapist_mapsPage() {
    TherapistAvailability availability = new TherapistAvailability();
    availability.setTherapistAvailabilityId(2L);
    Pageable pageable = PageRequest.of(0, 10);
    when(therapistAvailabilityRepository.findByTherapistUserId(7L, pageable))
        .thenReturn(new PageImpl<>(List.of(availability), pageable, 1));
    when(therapistAvailabilityMapper.toResponse(any(TherapistAvailability.class)))
        .thenReturn(TherapistAvailabilityResponse.builder().therapistAvailabilityId(2L).build());

    Page<TherapistAvailabilityResponse> result = service.listByTherapist(7L, pageable);

    assertThat(result.getContent()).hasSize(1);
    assertThat(result.getContent().get(0).therapistAvailabilityId()).isEqualTo(2L);
  }

  @Test
  void update_validRequest_updatesAndAudits() {
    TherapistAvailability existing = new TherapistAvailability();
    existing.setTherapistAvailabilityId(5L);
    TherapistAvailability saved = new TherapistAvailability();
    saved.setTherapistAvailabilityId(5L);

    when(therapistAvailabilityRepository.findById(5L)).thenReturn(Optional.of(existing));
    when(dayOfWeekCatalogRepository.findById(1L)).thenReturn(Optional.of(dayOfWeek()));
    when(serviceLocationTypeCatalogRepository.findByCode("LOCAL"))
        .thenReturn(Optional.of(location("LOCAL")));
    when(therapistAvailabilityRepository.save(any(TherapistAvailability.class))).thenReturn(saved);
    when(therapistAvailabilityMapper.toResponse(any(TherapistAvailability.class)))
        .thenReturn(TherapistAvailabilityResponse.builder().therapistAvailabilityId(5L).build());

    TherapistAvailabilityResponse result =
        service.update(5L, request(9, 17, "LOCAL"), 10L, "trace");

    assertThat(result).isNotNull();
    verify(auditService)
        .log(
            org.mockito.ArgumentMatchers.eq(10L),
            org.mockito.ArgumentMatchers.isNull(),
            org.mockito.ArgumentMatchers.isNull(),
            org.mockito.ArgumentMatchers.eq(7L),
            org.mockito.ArgumentMatchers.isNull(),
            org.mockito.ArgumentMatchers.eq("therapist_availability"),
            org.mockito.ArgumentMatchers.eq(5L),
            org.mockito.ArgumentMatchers.eq("THERAPIST_AVAILABILITY.UPDATE"),
            any(),
            org.mockito.ArgumentMatchers.isNull(),
            org.mockito.ArgumentMatchers.eq(5L));
  }

  @Test
  void update_notFound_throwsNotFound() {
    when(therapistAvailabilityRepository.findById(99L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.update(99L, request(9, 17, "LOCAL"), 10L, "trace"))
        .isInstanceOf(ResourceNotFoundException.class);
  }

  @Test
  void update_invalidTimeRange_throwsBusinessException() {
    assertThatThrownBy(() -> service.update(5L, request(17, 9, "LOCAL"), 10L, "trace"))
        .isInstanceOf(BusinessException.class);

    verify(therapistAvailabilityRepository, never()).save(any());
  }

  private TherapistAvailabilityRequest request(int startHour, int endHour, String locationCode) {
    return new TherapistAvailabilityRequest(
        7L,
        1L,
        LocalTime.of(startHour, 0),
        LocalTime.of(endHour, 0),
        LocalDate.now(),
        null,
        locationCode,
        true);
  }

  private TherapistAvailabilityRequest request(
      LocalTime start, LocalTime end, String locationCode) {
    return new TherapistAvailabilityRequest(
        7L, 1L, start, end, LocalDate.now(), null, locationCode, true);
  }

  private DayOfWeekCatalog dayOfWeek() {
    DayOfWeekCatalog day = new DayOfWeekCatalog();
    day.setDayOfWeekId(1L);
    day.setCode("MONDAY");
    return day;
  }

  private ServiceLocationTypeCatalog location(String code) {
    ServiceLocationTypeCatalog location = new ServiceLocationTypeCatalog();
    location.setCode(code);
    return location;
  }
}
