package com.massagereservation.backend.controller.support;

import com.massagereservation.backend.security.service.AuthenticatedUser;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.context.support.WithSecurityContextFactory;

/** Builds a {@link SecurityContext} whose principal is an {@link AuthenticatedUser}. */
public final class WithAuthenticatedUserSecurityContextFactory
    implements WithSecurityContextFactory<WithAuthenticatedUser> {

  @Override
  public SecurityContext createSecurityContext(WithAuthenticatedUser annotation) {
    List<GrantedAuthority> authorities =
        Arrays.stream(annotation.authorities())
            .map(SimpleGrantedAuthority::new)
            .collect(Collectors.toList());
    AuthenticatedUser user =
        AuthenticatedUser.builder()
            .userId(annotation.userId())
            .email(annotation.email())
            .userType(annotation.userType())
            .sessionId("test-session")
            .roles(Set.of())
            .permissions(Set.of(annotation.permissions()))
            .authorities(authorities)
            .enabled(true)
            .build();
    SecurityContext context = SecurityContextHolder.createEmptyContext();
    context.setAuthentication(new UsernamePasswordAuthenticationToken(user, null, authorities));
    return context;
  }
}
