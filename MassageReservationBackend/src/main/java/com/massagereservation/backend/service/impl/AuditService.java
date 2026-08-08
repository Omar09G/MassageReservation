package com.massagereservation.backend.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.massagereservation.backend.entity.AuditEvent;
import com.massagereservation.backend.repository.AuditEventRepository;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditEventRepository auditEventRepository;
    private final ObjectMapper objectMapper;

    public void log(Long actorUserId, Long actorRoleId, Long customerUserId, Long therapistUserId, Long reservationId,
        String entityTable, Long entityId, String actionCode, String description, Object oldValues, Object newValues) {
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
