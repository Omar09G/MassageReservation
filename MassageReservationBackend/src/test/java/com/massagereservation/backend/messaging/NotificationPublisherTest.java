package com.massagereservation.backend.messaging;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import com.massagereservation.backend.dto.notification.NotificationMessage;
import com.massagereservation.backend.event.NotificationCreatedEvent;
import com.massagereservation.backend.util.GenericMessageMQ;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpConnectException;

@ExtendWith(MockitoExtension.class)
class NotificationPublisherTest {

  @Mock private org.springframework.amqp.rabbit.core.RabbitTemplate rabbitTemplate;

  @InjectMocks private NotificationPublisher publisher;

  @Test
  void onNotificationCreated_publishesMessageToChannelQueue() {
    NotificationMessage message = message("EMAIL");

    publisher.onNotificationCreated(new NotificationCreatedEvent(message));

    verify(rabbitTemplate)
        .convertAndSend(
            GenericMessageMQ.NOTIFICATIONS_EXCHANGE, GenericMessageMQ.NOTIFICATIONS_EMAIL, message);
  }

  @Test
  void publish_routesByChannelCode() {
    NotificationMessage email = message("EMAIL");
    NotificationMessage sms = message("SMS");
    NotificationMessage whatsapp = message("WHATSAPP");
    NotificationMessage unknown = message("UNKNOWN");

    publisher.publish(email, true);
    publisher.publish(sms, true);
    publisher.publish(whatsapp, true);
    publisher.publish(unknown, true);

    verify(rabbitTemplate)
        .convertAndSend(
            GenericMessageMQ.NOTIFICATIONS_EXCHANGE, GenericMessageMQ.NOTIFICATIONS_EMAIL, email);
    verify(rabbitTemplate)
        .convertAndSend(
            GenericMessageMQ.NOTIFICATIONS_EXCHANGE, GenericMessageMQ.NOTIFICATIONS_SMS, sms);
    verify(rabbitTemplate)
        .convertAndSend(
            GenericMessageMQ.NOTIFICATIONS_EXCHANGE,
            GenericMessageMQ.NOTIFICATIONS_WHATSAPP,
            whatsapp);
    verify(rabbitTemplate)
        .convertAndSend(
            GenericMessageMQ.NOTIFICATIONS_EXCHANGE,
            GenericMessageMQ.NOTIFICATIONS_IN_APP,
            unknown);
  }

  @Test
  void publish_brokerUnavailable_swallowsAmqpException() {
    NotificationMessage message = message("EMAIL");
    doThrow(new AmqpConnectException(new java.net.ConnectException("down")))
        .when(rabbitTemplate)
        .convertAndSend(anyString(), anyString(), any(Object.class));

    publisher.publish(message, true);

    verify(rabbitTemplate)
        .convertAndSend(
            GenericMessageMQ.NOTIFICATIONS_EXCHANGE, GenericMessageMQ.NOTIFICATIONS_EMAIL, message);
  }

  private NotificationMessage message(String channel) {
    return new NotificationMessage(
        5L,
        10L,
        null,
        null,
        null,
        channel,
        "TYPE",
        "title",
        "message",
        "{}",
        LocalDateTime.of(2026, 8, 11, 10, 0));
  }
}
