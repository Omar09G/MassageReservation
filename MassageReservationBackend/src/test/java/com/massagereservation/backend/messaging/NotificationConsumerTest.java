package com.massagereservation.backend.messaging;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

import com.massagereservation.backend.dto.notification.NotificationMessage;
import com.massagereservation.backend.service.NotificationService;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NotificationConsumerTest {

  @Mock private NotificationService notificationService;

  @InjectMocks private NotificationConsumer consumer;

  @Test
  void onEmail_marksMessageAsSent() {
    NotificationMessage message = message(1L);

    consumer.onEmail(message);

    verify(notificationService).markSent(1L);
  }

  @Test
  void onSms_marksMessageAsSent() {
    NotificationMessage message = message(2L);

    consumer.onSms(message);

    verify(notificationService).markSent(2L);
  }

  @Test
  void onWhatsApp_marksMessageAsSent() {
    NotificationMessage message = message(3L);

    consumer.onWhatsApp(message);

    verify(notificationService).markSent(3L);
  }

  @Test
  void onInApp_marksMessageAsSent() {
    NotificationMessage message = message(4L);

    consumer.onInApp(message);

    verify(notificationService).markSent(4L);
  }

  @Test
  void onEmail_propagatesServiceError() {
    NotificationMessage message = message(1L);
    org.mockito.Mockito.doThrow(new RuntimeException("boom"))
        .when(notificationService)
        .markSent(1L);

    org.assertj.core.api.Assertions.assertThatThrownBy(() -> consumer.onEmail(message))
        .isInstanceOf(RuntimeException.class)
        .hasMessageContaining("boom");

    verify(notificationService).markSent(eq(1L));
  }

  private NotificationMessage message(Long id) {
    return new NotificationMessage(
        id,
        10L,
        null,
        null,
        null,
        "EMAIL",
        "RESERVATION.CREATED",
        "title",
        "message",
        "{}",
        LocalDateTime.of(2026, 8, 11, 10, 0));
  }
}
