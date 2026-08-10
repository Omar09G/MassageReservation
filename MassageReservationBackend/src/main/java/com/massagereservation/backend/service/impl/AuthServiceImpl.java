package com.massagereservation.backend.service.impl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.lang.NonNull;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.massagereservation.backend.dto.request.ChangePasswordRequest;
import com.massagereservation.backend.dto.request.LoginRequest;
import com.massagereservation.backend.dto.request.RefreshTokenRequest;
import com.massagereservation.backend.dto.request.RegisterRequest;
import com.massagereservation.backend.dto.request.UserCreateRequest;
import com.massagereservation.backend.dto.response.LoginResponse;
import com.massagereservation.backend.entity.AppUser;
import com.massagereservation.backend.entity.UserRole;
import com.massagereservation.backend.exception.InvalidTokenException;
import com.massagereservation.backend.exception.UnauthorizedException;
import com.massagereservation.backend.repository.AppUserRepository;
import com.massagereservation.backend.repository.UserRoleRepository;
import com.massagereservation.backend.security.jwt.JwtClaims;
import com.massagereservation.backend.security.jwt.JwtService;
import com.massagereservation.backend.security.permission.PermissionAuthorityFactory;
import com.massagereservation.backend.security.service.AuthenticatedUser;
import com.massagereservation.backend.security.service.TokenSessionService;
import com.massagereservation.backend.service.RateLimitService;
import com.massagereservation.backend.service.UserService;
import com.massagereservation.backend.service.auth.AuthService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final AppUserRepository appUserRepository;
    private final UserRoleRepository userRoleRepository;
    private final UserService userService;
    private final RateLimitService rateLimitService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TokenSessionService tokenSessionService;
    private final PermissionAuthorityFactory authorityFactory;
    private final AuditService auditService;

    @Override
    @Transactional
    public LoginResponse register(RegisterRequest request, String traceId, String remoteIp) {
        rateLimitService.checkRegisterLimit(remoteIp);
        return createSession(
                Objects.requireNonNull(
                        userService.createUser(new UserCreateRequest(
                                request.email(),
                                request.password(),
                                request.firstName(),
                                request.lastName(),
                                request.phoneNumber(),
                                request.birthDate(),
                                "CUSTOMER",
                                "ACTIVE",
                                Set.of("ROLE_CUSTOMER")), null, traceId).userId()),
                traceId, "AUTH.REGISTER");
    }

    @Override
    @Transactional
    public LoginResponse login(LoginRequest request, String traceId, String remoteIp) {
        rateLimitService.checkLoginLimit(request.email(), remoteIp);
        AppUser user = appUserRepository.findByEmailIgnoreCase(request.email())
                .orElseThrow(() -> new UnauthorizedException("Credenciales inválidas"));
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new UnauthorizedException("Credenciales inválidas");
        }
        user.setLastLoginAtLocal(LocalDateTime.now());
        return createSession(Objects.requireNonNull(user.getUserId()), traceId, "AUTH.LOGIN");
    }

    @Override
    @Transactional(readOnly = true)
    public LoginResponse refresh(RefreshTokenRequest request, String traceId, String remoteIp) {
        JwtClaims claims = jwtService.parseRefreshToken(request.refreshToken());
        rateLimitService.checkRefreshLimit(claims.userId(), remoteIp);
        if (!tokenSessionService.isTokenActive(claims.tokenId(), true)
                || !tokenSessionService.isSessionActive(claims.userId(), claims.sessionId())) {
            throw new InvalidTokenException("Refresh token inválido o revocado");
        }
        return createSession(Objects.requireNonNull(claims.userId()), traceId, "AUTH.REFRESH");
    }

    @Override
    public void logout(String bearerToken, String traceId) {
        if (bearerToken == null || bearerToken.isBlank()) {
            return;
        }
        JwtClaims claims = jwtService.parseAccessToken(bearerToken);
        tokenSessionService.invalidateToken(claims.tokenId(), false);
        tokenSessionService.invalidateUserSessions(claims.userId());
        auditService.log(claims.userId(), null, claims.userId(), null, null,
                "app_user", claims.userId(), "AUTH.LOGOUT", "Cierre de sesión", null, traceId);
    }

    @Override
    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request, String traceId) {

        if (userId == null) {
            throw new UnauthorizedException("Usuario no autenticado");
        }

        AppUser user = appUserRepository.findById(userId)
                .orElseThrow(() -> new UnauthorizedException("Usuario no encontrado"));
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new UnauthorizedException("La contraseña actual es incorrecta");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setMustChangePassword(false);
        user.setUpdatedByUserId(userId);
        tokenSessionService.invalidateUserSessions(userId);
        auditService.log(userId, null, userId, null, null,
                "app_user", userId, "AUTH.CHANGE_PASSWORD", "Cambio de contraseña", null, traceId);
    }

    private LoginResponse createSession(@NonNull Long userId, String traceId, String actionCode) {
        AppUser user = appUserRepository.findById(userId)
                .orElseThrow(() -> new UnauthorizedException("Usuario no encontrado"));

        List<UserRole> userRoles = userRoleRepository.findByUserUserId(user.getUserId());

        if (userRoles.isEmpty()) {
            throw new InvalidTokenException("El usuario no tiene roles asignados");
        }

        if (!Boolean.TRUE.equals(user.getActive())) {
            throw new UnauthorizedException("El usuario no está activo: " + user.getEmail());
        }

        Set<String> roles = userRoles.stream()
                .map(listUserRole -> listUserRole.getRole())
                .map(listRole -> listRole.getCode())
                .collect(Collectors.toSet());
        Set<String> permissions = userRoleRepository.findPermissionsByUserId(user.getUserId());
        String sessionId = UUID.randomUUID().toString();
        if (Boolean.TRUE.equals(user.getActive()) && !roles.isEmpty()) {
            if (roles.contains("ROLE_ADMIN") || roles.contains("ROLE_CUSTOMER") || roles.contains("ROLE_THERAPIST")) {
                tokenSessionService.invalidateUserSessions(userId);
            }
        }
        AuthenticatedUser principal = AuthenticatedUser.builder()
                .userId(user.getUserId())
                .email(user.getEmail())
                .userType(user.getUserType().getCode())
                .sessionId(sessionId)
                .roles(roles)
                .permissions(permissions)
                .authorities(authorityFactory.createAuthorities(roles, permissions))
                .enabled(Boolean.TRUE.equals(user.getActive()))
                .build();
        String accessToken = jwtService.generateAccessToken(principal);
        String refreshToken = jwtService.generateRefreshToken(principal);
        JwtClaims accessClaims = jwtService.parseAccessToken(accessToken);
        JwtClaims refreshClaims = jwtService.parseRefreshToken(refreshToken);
        tokenSessionService.storeAccessToken(userId, sessionId, accessClaims.tokenId());
        tokenSessionService.storeRefreshToken(userId, sessionId, refreshClaims.tokenId());
        auditService.log(userId, null, userId, null, null,
                "app_user", userId, actionCode, "Evento de autenticación", null, traceId);
        return LoginResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .userId(user.getUserId())
                .email(user.getEmail())
                .userType(user.getUserType().getCode())
                .roles(roles)
                .permissions(permissions)
                .build();
    }
}
