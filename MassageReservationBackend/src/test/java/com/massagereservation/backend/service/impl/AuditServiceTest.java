package com.massagereservation.backend.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.massagereservation.backend.dto.response.AuditEventResponse;
import com.massagereservation.backend.entity.AuditEvent;
import com.massagereservation.backend.repository.AuditEventRepository;
import java.time.LocalDateTime;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

@ExtendWith(MockitoExtension.class)
class AuditServiceTest {

  @Mock private AuditEventRepository auditEventRepository;

  private AuditService service;

  @BeforeEach
  void setUp() {
    service = new AuditService(auditEventRepository, new ObjectMapper());
  }

  @Test
  void log_serializesValuesAndPersists() {
    Map<String, String> oldValues = Map.of("active", "true");
    Map<String, String> newValues = Map.of("active", "false");

    service.log(1L, 2L, 3L, 4L, 5L, "app_user", 7L, "USER.UPDATE", "updated", oldValues, newValues);

    ArgumentCaptor<AuditEvent> captor = ArgumentCaptor.forClass(AuditEvent.class);
    verify(auditEventRepository).save(captor.capture());

    AuditEvent saved = captor.getValue();
    assertThat(saved.getActorUserId()).isEqualTo(1L);
    assertThat(saved.getActorRoleId()).isEqualTo(2L);
    assertThat(saved.getCustomerUserId()).isEqualTo(3L);
    assertThat(saved.getTherapistUserId()).isEqualTo(4L);
    assertThat(saved.getReservationId()).isEqualTo(5L);
    assertThat(saved.getEntityTable()).isEqualTo("app_user");
    assertThat(saved.getEntityId()).isEqualTo(7L);
    assertThat(saved.getActionCode()).isEqualTo("USER.UPDATE");
    assertThat(saved.getEventDescription()).isEqualTo("updated");
    assertThat(saved.getOldValuesJson()).contains("active");
    assertThat(saved.getNewValuesJson()).contains("false");
    assertThat(saved.getAdminOnly()).isTrue();
    assertThat(saved.getCreatedAtLocal()).isNotNull();
  }

  @Test
  void log_nullValuesLeavesJsonNull() {
    service.log(1L, null, null, null, null, "app_user", 7L, "CREATE", "desc", null, null);

    ArgumentCaptor<AuditEvent> captor = ArgumentCaptor.forClass(AuditEvent.class);
    verify(auditEventRepository).save(captor.capture());

    assertThat(captor.getValue().getOldValuesJson()).isNull();
    assertThat(captor.getValue().getNewValuesJson()).isNull();
  }

  @Test
  void log_nonSerializableValuesReturnsNullJson() {
    Object cyclic =
        new Object() {
          @SuppressWarnings("unused")
          private final Object self = this;
        };

    service.log(1L, null, null, null, null, "app_user", 7L, "CREATE", "desc", cyclic, cyclic);

    ArgumentCaptor<AuditEvent> captor = ArgumentCaptor.forClass(AuditEvent.class);
    verify(auditEventRepository).save(captor.capture());

    assertThat(captor.getValue().getOldValuesJson()).isNull();
    assertThat(captor.getValue().getNewValuesJson()).isNull();
  }

  @Test
  void list_mapsPageWithDefaultSorting() {
    AuditEvent event = new AuditEvent();
    event.setAuditEventId(11L);
    event.setActorUserId(1L);
    event.setActionCode("USER.CREATE");
    event.setEventDescription("Creating");
    event.setAdminOnly(true);
    event.setCreatedAtLocal(LocalDateTime.of(2026, 8, 11, 10, 0));
    Page<AuditEvent> page = new PageImpl<>(java.util.List.of(event));

    when(auditEventRepository.findAll(any(PageRequest.class))).thenReturn(page);

    Page<AuditEventResponse> result = service.list(2, 20);

    assertThat(result.getContent()).hasSize(1);
    AuditEventResponse response = result.getContent().get(0);
    assertThat(response.auditEventId()).isEqualTo(11L);
    assertThat(response.actorUserId()).isEqualTo(1L);
    assertThat(response.actionCode()).isEqualTo("USER.CREATE");

    ArgumentCaptor<PageRequest> captor = ArgumentCaptor.forClass(PageRequest.class);
    verify(auditEventRepository).findAll(captor.capture());
    PageRequest pageRequest = captor.getValue();
    assertThat(pageRequest.getPageNumber()).isEqualTo(2);
    assertThat(pageRequest.getPageSize()).isEqualTo(20);
    assertThat(pageRequest.getSort())
        .isEqualTo(Sort.by(Sort.Order.desc("createdAtLocal"), Sort.Order.desc("auditEventId")));
  }

  @Test
  void list_clampsPageToNonNegative() {
    when(auditEventRepository.findAll(any(PageRequest.class))).thenReturn(Page.empty());

    service.list(-5, 20);

    ArgumentCaptor<PageRequest> captor = ArgumentCaptor.forClass(PageRequest.class);
    verify(auditEventRepository).findAll(captor.capture());
    assertThat(captor.getValue().getPageNumber()).isEqualTo(0);
    assertThat(captor.getValue().getPageSize()).isEqualTo(20);
  }

  @Test
  void list_clampsSizeWithinBounds() {
    when(auditEventRepository.findAll(any(PageRequest.class))).thenReturn(Page.empty());

    service.list(1, 0);
    service.list(3, 99999);

    ArgumentCaptor<PageRequest> captor = ArgumentCaptor.forClass(PageRequest.class);
    verify(auditEventRepository, org.mockito.Mockito.times(2)).findAll(captor.capture());
    assertThat(captor.getAllValues().get(0).getPageSize()).isEqualTo(1);
    assertThat(captor.getAllValues().get(1).getPageSize()).isEqualTo(500);
  }
}
