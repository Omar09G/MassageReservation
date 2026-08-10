package com.massagereservation.backend.config;

import com.massagereservation.backend.util.GenericMessageMQ;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMqConfig {

  @Bean
  DirectExchange notificationExchange() {
    return new DirectExchange(GenericMessageMQ.NOTIFICATIONS_EXCHANGE, true, false);
  }

  @Bean
  Queue emailNotificationQueue() {
    return new Queue(GenericMessageMQ.NOTIFICATIONS_EMAIL, true);
  }

  @Bean
  Queue smsNotificationQueue() {
    return new Queue(GenericMessageMQ.NOTIFICATIONS_SMS, true);
  }

  @Bean
  Queue whatsappNotificationQueue() {
    return new Queue(GenericMessageMQ.NOTIFICATIONS_WHATSAPP, true);
  }

  @Bean
  Queue inAppNotificationQueue() {
    return new Queue(GenericMessageMQ.NOTIFICATIONS_IN_APP, true);
  }
}
