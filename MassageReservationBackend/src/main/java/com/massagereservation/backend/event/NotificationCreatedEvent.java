package com.massagereservation.backend.event;

import com.massagereservation.backend.dto.notification.NotificationMessage;

/**
 * Evento de dominio que se dispara despues de que la transaccion de negocio hizo commit. Un
 * listener lo consume para publicar la notificacion en la cola del canal correspondiente.
 */
public record NotificationCreatedEvent(NotificationMessage message) {}
