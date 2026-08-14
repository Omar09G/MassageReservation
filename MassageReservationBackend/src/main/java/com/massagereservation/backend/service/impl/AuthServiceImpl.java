package com.massagereservation.backend.service.impl;

import com.massagereservation.backend.dto.request.ChangePasswordRequest;
import com.massagereservation.backend.dto.request.LoginRequest;
import com.massagereservation.backend.dto.request.RefreshTokenRequest;
import com.massagereservation.backend.dto.request.RegisterRequest;
import com.massagereservation.backend.dto.request.UserCreateRequest;
import com.massagereservation.backend.dto.response.LoginResponse;
import com.massagereservation.backend.entity.AppUser;
import com.massagereservation.backend.entity.BaseCodeCatalogEntity;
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
import com.massagereservation.backend.util.GenericMessageCode;
import com.massagereservation.backend.util.GenericMessageCodeError;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.lang.NonNull;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
            userService
                .createUser(
                    new UserCreateRequest(
                        request.email(),
                        request.password(),
                        request.firstName(),
                        request.lastName(),
                        request.phoneNumber(),
                        request.birthDate(),
                        "CUSTOMER",
                        "ACTIVE",
                        Set.of("ROLE_CUSTOMER")),
                    null,
                    traceId)
                .userId()),
        traceId,
        "AUTH.REGISTER");
  }

  @Override
  @Transactional
  public LoginResponse login(LoginRequest request, String traceId, String remoteIp) {
    rateLimitService.checkLoginLimit(request.email(), remoteIp);
    AppUser user =
        appUserRepository
            .findByEmailIgnoreCase(request.email())
            .orElseThrow(
                () -> new UnauthorizedException(GenericMessageCodeError.INVALID_CREDENTIALS));
    if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
      throw new UnauthorizedException(GenericMessageCodeError.INVALID_CREDENTIALS_PASS);
    }
    user.setLastLoginAtLocal(LocalDateTime.now(ZoneId.of(GenericMessageCode.ZONE_ID_DEFAULT)));
    return createSession(Objects.requireNonNull(user.getUserId()), traceId, "AUTH.LOGIN");
  }

  @Override
  @Transactional(readOnly = true)
  public LoginResponse refresh(RefreshTokenRequest request, String traceId, String remoteIp) {
    JwtClaims claims = jwtService.parseRefreshToken(request.refreshToken());
    rateLimitService.checkRefreshLimit(claims.userId(), remoteIp);
    boolean sessionActive =
        tokenSessionService.isSessionActive(claims.userId(), claims.sessionId());
    if (!sessionActive) {
      throw new InvalidTokenException(GenericMessageCodeError.REFRESH_TOKEN_EXPIRES_INVALID);
    }

    if (tokenSessionService.isRefreshTokenUsed(claims.tokenId())
        || !tokenSessionService.isTokenActive(claims.tokenId(), true)) {
      tokenSessionService.invalidateUserSessions(claims.userId());
      throw new InvalidTokenException(GenericMessageCodeError.REFRESH_TOKEN_EXPIRES_INVALID);
    }

    tokenSessionService.markRefreshTokenUsed(claims.tokenId());
    tokenSessionService.invalidateToken(claims.tokenId(), true);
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
    auditService.log(
        claims.userId(),
        null,
        claims.userId(),
        null,
        null,
        "app_user",
        claims.userId(),
        "AUTH.LOGOUT",
        GenericMessageCode.LOGOUT,
        null,
        traceId);
  }

  @Override
  @Transactional
  public void changePassword(Long userId, ChangePasswordRequest request, String traceId) {

    if (userId == null) {
      throw new UnauthorizedException(GenericMessageCodeError.UNAUTHORIZED);
    }

    AppUser user =
        appUserRepository
            .findById(userId)
            .orElseThrow(() -> new UnauthorizedException(GenericMessageCodeError.USER_NOT_FOUND));
    if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
      throw new UnauthorizedException(GenericMessageCodeError.INVALID_CREDENTIALS_PASS);
    }
    user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
    user.setMustChangePassword(false);
    user.setUpdatedByUserId(userId);
    tokenSessionService.invalidateUserSessions(userId);
    auditService.log(
        userId,
        null,
        userId,
        null,
        null,
        GenericMessageCode.AUDIT_LOG_TABLA_APP_USER,
        userId,
        "AUTH.CHANGE_PASSWORD",
        GenericMessageCode.CHANGE_PASSWORD,
        null,
        traceId);
  }

  private LoginResponse createSession(@NonNull Long userId, String traceId, String actionCode) {
    AppUser user =
        appUserRepository
            .findById(userId)
            .orElseThrow(() -> new UnauthorizedException(GenericMessageCodeError.USER_NOT_FOUND));

    List<UserRole> userRoles = userRoleRepository.findByUserUserId(user.getUserId());

    if (userRoles.isEmpty()) {
      throw new UnauthorizedException(GenericMessageCodeError.USER_NOT_ROLE_ASSIGNED);
    }

    if (!Boolean.TRUE.equals(user.getActive())) {
      throw new UnauthorizedException(
          GenericMessageCodeError.USER_NOT_ACTIVE + ": " + user.getEmail());
    }

    Set<String> roles =
        userRoles.stream()
            .map(UserRole::getRole)
            .map(BaseCodeCatalogEntity::getCode)
            .collect(Collectors.toSet());
    Set<String> permissions = userRoleRepository.findPermissionsByUserId(user.getUserId());
    String sessionId = UUID.randomUUID().toString();
    if (Boolean.TRUE.equals(user.getActive())
        && !roles.isEmpty()
        && (roles.contains("ROLE_ADMIN")
            || roles.contains("ROLE_CUSTOMER")
            || roles.contains("ROLE_THERAPIST"))) {
      tokenSessionService.invalidateUserSessions(userId);
    }

    AuthenticatedUser principal =
        AuthenticatedUser.builder()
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
    auditService.log(
        userId,
        null,
        userId,
        null,
        null,
        GenericMessageCode.AUDIT_LOG_TABLA_APP_USER,
        userId,
        actionCode,
        GenericMessageCode.AUDIT_EVENT_AUTHENTICATED,
        null,
        traceId);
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
