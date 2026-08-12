package com.massagereservation.backend.messaging;

import com.massagereservation.backend.dto.notification.NotificationMessage;
import com.massagereservation.backend.event.NotificationCreatedEvent;
import com.massagereservation.backend.util.GenericMessageMQ;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Publica las notificaciones en la cola del canal correspondiente SOLO despues de que la
 * transaccion de negocio hizo commit. Si el broker no esta disponible en ese momento, la
 * notificacion permanece PENDING y el relay la reintenta. Es el consumidor quien marca SENT cuando
 * confirma la entrega por el canal.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationPublisher {

  private final RabbitTemplate rabbitTemplate;

  /** Escucha AFTER_COMMIT: si la publicacion falla, la notificacion queda PENDING (outbox). */
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void onNotificationCreated(NotificationCreatedEvent event) {
    publish(event.message(), false);
  }

  /** Reintenta publicar una notificacion PENDING enviada por el relay scheduler. */
  public void publish(NotificationMessage message, boolean fromRelay) {
    try {
      rabbitTemplate.convertAndSend(
          GenericMessageMQ.NOTIFICATIONS_EXCHANGE,
          GenericMessageMQ.queueForChannel(message.channelCode()),
          message);
      log.info(
          "Notification {} (channel {}) published to queue {}",
          message.notificationId(),
          message.channelCode(),
          GenericMessageMQ.queueForChannel(message.channelCode()));
    } catch (AmqpException e) {
      log.warn(
          "RabbitMQ indisponible al publicar notification {}, quedara PENDING para el relay: {}",
          message.notificationId(),
          e.getMessage());
    }
  }
}
