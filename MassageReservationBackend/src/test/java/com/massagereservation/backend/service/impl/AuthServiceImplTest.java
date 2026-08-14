package com.massagereservation.backend.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.massagereservation.backend.dto.request.ChangePasswordRequest;
import com.massagereservation.backend.dto.request.LoginRequest;
import com.massagereservation.backend.dto.request.RefreshTokenRequest;
import com.massagereservation.backend.dto.request.RegisterRequest;
import com.massagereservation.backend.dto.request.UserCreateRequest;
import com.massagereservation.backend.dto.response.LoginResponse;
import com.massagereservation.backend.dto.response.UserResponse;
import com.massagereservation.backend.entity.AppUser;
import com.massagereservation.backend.entity.Role;
import com.massagereservation.backend.entity.UserRole;
import com.massagereservation.backend.entity.UserTypeCatalog;
import com.massagereservation.backend.exception.BusinessException;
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
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

  @Mock private AppUserRepository appUserRepository;
  @Mock private UserRoleRepository userRoleRepository;
  @Mock private UserService userService;
  @Mock private RateLimitService rateLimitService;
  @Mock private PasswordEncoder passwordEncoder;
  @Mock private JwtService jwtService;
  @Mock private TokenSessionService tokenSessionService;
  @Mock private PermissionAuthorityFactory authorityFactory;
  @Mock private AuditService auditService;

  @InjectMocks private AuthServiceImpl service;

  @Test
  void register_success_createsSessionAndReturnsTokens() {
    when(userService.createUser(any(UserCreateRequest.class), eq(null), eq("trace-1")))
        .thenReturn(UserResponse.builder().userId(10L).build());
    AppUser user = appUser(10L, "ROLE_CUSTOMER", true);
    when(appUserRepository.findById(10L)).thenReturn(Optional.of(user));
    when(userRoleRepository.findByUserUserId(10L)).thenReturn(userRoles("ROLE_CUSTOMER"));
    when(userRoleRepository.findPermissionsByUserId(10L)).thenReturn(Set.of("PERM_X"));
    when(jwtService.generateAccessToken(any(AuthenticatedUser.class))).thenReturn("access-tok");
    when(jwtService.generateRefreshToken(any(AuthenticatedUser.class))).thenReturn("refresh-tok");
    when(jwtService.parseAccessToken("access-tok")).thenReturn(claims("acc-1", 10L));
    when(jwtService.parseRefreshToken("refresh-tok")).thenReturn(claims("ref-1", 10L));

    RegisterRequest request =
        new RegisterRequest(
            "a@mail.com", "password123", "Ana", "Perez", null, LocalDate.of(1990, 1, 1));

    LoginResponse result = service.register(request, "trace-1", "1.2.3.4");

    assertThat(result.accessToken()).isEqualTo("access-tok");
    assertThat(result.refreshToken()).isEqualTo("refresh-tok");
    assertThat(result.userId()).isEqualTo(10L);
    assertThat(result.roles()).contains("ROLE_CUSTOMER");
    verify(rateLimitService).checkRegisterLimit("1.2.3.4");
    verify(tokenSessionService).storeAccessToken(eq(10L), any(), eq("acc-1"));
    verify(tokenSessionService).storeRefreshToken(eq(10L), any(), eq("ref-1"));
  }

  @Test
  void register_userCreationFails_propagatesException() {
    when(userService.createUser(any(UserCreateRequest.class), eq(null), eq("trace")))
        .thenThrow(
            new BusinessException(
                "EMAIL_ALREADY_EXISTS",
                "Email already exists",
                org.springframework.http.HttpStatus.CONFLICT));

    RegisterRequest request =
        new RegisterRequest("a@mail.com", "password123", "A", "B", null, null);

    assertThatThrownBy(() -> service.register(request, "trace", "1.2.3.4"))
        .isInstanceOf(BusinessException.class)
        .hasMessageContaining("Email already exists");
  }

  @Test
  void login_success_updatesLastLoginAndReturnsTokens() {
    AppUser user = appUser(10L, "ROLE_CUSTOMER", true);
    user.setPasswordHash("hash");
    when(appUserRepository.findByEmailIgnoreCase("a@mail.com")).thenReturn(Optional.of(user));
    when(passwordEncoder.matches("pass", "hash")).thenReturn(true);
    when(appUserRepository.findById(10L)).thenReturn(Optional.of(user));
    when(userRoleRepository.findByUserUserId(10L)).thenReturn(userRoles("ROLE_CUSTOMER"));
    when(userRoleRepository.findPermissionsByUserId(10L)).thenReturn(Set.of());
    when(jwtService.generateAccessToken(any(AuthenticatedUser.class))).thenReturn("access-tok");
    when(jwtService.generateRefreshToken(any(AuthenticatedUser.class))).thenReturn("refresh-tok");
    when(jwtService.parseAccessToken("access-tok")).thenReturn(claims("acc-1", 10L));
    when(jwtService.parseRefreshToken("refresh-tok")).thenReturn(claims("ref-1", 10L));

    LoginRequest request = new LoginRequest("a@mail.com", "pass");

    LoginResponse result = service.login(request, "trace-1", "1.2.3.4");

    assertThat(result.accessToken()).isEqualTo("access-tok");
    assertThat(user.getLastLoginAtLocal()).isNotNull();
    verify(rateLimitService).checkLoginLimit("a@mail.com", "1.2.3.4");
  }

  @Test
  void login_userNotFound_throwsUnauthorized() {
    when(appUserRepository.findByEmailIgnoreCase("a@mail.com")).thenReturn(Optional.empty());

    LoginRequest request = new LoginRequest("a@mail.com", "pass");

    assertThatThrownBy(() -> service.login(request, "trace", "1.2.3.4"))
        .isInstanceOf(UnauthorizedException.class)
        .hasMessageContaining("Invalid credentials");
  }

  @Test
  void login_wrongPassword_throwsUnauthorized() {
    AppUser user = appUser(10L, "ROLE_CUSTOMER", true);
    user.setPasswordHash("hash");
    when(appUserRepository.findByEmailIgnoreCase("a@mail.com")).thenReturn(Optional.of(user));
    when(passwordEncoder.matches("wrong", "hash")).thenReturn(false);

    LoginRequest request = new LoginRequest("a@mail.com", "wrong");

    assertThatThrownBy(() -> service.login(request, "trace", "1.2.3.4"))
        .isInstanceOf(UnauthorizedException.class);
  }

  @Test
  void login_inactiveUser_throwsUnauthorized() {
    AppUser user = appUser(10L, "ROLE_CUSTOMER", false);
    user.setPasswordHash("hash");
    when(appUserRepository.findByEmailIgnoreCase("a@mail.com")).thenReturn(Optional.of(user));
    when(passwordEncoder.matches("pass", "hash")).thenReturn(true);
    when(appUserRepository.findById(10L)).thenReturn(Optional.of(user));
    when(userRoleRepository.findByUserUserId(10L)).thenReturn(userRoles("ROLE_CUSTOMER"));

    LoginRequest request = new LoginRequest("a@mail.com", "pass");

    assertThatThrownBy(() -> service.login(request, "trace", "1.2.3.4"))
        .isInstanceOf(UnauthorizedException.class)
        .hasMessageContaining("not active");
  }

  @Test
  void login_userWithoutRoles_throwsUnauthorized() {
    AppUser user = appUser(10L, null, true);
    user.setPasswordHash("hash");
    when(appUserRepository.findByEmailIgnoreCase("a@mail.com")).thenReturn(Optional.of(user));
    when(passwordEncoder.matches("pass", "hash")).thenReturn(true);
    when(appUserRepository.findById(10L)).thenReturn(Optional.of(user));
    when(userRoleRepository.findByUserUserId(10L)).thenReturn(List.of());

    LoginRequest request = new LoginRequest("a@mail.com", "pass");

    assertThatThrownBy(() -> service.login(request, "trace", "1.2.3.4"))
        .isInstanceOf(UnauthorizedException.class)
        .hasMessageContaining("role");
  }

  @Test
  void refresh_success_rotatesAndReplacesTokens() {
    when(jwtService.parseRefreshToken("old-refresh")).thenReturn(refreshClaims("ref-1", 10L));
    when(tokenSessionService.isSessionActive(10L, "session-1")).thenReturn(true);
    when(tokenSessionService.isRefreshTokenUsed("ref-1")).thenReturn(false);
    when(tokenSessionService.isTokenActive("ref-1", true)).thenReturn(true);

    AppUser user = appUser(10L, "ROLE_CUSTOMER", true);
    when(appUserRepository.findById(10L)).thenReturn(Optional.of(user));
    when(userRoleRepository.findByUserUserId(10L)).thenReturn(userRoles("ROLE_CUSTOMER"));
    when(userRoleRepository.findPermissionsByUserId(10L)).thenReturn(Set.of());
    when(jwtService.generateAccessToken(any(AuthenticatedUser.class))).thenReturn("new-access");
    when(jwtService.generateRefreshToken(any(AuthenticatedUser.class))).thenReturn("new-refresh");
    when(jwtService.parseAccessToken("new-access")).thenReturn(claims("acc-2", 10L));
    when(jwtService.parseRefreshToken("new-refresh")).thenReturn(claims("ref-2", 10L));

    RefreshTokenRequest request = new RefreshTokenRequest("old-refresh");

    LoginResponse result = service.refresh(request, "trace", "1.2.3.4");

    assertThat(result.refreshToken()).isEqualTo("new-refresh");
    verify(tokenSessionService).markRefreshTokenUsed("ref-1");
    verify(tokenSessionService).invalidateToken("ref-1", true);
  }

  @Test
  void refresh_inactiveSession_throwsInvalidToken() {
    when(jwtService.parseRefreshToken("old-refresh")).thenReturn(refreshClaims("ref-1", 10L));
    when(tokenSessionService.isSessionActive(10L, "session-1")).thenReturn(false);

    RefreshTokenRequest request = new RefreshTokenRequest("old-refresh");

    assertThatThrownBy(() -> service.refresh(request, "trace", "1.2.3.4"))
        .isInstanceOf(InvalidTokenException.class);
    verify(tokenSessionService, never()).storeAccessToken(any(), any(), any());
  }

  @Test
  void refresh_usedToken_invalidatesSessionsAndThrows() {
    when(jwtService.parseRefreshToken("old-refresh")).thenReturn(refreshClaims("ref-1", 10L));
    when(tokenSessionService.isSessionActive(10L, "session-1")).thenReturn(true);
    when(tokenSessionService.isRefreshTokenUsed("ref-1")).thenReturn(true);

    RefreshTokenRequest request = new RefreshTokenRequest("old-refresh");

    assertThatThrownBy(() -> service.refresh(request, "trace", "1.2.3.4"))
        .isInstanceOf(InvalidTokenException.class);

    verify(tokenSessionService).invalidateUserSessions(10L);
  }

  @Test
  void refresh_inactiveToken_invalidatesSessionsAndThrows() {
    when(jwtService.parseRefreshToken("old-refresh")).thenReturn(refreshClaims("ref-1", 10L));
    when(tokenSessionService.isSessionActive(10L, "session-1")).thenReturn(true);
    when(tokenSessionService.isRefreshTokenUsed("ref-1")).thenReturn(false);
    when(tokenSessionService.isTokenActive("ref-1", true)).thenReturn(false);

    RefreshTokenRequest request = new RefreshTokenRequest("old-refresh");

    assertThatThrownBy(() -> service.refresh(request, "trace", "1.2.3.4"))
        .isInstanceOf(InvalidTokenException.class);

    verify(tokenSessionService).invalidateUserSessions(10L);
  }

  @Test
  void logout_validBearer_invalidatesTokenAndSessions() {
    when(jwtService.parseAccessToken("Bearer abc")).thenReturn(claims("acc-1", 10L));

    service.logout("Bearer abc", "trace");

    verify(tokenSessionService).invalidateToken("acc-1", false);
    verify(tokenSessionService).invalidateUserSessions(10L);
    verify(auditService)
        .log(
            eq(10L),
            eq(null),
            eq(10L),
            eq(null),
            eq(null),
            eq("app_user"),
            eq(10L),
            eq("AUTH.LOGOUT"),
            any(),
            eq(null),
            eq("trace"));
  }

  @Test
  void logout_blankToken_doesNothing() {
    service.logout("  ", "trace");

    verify(jwtService, never()).parseAccessToken(any());
    verify(tokenSessionService, never()).invalidateToken(any(), anyBoolean());
  }

  @Test
  void changePassword_success_updatesPasswordAndInvalidatesSessions() {
    AppUser user = appUser(10L, "ROLE_CUSTOMER", true);
    user.setPasswordHash("old-hash");
    when(appUserRepository.findById(10L)).thenReturn(Optional.of(user));
    when(passwordEncoder.matches("current", "old-hash")).thenReturn(true);
    when(passwordEncoder.encode("new-pass")).thenReturn("new-hash");

    ChangePasswordRequest request = new ChangePasswordRequest("current", "new-pass");

    service.changePassword(10L, request, "trace");

    assertThat(user.getPasswordHash()).isEqualTo("new-hash");
    assertThat(user.getMustChangePassword()).isFalse();
    verify(tokenSessionService).invalidateUserSessions(10L);
    verify(auditService)
        .log(
            eq(10L),
            any(),
            eq(10L),
            any(),
            any(),
            any(),
            eq(10L),
            eq("AUTH.CHANGE_PASSWORD"),
            any(),
            any(),
            eq("trace"));
  }

  @Test
  void changePassword_nullUserId_throwsUnauthorized() {
    ChangePasswordRequest request = new ChangePasswordRequest("current", "new-pass");

    assertThatThrownBy(() -> service.changePassword(null, request, "trace"))
        .isInstanceOf(UnauthorizedException.class);

    verify(appUserRepository, never()).findById(any());
  }

  @Test
  void changePassword_userNotFound_throwsUnauthorized() {
    when(appUserRepository.findById(99L)).thenReturn(Optional.empty());

    ChangePasswordRequest request = new ChangePasswordRequest("current", "new-pass");

    assertThatThrownBy(() -> service.changePassword(99L, request, "trace"))
        .isInstanceOf(UnauthorizedException.class)
        .hasMessageContaining("not found");
  }

  @Test
  void changePassword_wrongCurrentPassword_throwsUnauthorized() {
    AppUser user = appUser(10L, "ROLE_CUSTOMER", true);
    user.setPasswordHash("old-hash");
    when(appUserRepository.findById(10L)).thenReturn(Optional.of(user));
    when(passwordEncoder.matches("wrong", "old-hash")).thenReturn(false);

    ChangePasswordRequest request = new ChangePasswordRequest("wrong", "new-pass");

    assertThatThrownBy(() -> service.changePassword(10L, request, "trace"))
        .isInstanceOf(UnauthorizedException.class);

    verify(passwordEncoder, never()).encode(any());
  }

  private AppUser appUser(Long id, String roleCode, boolean active) {
    AppUser user = new AppUser();
    user.setUserId(id);
    user.setEmail("user" + id + "@mail.com");
    user.setActive(active);
    user.setUserType(roleCode == null ? userType("") : userType("CUSTOMER"));
    return user;
  }

  private List<UserRole> userRoles(String code) {
    Role role = new Role();
    role.setCode(code);
    UserRole userRole = new UserRole();
    userRole.setRole(role);
    return List.of(userRole);
  }

  private UserTypeCatalog userType(String code) {
    UserTypeCatalog type = new UserTypeCatalog();
    type.setCode(code);
    return type;
  }

  private JwtClaims claims(String tokenId, Long userId) {
    return JwtClaims.builder()
        .tokenId(tokenId)
        .userId(userId)
        .email("user" + userId + "@mail.com")
        .userType("CUSTOMER")
        .sessionId("session-1")
        .roles(Set.of("ROLE_CUSTOMER"))
        .permissions(Set.of())
        .build();
  }

  private JwtClaims refreshClaims(String tokenId, Long userId) {
    return JwtClaims.builder()
        .tokenId(tokenId)
        .userId(userId)
        .email("user" + userId + "@mail.com")
        .userType("CUSTOMER")
        .sessionId("session-1")
        .roles(Set.of("ROLE_CUSTOMER"))
        .permissions(Set.of())
        .build();
  }
}
