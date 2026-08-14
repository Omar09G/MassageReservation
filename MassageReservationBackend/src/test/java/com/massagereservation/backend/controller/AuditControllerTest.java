package com.massagereservation.backend.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.massagereservation.backend.controller.support.ControllerSliceTestSupport;
import com.massagereservation.backend.controller.support.MethodSecurityTestConfig;
import com.massagereservation.backend.controller.support.WithAuthenticatedUser;
import com.massagereservation.backend.dto.response.AuditEventResponse;
import com.massagereservation.backend.security.filter.JwtAuthenticationFilter;
import com.massagereservation.backend.service.impl.AuditService;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(
    controllers = AuditController.class,
    excludeFilters =
        @ComponentScan.Filter(
            type = FilterType.ASSIGNABLE_TYPE,
            classes = JwtAuthenticationFilter.class))
@Import(MethodSecurityTestConfig.class)
class AuditControllerTest extends ControllerSliceTestSupport {

  @Autowired private MockMvc mockMvc;

  @MockBean private AuditService auditService;

  @Test
  @WithAuthenticatedUser(
      authorities = {"AUDIT.VIEW_ALL"},
      permissions = {"AUDIT.VIEW_ALL"})
  void listReturnsPageHeadersAndContent() throws Exception {
    AuditEventResponse event =
        AuditEventResponse.builder()
            .auditEventId(10L)
            .actorUserId(5L)
            .entityTable("reservation")
            .entityId(42L)
            .actionCode("CREATE")
            .eventDescription("Reservation created")
            .adminOnly(true)
            .createdAtLocal(LocalDateTime.of(2026, 1, 1, 10, 0))
            .build();
    Page<AuditEventResponse> page = new PageImpl<>(List.of(event), PageRequest.of(0, 100), 1);
    when(auditService.list(0, 100)).thenReturn(page);

    mockMvc
        .perform(get("/api/v1/audit").param("page", "0").param("size", "100"))
        .andExpect(status().isOk())
        .andExpect(header().string("X-Page-Number", "0"))
        .andExpect(header().string("X-Page-Size", "100"))
        .andExpect(header().string("X-Total-Elements", "1"))
        .andExpect(header().string("X-Total-Pages", "1"))
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.message").value("Audit events consulted"))
        .andExpect(jsonPath("$.data[0].auditEventId").value(10))
        .andExpect(jsonPath("$.data[0].actionCode").value("CREATE"))
        .andExpect(jsonPath("$.data[0].entityTable").value("reservation"))
        .andExpect(jsonPath("$.data[0].adminOnly").value(true))
        .andExpect(jsonPath("$.traceId").isNotEmpty());
  }

  @Test
  @WithAuthenticatedUser(
      authorities = {"ADMIN.MANAGE_ALL"},
      permissions = {"ADMIN.MANAGE_ALL"})
  void listWithAdminAuthorityReturnsOk() throws Exception {
    when(auditService.list(0, 10)).thenReturn(new PageImpl<>(List.of()));

    mockMvc
        .perform(get("/api/v1/audit").param("page", "0").param("size", "10"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data").isEmpty());
  }

  @Test
  @WithAuthenticatedUser
  void listWithoutAuthorityReturnsForbidden() throws Exception {
    mockMvc.perform(get("/api/v1/audit")).andExpect(status().isForbidden());
  }
}
