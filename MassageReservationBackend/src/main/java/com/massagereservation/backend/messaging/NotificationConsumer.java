package com.massagereservation.backend.messaging;

import com.massagereservation.backend.dto.notification.NotificationMessage;
import com.massagereservation.backend.service.NotificationService;
import com.massagereservation.backend.util.GenericMessageMQ;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Consume las notificaciones desde la cola del canal correspondiente. En este punto es donde cada
 * canal integraria su proveedor real (email, SMS, WhatsApp, push in-app). Al confirmar la entrega
 * marca la notificacion como SENT.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationConsumer {

  private final NotificationService notificationService;

  @RabbitListener(queues = GenericMessageMQ.NOTIFICATIONS_EMAIL)
  public void onEmail(NotificationMessage message) {
    deliver("EMAIL", message);
  }

  @RabbitListener(queues = GenericMessageMQ.NOTIFICATIONS_SMS)
  public void onSms(NotificationMessage message) {
    deliver("SMS", message);
  }

  @RabbitListener(queues = GenericMessageMQ.NOTIFICATIONS_WHATSAPP)
  public void onWhatsApp(NotificationMessage message) {
    deliver("WHATSAPP", message);
  }

  @RabbitListener(queues = GenericMessageMQ.NOTIFICATIONS_IN_APP)
  public void onInApp(NotificationMessage message) {
    deliver("IN_APP", message);
  }

  private void deliver(String channel, NotificationMessage message) {
    log.info(
        "Delivering notification {} via {} to recipient {} (type {}, title '{}')",
        message.notificationId(),
        channel,
        message.recipientUserId(),
        message.type(),
        message.title());
    notificationService.markSent(message.notificationId());
  }
}
