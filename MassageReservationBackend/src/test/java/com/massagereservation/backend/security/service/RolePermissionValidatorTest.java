package com.massagereservation.backend.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.massagereservation.backend.entity.AppUser;
import com.massagereservation.backend.entity.Role;
import com.massagereservation.backend.entity.UserRole;
import com.massagereservation.backend.exception.InvalidTokenException;
import com.massagereservation.backend.exception.UnauthorizedException;
import com.massagereservation.backend.repository.AppUserRepository;
import com.massagereservation.backend.repository.UserRoleRepository;
import com.massagereservation.backend.security.jwt.JwtClaims;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RolePermissionValidatorTest {

  @Mock private AppUserRepository appUserRepository;
  @Mock private UserRoleRepository userRoleRepository;

  private RolePermissionValidator validator;

  @BeforeEach
  void setUp() {
    validator = new RolePermissionValidator(appUserRepository, userRoleRepository);
  }

  @Test
  void validate_validClaims_returnsActiveUser() {
    JwtClaims claims =
        JwtClaims.builder()
            .userId(10L)
            .roles(Set.of("ROLE_CUSTOMER"))
            .permissions(Set.of("PERM_X"))
            .build();
    AppUser user = activeUser(10L);

    when(appUserRepository.existsByUserIdAndActiveTrue(10L)).thenReturn(true);
    when(appUserRepository.findById(10L)).thenReturn(Optional.of(user));
    when(userRoleRepository.existsByUserUserId(10L)).thenReturn(true);
    when(userRoleRepository.findByUserUserId(10L)).thenReturn(List.of(userRole("ROLE_CUSTOMER")));
    when(userRoleRepository.findPermissionsByUserId(10L)).thenReturn(Set.of("PERM_X"));

    AppUser result = validator.validateUserAndRoles(claims);

    assertThat(result.getUserId()).isEqualTo(10L);
  }

  @Test
  void validate_missingClaimInformation_throwsInvalidToken() {
    JwtClaims claims =
        JwtClaims.builder().userId(null).roles(Set.of()).permissions(Set.of()).build();

    assertThatThrownBy(() -> validator.validateUserAndRoles(claims))
        .isInstanceOf(InvalidTokenException.class)
        .hasMessageContaining("necessary information");
  }

  @Test
  void validate_inactiveUser_throwsUnauthorized() {
    JwtClaims claims =
        JwtClaims.builder()
            .userId(10L)
            .roles(Set.of("ROLE_CUSTOMER"))
            .permissions(Set.of("PERM_X"))
            .build();

    when(appUserRepository.existsByUserIdAndActiveTrue(10L)).thenReturn(false);

    assertThatThrownBy(() -> validator.validateUserAndRoles(claims))
        .isInstanceOf(UnauthorizedException.class);
  }

  @Test
  void validate_userFromDbInactive_throwsUnauthorized() {
    JwtClaims claims =
        JwtClaims.builder()
            .userId(10L)
            .roles(Set.of("ROLE_CUSTOMER"))
            .permissions(Set.of("PERM_X"))
            .build();
    AppUser user = activeUser(10L);
    user.setActive(false);

    when(appUserRepository.existsByUserIdAndActiveTrue(10L)).thenReturn(true);
    when(appUserRepository.findById(10L)).thenReturn(Optional.of(user));

    assertThatThrownBy(() -> validator.validateUserAndRoles(claims))
        .isInstanceOf(UnauthorizedException.class)
        .hasMessageContaining("not active");
  }

  @Test
  void validate_userWithoutRoles_throwsInvalidToken() {
    JwtClaims claims =
        JwtClaims.builder()
            .userId(10L)
            .roles(Set.of("ROLE_CUSTOMER"))
            .permissions(Set.of("PERM_X"))
            .build();
    AppUser user = activeUser(10L);

    when(appUserRepository.existsByUserIdAndActiveTrue(10L)).thenReturn(true);
    when(appUserRepository.findById(10L)).thenReturn(Optional.of(user));
    when(userRoleRepository.existsByUserUserId(10L)).thenReturn(false);

    assertThatThrownBy(() -> validator.validateUserAndRoles(claims))
        .isInstanceOf(InvalidTokenException.class)
        .hasMessageContaining("roles assigned");
  }

  @Test
  void validate_rolesMismatch_throwsInvalidToken() {
    JwtClaims claims =
        JwtClaims.builder()
            .userId(10L)
            .roles(Set.of("ROLE_OTHER"))
            .permissions(Set.of("PERM_X"))
            .build();
    AppUser user = activeUser(10L);

    when(appUserRepository.existsByUserIdAndActiveTrue(10L)).thenReturn(true);
    when(appUserRepository.findById(10L)).thenReturn(Optional.of(user));
    when(userRoleRepository.existsByUserUserId(10L)).thenReturn(true);
    when(userRoleRepository.findByUserUserId(10L)).thenReturn(List.of(userRole("ROLE_CUSTOMER")));
    when(userRoleRepository.findPermissionsByUserId(10L)).thenReturn(Set.of("PERM_X"));

    assertThatThrownBy(() -> validator.validateUserAndRoles(claims))
        .isInstanceOf(InvalidTokenException.class)
        .hasMessageContaining("roles/permissions");
  }

  @Test
  void validate_permissionsMismatch_throwsInvalidToken() {
    JwtClaims claims =
        JwtClaims.builder()
            .userId(10L)
            .roles(Set.of("ROLE_CUSTOMER"))
            .permissions(Set.of("PERM_X"))
            .build();
    AppUser user = activeUser(10L);

    when(appUserRepository.existsByUserIdAndActiveTrue(10L)).thenReturn(true);
    when(appUserRepository.findById(10L)).thenReturn(Optional.of(user));
    when(userRoleRepository.existsByUserUserId(10L)).thenReturn(true);
    when(userRoleRepository.findByUserUserId(10L)).thenReturn(List.of(userRole("ROLE_CUSTOMER")));
    when(userRoleRepository.findPermissionsByUserId(10L)).thenReturn(Set.of("PERM_Y"));

    assertThatThrownBy(() -> validator.validateUserAndRoles(claims))
        .isInstanceOf(InvalidTokenException.class);
  }

  private AppUser activeUser(Long id) {
    AppUser user = new AppUser();
    user.setUserId(id);
    user.setActive(true);
    return user;
  }

  private UserRole userRole(String code) {
    Role role = new Role();
    role.setCode(code);
    UserRole userRole = new UserRole();
    userRole.setRole(role);
    return userRole;
  }
}
