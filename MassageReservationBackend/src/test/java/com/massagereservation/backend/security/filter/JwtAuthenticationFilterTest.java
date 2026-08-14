package com.massagereservation.backend.security.filter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.massagereservation.backend.exception.InvalidTokenException;
import com.massagereservation.backend.security.jwt.JwtClaims;
import com.massagereservation.backend.security.jwt.JwtService;
import com.massagereservation.backend.security.permission.PermissionAuthorityFactory;
import com.massagereservation.backend.security.service.AuthenticatedUser;
import com.massagereservation.backend.security.service.RolePermissionValidator;
import com.massagereservation.backend.security.service.TokenSessionService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

  @Mock private JwtService jwtService;
  @Mock private TokenSessionService tokenSessionService;
  @Mock private RolePermissionValidator rolePermissionValidator;
  @Mock private PermissionAuthorityFactory authorityFactory;

  private JwtAuthenticationFilter filter;

  @AfterEach
  void clearContext() {
    SecurityContextHolder.clearContext();
  }

  @Test
  void authenticatesUserWhenValidBearerTokenPresent() throws Exception {
    filter =
        new JwtAuthenticationFilter(
            jwtService, tokenSessionService, rolePermissionValidator, authorityFactory);
    HttpServletRequest request = mock(HttpServletRequest.class);
    HttpServletResponse response = mock(HttpServletResponse.class);
    FilterChain chain = mock(FilterChain.class);

    when(request.getHeader("Authorization")).thenReturn("Bearer token-1");
    when(request.getRequestURI()).thenReturn("/api/v1/reservations");
    JwtClaims claims = claims();
    when(jwtService.parseAccessToken("token-1")).thenReturn(claims);
    when(tokenSessionService.isTokenActive("tok-1", false)).thenReturn(true);
    when(tokenSessionService.isSessionActive(10L, "session-1")).thenReturn(true);

    filter.doFilter(request, response, chain);

    verify(chain).doFilter(request, response);
    var authentication = SecurityContextHolder.getContext().getAuthentication();
    assertThat(authentication).isNotNull();
    assertThat(authentication.getPrincipal()).isInstanceOf(AuthenticatedUser.class);
    verify(rolePermissionValidator).validateUserAndRoles(claims);
  }

  @Test
  void skipsAuthenticationForLoginRegisterAndActuatorPaths() throws Exception {
    filter =
        new JwtAuthenticationFilter(
            jwtService, tokenSessionService, rolePermissionValidator, authorityFactory);
    HttpServletRequest request = mock(HttpServletRequest.class);
    HttpServletResponse response = mock(HttpServletResponse.class);
    FilterChain chain = mock(FilterChain.class);

    when(request.getRequestURI()).thenReturn("/actuator/health");
    filter.doFilter(request, response, chain);

    verify(chain).doFilter(request, response);
    assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
  }

  @Test
  void skipsAuthenticationWhenNoBearerHeader() throws Exception {
    filter =
        new JwtAuthenticationFilter(
            jwtService, tokenSessionService, rolePermissionValidator, authorityFactory);
    HttpServletRequest request = mock(HttpServletRequest.class);
    HttpServletResponse response = mock(HttpServletResponse.class);
    FilterChain chain = mock(FilterChain.class);

    when(request.getHeader("Authorization")).thenReturn(null);
    when(request.getRequestURI()).thenReturn("/api/v1/reservations");
    filter.doFilter(request, response, chain);

    verify(chain).doFilter(request, response);
    verify(jwtService, never()).parseAccessToken(any());
    assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
  }

  @Test
  void throwsInvalidTokenWhenSessionExpired() throws Exception {
    filter =
        new JwtAuthenticationFilter(
            jwtService, tokenSessionService, rolePermissionValidator, authorityFactory);
    HttpServletRequest request = mock(HttpServletRequest.class);
    HttpServletResponse response = mock(HttpServletResponse.class);
    FilterChain chain = mock(FilterChain.class);

    when(request.getHeader("Authorization")).thenReturn("Bearer token-1");
    when(request.getRequestURI()).thenReturn("/api/v1/reservations");
    when(jwtService.parseAccessToken("token-1")).thenReturn(claims());
    when(tokenSessionService.isTokenActive("tok-1", false)).thenReturn(true);
    when(tokenSessionService.isSessionActive(10L, "session-1")).thenReturn(false);

    try {
      filter.doFilter(request, response, chain);
    } catch (InvalidTokenException expected) {
      assertThat(expected).hasMessageContaining("expired");
    }
    assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
  }

  private JwtClaims claims() {
    return JwtClaims.builder()
        .tokenId("tok-1")
        .userId(10L)
        .email("a@mail.com")
        .userType("CUSTOMER")
        .sessionId("session-1")
        .roles(Set.of("ROLE_CUSTOMER"))
        .permissions(Set.of("AUTH.LOGIN"))
        .build();
  }
}
