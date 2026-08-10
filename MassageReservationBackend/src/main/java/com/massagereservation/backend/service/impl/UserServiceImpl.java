package com.massagereservation.backend.service.impl;

import com.massagereservation.backend.dto.request.UserCreateRequest;
import com.massagereservation.backend.dto.request.UserRoleAssignRequest;
import com.massagereservation.backend.dto.request.UserUpdateRequest;
import com.massagereservation.backend.dto.response.UserResponse;
import com.massagereservation.backend.entity.AppUser;
import com.massagereservation.backend.entity.Role;
import com.massagereservation.backend.entity.UserRole;
import com.massagereservation.backend.exception.BusinessException;
import com.massagereservation.backend.exception.ForbiddenException;
import com.massagereservation.backend.exception.ResourceNotFoundException;
import com.massagereservation.backend.mapper.UserMapper;
import com.massagereservation.backend.repository.AppUserRepository;
import com.massagereservation.backend.repository.RoleRepository;
import com.massagereservation.backend.repository.UserRoleRepository;
import com.massagereservation.backend.repository.UserStatusCatalogRepository;
import com.massagereservation.backend.repository.UserTypeCatalogRepository;
import com.massagereservation.backend.security.service.TokenSessionService;
import com.massagereservation.backend.service.UserService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

  private final AppUserRepository appUserRepository;
  private final UserTypeCatalogRepository userTypeCatalogRepository;
  private final UserStatusCatalogRepository userStatusCatalogRepository;
  private final RoleRepository roleRepository;
  private final UserRoleRepository userRoleRepository;
  private final PasswordEncoder passwordEncoder;
  private final UserMapper userMapper;
  private final AuditService auditService;
  private final TokenSessionService tokenSessionService;

  @Override
  @Transactional
  public UserResponse createUser(UserCreateRequest request, Long actorUserId, String traceId) {
    validateAdminCreationRules(request, actorUserId);
    appUserRepository
        .findByEmailIgnoreCase(request.email())
        .ifPresent(
            existing -> {
              throw new BusinessException(
                  "EMAIL_ALREADY_EXISTS", "El correo ya está registrado", HttpStatus.CONFLICT);
            });

    AppUser user = new AppUser();
    user.setEmail(request.email().trim().toLowerCase());
    user.setPasswordHash(passwordEncoder.encode(request.password()));
    user.setFirstName(request.firstName().trim());
    user.setLastName(request.lastName().trim());
    user.setPhoneNumber(request.phoneNumber());
    user.setBirthDate(request.birthDate());
    user.setUserType(
        userTypeCatalogRepository
            .findByCode(request.userTypeCode())
            .orElseThrow(() -> new ResourceNotFoundException("Tipo de usuario no encontrado")));
    user.setUserStatus(
        userStatusCatalogRepository
            .findByCode(request.userStatusCode())
            .orElseThrow(() -> new ResourceNotFoundException("Estado de usuario no encontrado")));
    user.setCreatedByUserId(actorUserId);
    user.setUpdatedByUserId(actorUserId);
    AppUser persisted = appUserRepository.save(user);

    userRoleRepository.saveAll(
        request.roleCodes().stream()
            .map(
                roleCode -> {
                  Role role =
                      roleRepository
                          .findByCode(roleCode)
                          .orElseThrow(
                              () ->
                                  new ResourceNotFoundException("Rol no encontrado: " + roleCode));
                  UserRole userRole = new UserRole();
                  userRole.setUser(persisted);
                  userRole.setRole(role);
                  userRole.setAssignedByUserId(actorUserId);
                  userRole.setAssignedAtLocal(LocalDateTime.now());
                  return userRole;
                })
            .toList());

    auditService.log(
        actorUserId,
        null,
        persisted.getUserId(),
        null,
        null,
        "app_user",
        persisted.getUserId(),
        "USER.CREATE",
        "Creación de usuario",
        null,
        persisted.getEmail());

    return mapResponse(persisted);
  }

  @Override
  @Transactional(readOnly = true)
  public List<UserResponse> listUsers() {
    return appUserRepository.findAll().stream().map(this::mapResponse).toList();
  }

  @Override
  @Transactional(readOnly = true)
  public UserResponse getUser(Long userId) {
    return mapResponse(fetchUser(userId));
  }

  @Override
  @Transactional
  public UserResponse updateUser(
      Long userId,
      UserUpdateRequest request,
      Long actorUserId,
      boolean adminUpdate,
      String traceId) {
    AppUser user = fetchUser(userId);
    user.setFirstName(request.firstName());
    user.setLastName(request.lastName());
    user.setPhoneNumber(request.phoneNumber());
    user.setBirthDate(request.birthDate());
    if (adminUpdate && request.active() != null) {
      user.setActive(request.active());
    }
    user.setUpdatedByUserId(actorUserId);
    AppUser saved = appUserRepository.save(user);
    auditService.log(
        actorUserId,
        null,
        saved.getUserId(),
        null,
        null,
        "app_user",
        saved.getUserId(),
        "USER.UPDATE",
        "Actualización de usuario",
        null,
        saved.getEmail());
    return mapResponse(saved);
  }

  @Override
  @Transactional
  public UserResponse assignRoles(
      Long userId, UserRoleAssignRequest request, Long actorUserId, String traceId) {
    AppUser user = fetchUser(userId);
    if (request.roleCodes().contains("ROLE_ADMIN") && !isAdmin(actorUserId)) {
      throw new ForbiddenException("Solo un administrador puede asignar el rol administrador");
    }
    userRoleRepository.deleteByUserUserId(userId);
    userRoleRepository.saveAll(
        request.roleCodes().stream()
            .map(
                roleCode -> {
                  Role role =
                      roleRepository
                          .findByCode(roleCode)
                          .orElseThrow(
                              () ->
                                  new ResourceNotFoundException("Rol no encontrado: " + roleCode));
                  UserRole userRole = new UserRole();
                  userRole.setUser(user);
                  userRole.setRole(role);
                  userRole.setAssignedByUserId(actorUserId);
                  userRole.setAssignedAtLocal(LocalDateTime.now());
                  return userRole;
                })
            .toList());
    tokenSessionService.invalidateUserSessions(userId);
    auditService.log(
        actorUserId,
        null,
        userId,
        null,
        null,
        "user_role",
        userId,
        "USER.ROLES_UPDATED",
        "Actualización de roles",
        null,
        request.roleCodes());
    return mapResponse(user);
  }

  private void validateAdminCreationRules(UserCreateRequest request, Long actorUserId) {
    boolean wantsAdminType = "ADMINISTRATOR".equalsIgnoreCase(request.userTypeCode());
    boolean wantsAdminRole = request.roleCodes().contains("ROLE_ADMIN");
    if ((wantsAdminType || wantsAdminRole) && !isAdmin(actorUserId)) {
      throw new ForbiddenException("Solo un administrador puede crear administradores");
    }
  }

  private boolean isAdmin(Long actorUserId) {
    return actorUserId != null
        && userRoleRepository.findByUserUserId(actorUserId).stream()
            .map(listUserRole -> listUserRole.getRole())
            .map(listRole -> listRole.getCode())
            .anyMatch("ROLE_ADMIN"::equals);
  }

  private AppUser fetchUser(Long userId) {
    return appUserRepository
        .findById(Objects.requireNonNull(userId))
        .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
  }

  private UserResponse mapResponse(AppUser user) {
    Set<String> roles =
        userRoleRepository.findByUserUserId(user.getUserId()).stream()
            .map(ListUserRole -> ListUserRole.getRole())
            .map(listRole -> listRole.getCode())
            .collect(Collectors.toSet());
    return userMapper.toResponse(user, roles);
  }
}
