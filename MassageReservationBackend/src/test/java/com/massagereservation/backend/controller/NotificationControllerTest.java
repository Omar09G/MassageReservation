package com.massagereservation.backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.massagereservation.backend.controller.support.ControllerSliceTestSupport;
import com.massagereservation.backend.controller.support.MethodSecurityTestConfig;
import com.massagereservation.backend.controller.support.WithAuthenticatedUser;
import com.massagereservation.backend.dto.response.NotificationResponse;
import com.massagereservation.backend.security.filter.JwtAuthenticationFilter;
import com.massagereservation.backend.service.NotificationService;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(
    controllers = NotificationController.class,
    excludeFilters =
        @ComponentScan.Filter(
            type = FilterType.ASSIGNABLE_TYPE,
            classes = JwtAuthenticationFilter.class))
@Import(MethodSecurityTestConfig.class)
class NotificationControllerTest extends ControllerSliceTestSupport {

  @Autowired private MockMvc mockMvc;

  @MockBean private NotificationService notificationService;

  private NotificationResponse notification() {
    return NotificationResponse.builder()
        .notificationId(7L)
        .recipientUserId(1L)
        .channelCode("EMAIL")
        .statusCode("PENDING")
        .type("RESERVATION.CREATED")
        .title("New reservation")
        .message("You have a new reservation")
        .createdAtLocal(LocalDateTime.of(2026, 1, 1, 10, 0))
        .build();
  }

  @Test
  @WithAuthenticatedUser(
      userId = 1,
      authorities = {"NOTIFICATIONS.VIEW_OWN"},
      permissions = {"NOTIFICATIONS.VIEW_OWN"})
  void myNotificationsReturnsList() throws Exception {
    when(notificationService.listForRecipient(1L)).thenReturn(List.of(notification()));

    mockMvc
        .perform(get("/api/v1/notifications/me"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.message").value("Notifications consulted"))
        .andExpect(jsonPath("$.data[0].notificationId").value(7))
        .andExpect(jsonPath("$.data[0].channelCode").value("EMAIL"))
        .andExpect(jsonPath("$.data[0].statusCode").value("PENDING"))
        .andExpect(jsonPath("$.traceId").isNotEmpty());
  }

  @Test
  @WithAuthenticatedUser(
      userId = 1,
      authorities = {"NOTIFICATIONS.VIEW_OWN"},
      permissions = {"NOTIFICATIONS.VIEW_OWN"})
  void markAsReadReturnsUpdatedNotification() throws Exception {
    when(notificationService.markAsRead(any(Long.class), any(Long.class), anyString()))
        .thenReturn(notification());

    mockMvc
        .perform(
            put("/api/v1/notifications/7/read").with(SecurityMockMvcRequestPostProcessors.csrf()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.message").value("Notification marked as read"))
        .andExpect(jsonPath("$.data.notificationId").value(7));
  }

  @Test
  @WithAuthenticatedUser
  void myNotificationsWithoutAuthorityReturnsForbidden() throws Exception {
    mockMvc.perform(get("/api/v1/notifications/me")).andExpect(status().isForbidden());
  }
}
