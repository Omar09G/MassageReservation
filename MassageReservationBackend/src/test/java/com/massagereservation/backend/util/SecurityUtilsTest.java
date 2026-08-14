package com.massagereservation.backend.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.massagereservation.backend.exception.UnauthorizedException;
import com.massagereservation.backend.security.service.AuthenticatedUser;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

class SecurityUtilsTest {

  @AfterEach
  void clearContext() {
    SecurityContextHolder.clearContext();
  }

  @Test
  void currentUser_returnsAuthenticatedUser() {
    AuthenticatedUser user =
        AuthenticatedUser.builder()
            .userId(7L)
            .email("a@mail.com")
            .userType("CUSTOMER")
            .sessionId("session-1")
            .roles(Set.of("ROLE_CUSTOMER"))
            .permissions(Set.of())
            .enabled(true)
            .build();
    SecurityContextHolder.getContext()
        .setAuthentication(
            new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities()));

    assertThat(SecurityUtils.currentUser()).isSameAs(user);
  }

  @Test
  void currentUser_noAuthentication_throwsUnauthorized() {
    assertThatThrownBy(SecurityUtils::currentUser).isInstanceOf(UnauthorizedException.class);
  }

  @Test
  void currentUser_foreignPrincipal_throwsUnauthorized() {
    SecurityContextHolder.getContext()
        .setAuthentication(new UsernamePasswordAuthenticationToken("anonymous", null, Set.of()));

    assertThatThrownBy(SecurityUtils::currentUser).isInstanceOf(UnauthorizedException.class);
  }
}
