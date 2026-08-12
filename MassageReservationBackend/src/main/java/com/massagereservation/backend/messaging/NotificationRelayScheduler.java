package com.massagereservation.backend.messaging;

import com.massagereservation.backend.dto.notification.NotificationMessage;
import com.massagereservation.backend.entity.Notification;
import com.massagereservation.backend.repository.NotificationRepository;
import com.massagereservation.backend.util.GenericMessageCode;
import com.massagereservation.backend.util.GenericMessageMQ;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Relay de grano seguro: cada cierto tiempo reintenta publicar las notificaciones que quedaron
 * PENDING (por ejemplo porque RabbitMQ estaba caido cuando la transaccion de negocio hizo commit).
 * Es el complemento del patron outbox para garantizar que ninguna notificacion se pierda.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationRelayScheduler {

  private final NotificationRepository notificationRepository;
  private final NotificationPublisher publisher;

  @Scheduled(fixedDelayString = "${app.notification.relay-delay-ms:30000}")
  @Transactional(readOnly = true)
  public void relayPendingNotifications() {
    LocalDateTime cutoff =
        LocalDateTime.now(ZoneId.of(GenericMessageCode.ZONE_ID_DEFAULT)).minusMinutes(2);
    List<Notification> pending =
        notificationRepository.findAllForRelay(
            GenericMessageMQ.NOTIFICATION_STATUS_PENDING, cutoff);
    if (pending.isEmpty()) {
      return;
    }
    log.info("Notification relay found {} PENDING notifications to republish", pending.size());
    pending.forEach(n -> publisher.publish(toMessage(n), true));
  }

  private NotificationMessage toMessage(Notification n) {
    return new NotificationMessage(
        n.getNotificationId(),
        n.getRecipientUser().getUserId(),
        n.getCustomerUser() == null ? null : n.getCustomerUser().getUserId(),
        n.getTherapistUser() == null ? null : n.getTherapistUser().getUserId(),
        n.getReservation() == null ? null : n.getReservation().getReservationId(),
        n.getChannel().getCode(),
        n.getType(),
        n.getTitle(),
        n.getMessage(),
        n.getPayloadJson(),
        n.getCreatedAtLocal());
  }
}
