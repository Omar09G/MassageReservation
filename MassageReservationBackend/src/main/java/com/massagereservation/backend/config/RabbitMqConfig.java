package com.massagereservation.backend.config;

import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMqConfig {

    @Bean
    DirectExchange notificationExchange() {
        return new DirectExchange("massage.notifications.exchange", true, false);
    }

    @Bean
    Queue emailNotificationQueue() {
        return new Queue("massage.notifications.email", true);
    }

    @Bean
    Queue smsNotificationQueue() {
        return new Queue("massage.notifications.sms", true);
    }

    @Bean
    Queue whatsappNotificationQueue() {
        return new Queue("massage.notifications.whatsapp", true);
    }

    @Bean
    Queue inAppNotificationQueue() {
        return new Queue("massage.notifications.inapp", true);
    }
}
