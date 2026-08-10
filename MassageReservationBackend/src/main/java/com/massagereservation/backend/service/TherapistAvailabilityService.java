package com.massagereservation.backend.service;

import com.massagereservation.backend.dto.request.TherapistAvailabilityRequest;
import com.massagereservation.backend.dto.response.TherapistAvailabilityResponse;
import java.util.List;

public interface TherapistAvailabilityService {

  TherapistAvailabilityResponse create(
      TherapistAvailabilityRequest request, Long actorUserId, String traceId);

  List<TherapistAvailabilityResponse> listByTherapist(Long therapistUserId);

  TherapistAvailabilityResponse update(
      Long availabilityId, TherapistAvailabilityRequest request, Long actorUserId, String traceId);
}
