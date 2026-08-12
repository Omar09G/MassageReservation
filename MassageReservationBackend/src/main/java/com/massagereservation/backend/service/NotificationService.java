package com.massagereservation.backend.service;

import com.massagereservation.backend.dto.notification.NotificationCommand;
import com.massagereservation.backend.dto.response.NotificationResponse;
import java.util.List;

public interface NotificationService {

  /** Persiste la notificacion con estado PENDING (outbox) y la publica tras el commit. */
  NotificationResponse create(NotificationCommand command, String traceId);

  List<NotificationResponse> listForRecipient(Long recipientUserId);

  NotificationResponse markAsRead(Long notificationId, Long recipientUserId, String traceId);

  /** Marca la notificacion como SENT (la invoca el consumidor cuando confirma la entrega). */
  void markSent(Long notificationId);
}
