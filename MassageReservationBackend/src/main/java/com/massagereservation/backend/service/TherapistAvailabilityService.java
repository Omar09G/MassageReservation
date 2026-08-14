package com.massagereservation.backend.service;

import com.massagereservation.backend.dto.request.TherapistAvailabilityRequest;
import com.massagereservation.backend.dto.response.TherapistAvailabilityResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface TherapistAvailabilityService {

  TherapistAvailabilityResponse create(
      TherapistAvailabilityRequest request, Long actorUserId, String traceId);

  Page<TherapistAvailabilityResponse> listByTherapist(Long therapistUserId, Pageable pageable);

  TherapistAvailabilityResponse update(
      Long availabilityId, TherapistAvailabilityRequest request, Long actorUserId, String traceId);
}
