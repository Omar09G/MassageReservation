package com.massagereservation.backend.dto.notification;

/**
 * Comando interno para crear una notificacion. Se persiste primero (outbox) y despues se publica
 * por RabbitMQ, garantizando que ninguna notificacion se pierda si el broker no esta disponible en
 * el momento del evento de negocio.
 */
public record NotificationCommand(
    Long senderUserId,
    Long recipientUserId,
    Long customerUserId,
    Long therapistUserId,
    Long reservationId,
    String channelCode,
    String type,
    String title,
    String message,
    String payloadJson) {}
