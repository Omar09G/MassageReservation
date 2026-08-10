package com.massagereservation.backend.service.impl;

import com.massagereservation.backend.dto.request.TherapistAvailabilityRequest;
import com.massagereservation.backend.dto.response.TherapistAvailabilityResponse;
import com.massagereservation.backend.entity.TherapistAvailability;
import com.massagereservation.backend.exception.BusinessException;
import com.massagereservation.backend.exception.ResourceNotFoundException;
import com.massagereservation.backend.mapper.TherapistAvailabilityMapper;
import com.massagereservation.backend.repository.DayOfWeekCatalogRepository;
import com.massagereservation.backend.repository.ServiceLocationTypeCatalogRepository;
import com.massagereservation.backend.repository.TherapistAvailabilityRepository;
import com.massagereservation.backend.service.TherapistAvailabilityService;
import com.massagereservation.backend.util.GenericMessageCode;
import com.massagereservation.backend.util.GenericMessageCodeError;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TherapistAvailabilityServiceImpl implements TherapistAvailabilityService {

  private final TherapistAvailabilityRepository therapistAvailabilityRepository;
  private final DayOfWeekCatalogRepository dayOfWeekCatalogRepository;
  private final ServiceLocationTypeCatalogRepository serviceLocationTypeCatalogRepository;
  private final TherapistAvailabilityMapper therapistAvailabilityMapper;
  private final AuditService auditService;

  @Override
  @Transactional
  public TherapistAvailabilityResponse create(
      TherapistAvailabilityRequest request, Long actorUserId, String traceId) {
    validateTimes(request);
    TherapistAvailability availability = new TherapistAvailability();
    apply(availability, request, actorUserId);
    TherapistAvailability saved = therapistAvailabilityRepository.save(availability);
    auditService.log(
        actorUserId,
        null,
        null,
        request.therapistUserId(),
        null,
        GenericMessageCode.AUDIT_LOG_TABLA_THERAPIST_AVAILABILITY,
        saved.getTherapistAvailabilityId(),
        GenericMessageCodeError.THERAPIST_AVAILABILITY_CREATE,
        GenericMessageCodeError.THERAPIST_AVAILABILITY_CREATE_MESSAGE,
        null,
        saved.getTherapistAvailabilityId());
    return therapistAvailabilityMapper.toResponse(saved);
  }

  @Override
  @Transactional(readOnly = true)
  public List<TherapistAvailabilityResponse> listByTherapist(Long therapistUserId) {

    List<TherapistAvailability> availabilities =
        therapistAvailabilityRepository.findByTherapistUserId(therapistUserId);

    if (availabilities.isEmpty()) {
      throw new ResourceNotFoundException(
          GenericMessageCodeError.THERAPIST_AVAILABILITY_NOT_FOUND + therapistUserId);
    }

    return availabilities.stream().map(therapistAvailabilityMapper::toResponse).toList();
  }

  @Override
  @Transactional
  public TherapistAvailabilityResponse update(
      Long availabilityId, TherapistAvailabilityRequest request, Long actorUserId, String traceId) {
    validateTimes(request);
    TherapistAvailability availability =
        therapistAvailabilityRepository
            .findById(Objects.requireNonNull(availabilityId))
            .orElseThrow(
                () ->
                    new ResourceNotFoundException(
                        GenericMessageCodeError.THERAPIST_AVAILABILITY_NOT_FOUND_MESSAGE));
    apply(availability, request, actorUserId);
    TherapistAvailability saved =
        therapistAvailabilityRepository.save(Objects.requireNonNull(availability));
    auditService.log(
        actorUserId,
        null,
        null,
        request.therapistUserId(),
        null,
        GenericMessageCode.AUDIT_LOG_TABLA_THERAPIST_AVAILABILITY,
        saved.getTherapistAvailabilityId(),
        GenericMessageCodeError.THERAPIST_AVAILABILITY_UPDATE,
        GenericMessageCodeError.THERAPIST_AVAILABILITY_UPDATE_MESSAGE,
        null,
        saved.getTherapistAvailabilityId());
    return therapistAvailabilityMapper.toResponse(saved);
  }

  private void apply(
      TherapistAvailability availability, TherapistAvailabilityRequest request, Long actorUserId) {
    availability.setTherapistUserId(request.therapistUserId());
    availability.setDayOfWeek(
        dayOfWeekCatalogRepository
            .findById(Objects.requireNonNull(request.dayOfWeekId()))
            .orElseThrow(
                () ->
                    new ResourceNotFoundException(GenericMessageCodeError.DAY_OF_WEEK_NOT_FOUND)));
    availability.setStartTimeLocal(request.startTimeLocal());
    availability.setEndTimeLocal(request.endTimeLocal());
    availability.setValidFrom(request.validFrom());
    availability.setValidTo(request.validTo());
    availability.setServiceLocationType(
        serviceLocationTypeCatalogRepository
            .findByCode(request.serviceLocationTypeCode())
            .orElseThrow(
                () ->
                    new ResourceNotFoundException(
                        GenericMessageCodeError.TYPE_LOCATION_NOT_FOUND)));
    availability.setActive(request.active() == null || request.active());
    if (availability.getCreatedByUserId() == null) {
      availability.setCreatedByUserId(actorUserId);
    }
    availability.setUpdatedByUserId(actorUserId);
  }

  private void validateTimes(TherapistAvailabilityRequest request) {
    if (!request.startTimeLocal().isBefore(request.endTimeLocal())) {
      throw new BusinessException(
          "INVALID_AVAILABILITY_TIME",
          "La hora inicial debe ser menor que la final",
          HttpStatus.BAD_REQUEST);
    }
  }
}
