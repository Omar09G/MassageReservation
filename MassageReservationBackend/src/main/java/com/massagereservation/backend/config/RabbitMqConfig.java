package com.massagereservation.backend.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.massagereservation.backend.util.GenericMessageMQ;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Qualifier;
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

  // Binding directo: cada cola se enruta por el mismo nombre de cola como routing key.
  @Bean
  Binding emailBinding(
      DirectExchange exchange, @Qualifier("emailNotificationQueue") Queue emailNotificationQueue) {
    return BindingBuilder.bind(emailNotificationQueue)
        .to(exchange)
        .with(GenericMessageMQ.NOTIFICATIONS_EMAIL);
  }

  @Bean
  Binding smsBinding(
      DirectExchange exchange, @Qualifier("smsNotificationQueue") Queue smsNotificationQueue) {
    return BindingBuilder.bind(smsNotificationQueue)
        .to(exchange)
        .with(GenericMessageMQ.NOTIFICATIONS_SMS);
  }

  @Bean
  Binding whatsappBinding(
      DirectExchange exchange,
      @Qualifier("whatsappNotificationQueue") Queue whatsappNotificationQueue) {
    return BindingBuilder.bind(whatsappNotificationQueue)
        .to(exchange)
        .with(GenericMessageMQ.NOTIFICATIONS_WHATSAPP);
  }

  @Bean
  Binding inAppBinding(
      DirectExchange exchange, @Qualifier("inAppNotificationQueue") Queue inAppNotificationQueue) {
    return BindingBuilder.bind(inAppNotificationQueue)
        .to(exchange)
        .with(GenericMessageMQ.NOTIFICATIONS_IN_APP);
  }

  // Los mensajes NotificationMessage viajan como JSON para que los consumidores
  // los deserialicen de forma portable sin depender de las clases del backend.
  @Bean
  MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
    return new Jackson2JsonMessageConverter(objectMapper);
  }
}
