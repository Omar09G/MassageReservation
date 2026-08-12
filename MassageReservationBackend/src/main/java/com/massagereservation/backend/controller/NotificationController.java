package com.massagereservation.backend.controller;

import com.massagereservation.backend.dto.common.ApiResponse;
import com.massagereservation.backend.dto.response.NotificationResponse;
import com.massagereservation.backend.service.NotificationService;
import com.massagereservation.backend.util.GenericMessageCode;
import com.massagereservation.backend.util.SecurityUtils;
import com.massagereservation.backend.util.TraceIdUtils;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class NotificationController {

  private final NotificationService notificationService;

  @GetMapping("/me")
  @PreAuthorize("hasAuthority('NOTIFICATIONS.VIEW_OWN')")
  public ApiResponse<List<NotificationResponse>> myNotifications(HttpServletRequest httpRequest) {
    String traceId = TraceIdUtils.getOrCreate(httpRequest);
    return ApiResponse.success(
        GenericMessageCode.NOTIFICATIONS_CONSULTED,
        notificationService.listForRecipient(SecurityUtils.currentUser().userId()),
        traceId);
  }

  @PutMapping("/{notificationId}/read")
  @PreAuthorize("hasAuthority('NOTIFICATIONS.VIEW_OWN')")
  public ApiResponse<NotificationResponse> markAsRead(
      @PathVariable("notificationId") Long notificationId, HttpServletRequest httpRequest) {
    String traceId = TraceIdUtils.getOrCreate(httpRequest);
    return ApiResponse.success(
        GenericMessageCode.NOTIFICATION_MARKED_READ,
        notificationService.markAsRead(
            notificationId, SecurityUtils.currentUser().userId(), traceId),
        traceId);
  }
}
