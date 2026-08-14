package com.massagereservation.backend.controller;

import com.massagereservation.backend.dto.common.ApiResponse;
import com.massagereservation.backend.dto.request.TherapistAvailabilityRequest;
import com.massagereservation.backend.dto.response.TherapistAvailabilityResponse;
import com.massagereservation.backend.service.TherapistAvailabilityService;
import com.massagereservation.backend.util.GenericMessageCode;
import com.massagereservation.backend.util.SecurityUtils;
import com.massagereservation.backend.util.TraceIdUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/therapists/availability")
@RequiredArgsConstructor
public class TherapistAvailabilityController {

  private final TherapistAvailabilityService therapistAvailabilityService;

  @PostMapping
  @PreAuthorize("hasAuthority('THERAPIST_AVAILABILITY.MANAGE') or hasAuthority('ADMIN.MANAGE_ALL')")
  public ApiResponse<TherapistAvailabilityResponse> create(
      @Valid @RequestBody TherapistAvailabilityRequest request, HttpServletRequest httpRequest) {
    String traceId = TraceIdUtils.getOrCreate(httpRequest);
    return ApiResponse.success(
        GenericMessageCode.AVAILABILITY_CREATED,
        therapistAvailabilityService.create(request, SecurityUtils.currentUser().userId(), traceId),
        traceId);
  }

  @GetMapping("/{therapistUserId}")
  @PreAuthorize("hasAuthority('THERAPIST_AVAILABILITY.MANAGE') or hasAuthority('ADMIN.MANAGE_ALL')")
  public ApiResponse<List<TherapistAvailabilityResponse>> list(
      @PathVariable("therapistUserId") Long therapistUserId,
      @PageableDefault(size = 50) Pageable pageable,
      HttpServletRequest httpRequest,
      HttpServletResponse httpResponse) {
    String traceId = TraceIdUtils.getOrCreate(httpRequest);
    Page<TherapistAvailabilityResponse> page =
        therapistAvailabilityService.listByTherapist(therapistUserId, pageable);
    httpResponse.setHeader("X-Page-Number", String.valueOf(page.getNumber()));
    httpResponse.setHeader("X-Page-Size", String.valueOf(page.getSize()));
    httpResponse.setHeader("X-Total-Elements", String.valueOf(page.getTotalElements()));
    httpResponse.setHeader("X-Total-Pages", String.valueOf(page.getTotalPages()));
    return ApiResponse.success(
        GenericMessageCode.AVAILABILITIES_CONSULTED, page.getContent(), traceId);
  }

  @PutMapping("/{availabilityId}")
  @PreAuthorize("hasAuthority('THERAPIST_AVAILABILITY.MANAGE') or hasAuthority('ADMIN.MANAGE_ALL')")
  public ApiResponse<TherapistAvailabilityResponse> update(
      @PathVariable("availabilityId") Long availabilityId,
      @Valid @RequestBody TherapistAvailabilityRequest request,
      HttpServletRequest httpRequest) {
    String traceId = TraceIdUtils.getOrCreate(httpRequest);
    return ApiResponse.success(
        GenericMessageCode.AVAILABILITY_UPDATED,
        therapistAvailabilityService.update(
            availabilityId, request, SecurityUtils.currentUser().userId(), traceId),
        traceId);
  }
}
