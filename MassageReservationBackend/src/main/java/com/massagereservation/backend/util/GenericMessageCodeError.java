package com.massagereservation.backend.util;

public class GenericMessageCodeError {

  private GenericMessageCodeError() {
    /* This utility class should not be instantiated */
  }

  public static final String CATALOG_FIELD_REQUIRED = "CATALOG_FIELD_REQUIRED";
  public static final String INVALID_RESERVATION_SERVICE = "INVALID_RESERVATION_SERVICE";
  public static final String EMAIL_ALREADY_EXISTS = "EMAIL_ALREADY_EXISTS";

  public static final String RESERVATION_CREATE = "RESERVATION.CREATE";
  public static final String RESERVATION_STATUS_UPDATED = "RESERVATION.STATUS_UPDATED";

  public static final String THERAPIST_AVAILABILITY_CREATE = "THERAPIST_AVAILABILITY.CREATE";
  public static final String THERAPIST_AVAILABILITY_UPDATE = "THERAPIST_AVAILABILITY.UPDATE";

  public static final String USER_CREATE = "USER.CREATE";
  public static final String USER_UPDATE = "USER.UPDATE";

  public static final String USER_ROLES_UPDATED = "USER.ROLES_UPDATED";

  // Messages Error AuthServiceImpl
  public static final String INVALID_CREDENTIALS = "Invalid credentials";
  public static final String INVALID_CREDENTIALS_PASS =
      "Invalid credentials, pass or email is incorrect";

  public static final String UNAUTHORIZED = "Unauthorized";
  public static final String REFRESH_TOKEN_EXPIRES_INVALID = "Refresh token expires invalid";
  public static final String USER_NOT_FOUND = "User not found";
  public static final String USER_NOT_ROLE_ASSIGNED = "User does not have the required role";
  public static final String USER_NOT_ACTIVE = "User is not active";

  // Messages Error CatalogServiceImpl
  public static final String CATALOG_NOT_FOUND = "Catalog not found";
  public static final String FIELD_IS_REQUIRED = "Field is required";

  // Messages Error ReservationServiceImpl
  public static final String RESERVATION_NOT_FOUND = "Reservation not found";

  public static final String RESERVATION_USER_NOT_FOUND = "User not found";
  public static final String RESERVATION_TYPE_MASSAGE_NOT_FOUND = "Massage Type not found";
  public static final String RESERVATION_NOT_FOUND_FOR_CUSTOMER =
      "No reservations were found for the customer";

  public static final String RESERVATION_STATUS_NOT_FOUND = "Reservation status not found";

  public static final String INVALID_RESERVATION_SERVICE_MASSAGE =
      "You must select a massage or a package, but not both";

  public static final String RESERVATION_STATUS_CHANGE = "Reservation status change";

  public static final String THERAPIST_AVAILABILITY_CREATE_MESSAGE = "Creating Availability";
  public static final String THERAPIST_AVAILABILITY_NOT_FOUND =
      "No availability was found for the therapist with ID: ";

  public static final String THERAPIST_AVAILABILITY_NOT_FOUND_MESSAGE = "Availability not found";

  public static final String THERAPIST_AVAILABILITY_UPDATE_MESSAGE = "Updating Availability";

  public static final String DAY_OF_WEEK_NOT_FOUND = "Day of week not found";

  public static final String TYPE_LOCATION_NOT_FOUND = "Type of location not found";

  // Messages Error UserServiceImpl
  public static final String USER_NOT_FOUND_MESSAGE = "User not found";
  public static final String EMAIL_ALREADY_EXISTS_MESSAGE = "Email already exists";

  public static final String USER_TYPE_NOT_FOUND = "User type not found";
  public static final String USER_STATUS_NOT_FOUND = "User status not found";
  public static final String ROLE_NOT_FOUND = "Role not found: ";
  public static final String USER_CREATE_MESSAGE = "Creating User";
  public static final String USER_UPDATE_MESSAGE = "Updating User";
  public static final String USER_ASSIGN_ADMIN_ROLE_ERROR =
      "Only an administrator can assign the administrator role.";
  public static final String USER_ROLES_UPDATED_MESSAGE = "Updating User Roles";

  // Messages Error JwtAuthenticationFilter
  public static final String JWT_SESSION_EXPIRED = "The JWT session has expired";
  public static final String JWT_PRIVATE_KEY_PATH_NOT_CONFIGURED =
      "The path to the private key is not configured";
  public static final String JWT_PUBLIC_KEY_PATH_NOT_CONFIGURED =
      "The path to the public key is not configured";
  public static final String JWT_REFRESH_PRIVATE_KEY_PATH_NOT_CONFIGURED =
      "The path to the refresh private key is not configured";
  public static final String JWT_REFRESH_PUBLIC_KEY_PATH_NOT_CONFIGURED =
      "The path to the refresh public key is not configured";
  public static final String JWT_PRIVATE_KEY_LOAD_ERROR =
      "Not possible to load the JWT private key";
  public static final String JWT_PUBLIC_KEY_LOAD_ERROR = "Not possible to load the JWT public key";
  public static final String JWT_INVALID_TOKEN_TYPE = "Invalid token type";
  public static final String JWT_MISSING_REQUIRED_INFORMATION =
      "The JWT does not contain the necessary information";

  public static final String JWT_USER_NOT_ACTIVE = "The user in the JWT is not active";
  public static final String JWT_MISSING_USER_ID = "The JWT does not contain the user ID";
  public static final String JWT_USER_NOT_ACTIVE_MESSAGE = "The user in the JWT is not active";
  public static final String JWT_USER_NO_ROLES_ASSIGNED =
      "The user in the JWT has no roles assigned";
  public static final String JWT_ROLES_PERMISSIONS_MISMATCH =
      "The JWT does not match the current roles/permissions in the database";
  public static final String USER_PROFILE_CREATION_FAILED = "USER_PROFILE_CREATION_FAILED";
  public static final String USER_PROFILE_CREATION_FAILED_MESSAGE = "Failed to create user profile";
  public static final String NOTIFICATION_CHANNEL_NOT_FOUND = "Notification channel not found";

  public static final String USER_PROFILE_UPDATE_FAILED = "USER_PROFILE_UPDATE_FAILED";
  public static final String USER_PROFILE_UPDATE_FAILED_MESSAGE = "Failed to update user profile";
  public static final String THERAPIST_PROFILE_NOT_FOUND = "Therapist profile not found";
  public static final String THERAPIST_PROFILE_UPDATE_FAILED_MESSAGE =
      "Failed to update therapist profile";

  public static final String CUSTOMER_PROFILE_NOT_FOUND = "Customer profile not found";
  public static final String CUSTOMER_PROFILE_UPDATE_FAILED_MESSAGE =
      "Failed to update customer profile";

  // Messages Error NotificationServiceImpl
  public static final String NOTIFICATION_NOT_FOUND = "Notification not found";
  public static final String NOTIFICATION_FORBIDDEN = "Notification does not belong to the user";
}
