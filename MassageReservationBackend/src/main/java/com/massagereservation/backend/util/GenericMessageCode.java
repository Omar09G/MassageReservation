package com.massagereservation.backend.util;

public class GenericMessageCode {
  private GenericMessageCode() {
    /* This utility class should not be instantiated */
  }

  public static final String USER_STATUS_ACTIVE = "ACTIVE";
  public static final String USER_STATUS_INACTIVE = "INACTIVE";

  public static final String CODE_PENDING_APPROVAL = "PENDING_APPROVAL";
  public static final String CODE_APPROVED = "APPROVED";
  public static final String CODE_REJECTED = "REJECTED";
  public static final String CODE_CANCELLED = "CANCELLED";
  public static final String CODE_COMPLETED = "COMPLETED";

  public static final String ROLE_ADMIN_CODE = "ROLE_ADMIN";
  public static final String ROLE_USER_CODE = "ROLE_USER";
  public static final String USER_TYPE_ADMINISTRATOR = "ADMINISTRATOR";
  public static final String USER_TYPE_CUSTOMER = "CUSTOMER";
  public static final String USER_TYPE_THERAPIST = "THERAPIST";

  public static final String ZONE_ID_DEFAULT = "America/Mexico_City";

  public static final String AUDIT_LOG_TABLA_APP_USER = "app_user";
  public static final String AUDIT_LOG_TABLA_USER_ROLE = "user_role";
  public static final String AUDIT_LOG_TABLA_CATALOG = "catalog";
  public static final String AUDIT_LOG_TABLA_RESERVATION = "reservation";
  public static final String AUDIT_LOG_TABLA_THERAPIST_AVAILABILITY = "therapist_availability";

  // Messages for UserController
  public static final String USERS_CONSULTED = "Users consulted";
  public static final String USER_CONSULTED = "User consulted";
  public static final String USER_CREATED = "User created";
  public static final String USER_UPDATED = "User updated";
  public static final String USER_ROLES_UPDATED = "User roles updated";

  // Messages for AuthController
  public static final String REGISTER_SUCCESS = "Register successful";
  public static final String LOGIN_SUCCESS = "Login successful";
  public static final String LOGOUT_SUCCESS = "Logout successful";
  public static final String REFRESH_SUCCESS = "Refresh successful";
  public static final String PASSWORD_CHANGED = "Password changed successfully";

  // Messages for CatalogController
  public static final String CATALOG_CONSULTED = "Catalog consulted";
  public static final String CATALOG_CREATED = "Catalog created";
  public static final String CATALOG_UPDATED = "Catalog updated";
  public static final String CATALOG_DELETED = "Catalog deleted";

  // Messages for ReservationController
  public static final String RESERVATION_CREATED = "Reservation created";
  public static final String RESERVATION_STATUS_UPDATED = "Reservation status updated";
  public static final String RESERVATIONS_CONSULTED = "Reservations consulted";
  public static final String ASSIGNED_RESERVATIONS_CONSULTED = "Assigned reservations consulted";

  // Messages for TherapistAvailabilityController
  public static final String AVAILABILITY_CREATED = "Availability created";
  public static final String AVAILABILITY_UPDATED = "Availability updated";
  public static final String AVAILABILITIES_CONSULTED = "Availabilities consulted";

  // Messages for AuditLogService
  public static final String AUDIT_EVENT_AUTHENTICATED = "Logged for authenticated user";

  // Messages LOG AUDIT
  public static final String CHANGE_PASSWORD = "password change";
  public static final String LOGOUT = "logout";

  public static final String RESERVATION_CREATE = "reservation create";

  public static final String WHATSAPP_NOTIFICATION_CHANNEL_CODE = "WHATSAPP";

  // Messages for NotificationService
  public static final String NOTIFICATIONS_CONSULTED = "Notifications consulted";
  public static final String NOTIFICATION_MARKED_READ = "Notification marked as read";

  // Notification types
  public static final String NOTIFICATION_TYPE_RESERVATION_CREATED = "RESERVATION.CREATED";
  public static final String NOTIFICATION_TYPE_RESERVATION_STATUS = "RESERVATION.STATUS_UPDATED";

  public static final String AUDIT_LOG_TABLA_NOTIFICATION = "notification";

  // Messages for AuditController
  public static final String AUDIT_CONSULTED = "Audit events consulted";
}
