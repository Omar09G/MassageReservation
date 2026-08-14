package com.massagereservation.backend.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.massagereservation.backend.dto.response.AuditEventResponse;
import com.massagereservation.backend.entity.AuditEvent;
import com.massagereservation.backend.repository.AuditEventRepository;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuditService {

  private final AuditEventRepository auditEventRepository;
  private final ObjectMapper objectMapper;

  public void log(
      Long actorUserId,
      Long actorRoleId,
      Long customerUserId,
      Long therapistUserId,
      Long reservationId,
      String entityTable,
      Long entityId,
      String actionCode,
      String description,
      Object oldValues,
      Object newValues) {
    AuditEvent event = new AuditEvent();
    event.setActorUserId(actorUserId);
    event.setActorRoleId(actorRoleId);
    event.setCustomerUserId(customerUserId);
    event.setTherapistUserId(therapistUserId);
    event.setReservationId(reservationId);
    event.setEntityTable(entityTable);
    event.setEntityId(entityId);
    event.setActionCode(actionCode);
    event.setEventDescription(description);
    event.setOldValuesJson(writeJson(oldValues));
    event.setNewValuesJson(writeJson(newValues));
    event.setAdminOnly(true);
    event.setCreatedAtLocal(LocalDateTime.now());
    auditEventRepository.save(event);
  }

  public Page<AuditEventResponse> list(int page, int size) {
    int safePage = Math.max(page, 0);
    int safeSize = Math.min(Math.max(size, 1), 500);
    PageRequest pageRequest =
        PageRequest.of(
            safePage,
            safeSize,
            Sort.by(Sort.Order.desc("createdAtLocal"), Sort.Order.desc("auditEventId")));
    return auditEventRepository.findAll(pageRequest).map(AuditService::toResponse);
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

  private String writeJson(Object values) {
    if (values == null) {
      return null;
    }
    try {
      return objectMapper.writeValueAsString(values);
    } catch (JsonProcessingException ex) {
      return null;
    }
  }
}
