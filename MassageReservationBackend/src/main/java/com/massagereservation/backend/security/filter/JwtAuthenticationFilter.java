package com.massagereservation.backend.security.filter;

import com.massagereservation.backend.security.jwt.JwtClaims;
import com.massagereservation.backend.security.jwt.JwtService;
import com.massagereservation.backend.security.permission.PermissionAuthorityFactory;
import org.springframework.lang.NonNull;
import com.massagereservation.backend.security.service.AuthenticatedUser;
import com.massagereservation.backend.security.service.RolePermissionValidator;
import com.massagereservation.backend.security.service.TokenSessionService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final TokenSessionService tokenSessionService;
    private final RolePermissionValidator rolePermissionValidator;
    private final PermissionAuthorityFactory authorityFactory;

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response, @NonNull FilterChain filterChain)
        throws ServletException, IOException {
        Optional<String> bearerToken = extractBearerToken(request);
        if (bearerToken.isPresent() && SecurityContextHolder.getContext().getAuthentication() == null) {
            JwtClaims claims = jwtService.parseAccessToken(bearerToken.get());
            rolePermissionValidator.validateUserAndRoles(claims);
            if (!tokenSessionService.isTokenActive(claims.tokenId(), false)
                || !tokenSessionService.isSessionActive(claims.userId(), claims.sessionId())) {
                throw new com.massagereservation.backend.exception.InvalidTokenException("La sesión JWT ya no está activa");
            }

            AuthenticatedUser authenticatedUser = AuthenticatedUser.builder()
                .userId(claims.userId())
                .email(claims.email())
                .userType(claims.userType())
                .sessionId(claims.sessionId())
                .roles(claims.roles())
                .permissions(claims.permissions())
                .authorities(authorityFactory.createAuthorities(claims.roles(), claims.permissions()))
                .enabled(true)
                .build();

            SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(authenticatedUser, null, authenticatedUser.getAuthorities())
            );
        }
        filterChain.doFilter(request, response);
    }

    @Override
    protected boolean shouldNotFilter(@NonNull HttpServletRequest request) {
        String path = request.getRequestURI();
        return path.startsWith("/api/v1/auth/login")
            || path.startsWith("/api/v1/auth/register")
            || path.startsWith("/actuator");
    }

    private Optional<String> extractBearerToken(@NonNull HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return Optional.of(header.substring(7));
        }
        return Optional.empty();
    }
}
