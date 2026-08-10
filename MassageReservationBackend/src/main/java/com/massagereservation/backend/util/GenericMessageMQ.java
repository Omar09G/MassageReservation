package com.massagereservation.backend.util;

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
}
