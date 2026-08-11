package com.massagereservation.backend.controller;

import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.massagereservation.backend.dto.common.ApiResponse;
import com.massagereservation.backend.dto.response.AuditEventResponse;
import com.massagereservation.backend.entity.AuditEvent;
import com.massagereservation.backend.repository.AuditEventRepository;
import com.massagereservation.backend.util.TraceIdUtils;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/audit")
@RequiredArgsConstructor
public class AuditController {

  private final AuditEventRepository auditEventRepository;

  @GetMapping
  @PreAuthorize("hasAuthority('AUDIT.VIEW_ALL') or hasAuthority('ADMIN.MANAGE_ALL')")
  public ApiResponse<List<AuditEventResponse>> list(
      @RequestParam(name = "page", defaultValue = "0") int page,
      @RequestParam(name = "size", defaultValue = "100") int size,
      HttpServletRequest httpRequest) {
    String traceId = TraceIdUtils.getOrCreate(httpRequest);
    int safeSize = Math.min(Math.max(size, 1), 500);
    List<AuditEventResponse> events =
        auditEventRepository
            .findAll(
                PageRequest.of(
                    Math.max(page, 0),
                    safeSize,
                    Sort.by(Sort.Order.desc("createdAtLocal"), Sort.Order.desc("auditEventId"))))
            .getContent()
            .stream()
            .map(AuditController::toResponse)
            .toList();
    return ApiResponse.success("Audit events consulted", events, traceId);
  }

  private static AuditEventResponse toResponse(AuditEvent event) {
    return AuditEventResponse.builder()
        .auditEventId(event.getAuditEventId())
        .actorUserId(event.getActorUserId())
        .actorRoleId(event.getActorRoleId())
        .customerUserId(event.getCustomerUserId())
        .therapistUserId(event.getTherapistUserId())
        .reservationId(event.getReservationId())
        .entityTable(event.getEntityTable())
        .entityId(event.getEntityId())
        .actionCode(event.getActionCode())
        .eventDescription(event.getEventDescription())
        .oldValuesJson(event.getOldValuesJson())
        .newValuesJson(event.getNewValuesJson())
        .ipAddress(event.getIpAddress())
        .adminOnly(event.getAdminOnly())
        .createdAtLocal(event.getCreatedAtLocal())
        .build();
  }
}
