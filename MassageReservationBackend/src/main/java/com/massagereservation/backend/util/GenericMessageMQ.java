package com.massagereservation.backend.util;

import java.util.Locale;

public class GenericMessageMQ {

  private GenericMessageMQ() {
    /* This utility class should not be instantiated */
  }

  public static final String EMAIL_NOTIFICATION = "Email notification sent successfully";
  public static final String SMS_NOTIFICATION = "SMS notification sent successfully";
  public static final String WHATSAPP_NOTIFICATION = "WhatsApp notification sent successfully";
  public static final String IN_APP_NOTIFICATION = "In-app notification sent successfully";

  public static final String NOTIFICATIONS_EXCHANGE = "massage.notifications.exchange";
  public static final String NOTIFICATIONS_ROUTING_KEY = "massage.notifications.routing.key";
  public static final String NOTIFICATIONS_EMAIL = "massage.notifications.email";
  public static final String NOTIFICATIONS_WHATSAPP = "massage.notifications.whatsapp";
  public static final String NOTIFICATIONS_IN_APP = "massage.notifications.inapp";
  public static final String NOTIFICATIONS_SMS = "massage.notifications.sms";

  // Codes de catalogo de canales de notificacion
  public static final String NOTIFICATION_CHANNEL_EMAIL = "EMAIL";
  public static final String NOTIFICATION_CHANNEL_SMS = "SMS";
  public static final String NOTIFICATION_CHANNEL_WHATSAPP = "WHATSAPP";
  public static final String NOTIFICATION_CHANNEL_IN_APP = "IN_APP";

  // Codes de catalogo de estado de notificacion
  public static final String NOTIFICATION_STATUS_PENDING = "PENDING";
  public static final String NOTIFICATION_STATUS_SENT = "SENT";
  public static final String NOTIFICATION_STATUS_READ = "READ";
  public static final String NOTIFICATION_STATUS_FAILED = "FAILED";

  public static final int RELAY_QUEUE_SIZE = 100;

  /** Resuelve el nombre de la cola correspondiente a un canal de notificacion. Fallback: in-app. */
  public static String queueForChannel(String channelCode) {
    if (channelCode == null) {
      return NOTIFICATIONS_IN_APP;
    }
    return switch (channelCode.toUpperCase(Locale.ROOT)) {
      case NOTIFICATION_CHANNEL_EMAIL -> NOTIFICATIONS_EMAIL;
      case NOTIFICATION_CHANNEL_SMS -> NOTIFICATIONS_SMS;
      case NOTIFICATION_CHANNEL_WHATSAPP -> NOTIFICATIONS_WHATSAPP;
      default -> NOTIFICATIONS_IN_APP;
    };
  }
}
