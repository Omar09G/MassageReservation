package com.massagereservation.backend.controller.support;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import org.springframework.security.test.context.support.WithSecurityContext;

/**
 * Custom {@code @WithSecurityContext} annotation that authenticates an {@link
 * com.massagereservation.backend.security.service.AuthenticatedUser} principal so that {@code
 * SecurityUtils.currentUser()} works in {@code @WebMvcTest} slices.
 */
@Retention(RetentionPolicy.RUNTIME)
@WithSecurityContext(factory = WithAuthenticatedUserSecurityContextFactory.class)
public @interface WithAuthenticatedUser {

  long userId() default 1L;

  String email() default "test@example.com";

  String userType() default "CUSTOMER";

  String[] authorities() default {};

  String[] permissions() default {};
}
