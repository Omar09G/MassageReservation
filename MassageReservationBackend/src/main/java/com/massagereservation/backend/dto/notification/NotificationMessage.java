package com.massagereservation.backend.dto.notification;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Mensaje que viaja por RabbitMQ hacia la cola del canal. Inmutable y autocontenido para que el
 * consumidor no dependa de la base de datos para distribuir la notificacion.
 */
public record NotificationMessage(
    Long notificationId,
    Long recipientUserId,
    Long customerUserId,
    Long therapistUserId,
    Long reservationId,
    String channelCode,
    String type,
    String title,
    String message,
    String payloadJson,
    LocalDateTime createdAtLocal)
    implements Serializable {}
