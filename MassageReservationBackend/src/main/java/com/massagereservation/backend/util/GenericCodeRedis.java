package com.massagereservation.backend.util;

public class GenericCodeRedis {

  private GenericCodeRedis() {
    /* This utility class should not be instantiated */
  }

  public static final String RATE_LIMIT_LOGIN = "rate:login:";
  public static final String RATE_LIMIT_LOGIN_USER = "rate:login-user:";
  public static final String RATE_LIMIT_REGISTER = "rate:register:";
  public static final String RATE_LIMIT_REFRESH = "rate:refresh:";

  // Access token and refresh token keys
  public static final String AUTH_ACCESS = "auth:access:";
  public static final String AUTH_REFRESH = "auth:refresh:";
  public static final String AUTH_REFRESH_USED = "auth:refresh-used:";
  public static final String AUTH_USER_SESSION = "auth:user-session:";

  public static final String RATE_LIMIT_OPERATION = "rate:operation:";
  public static final String RATE_LIMIT_CATALOG_LIST = "rate:catalog-list:";

  // Messages for Redis
  public static final String RATE_LIMIT_EXCEEDED = "Rate limit exceeded for this operation";
}
