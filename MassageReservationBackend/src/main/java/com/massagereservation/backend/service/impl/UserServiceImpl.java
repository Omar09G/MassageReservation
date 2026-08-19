package com.massagereservation.backend.service.impl;

import com.massagereservation.backend.dto.request.*;
import com.massagereservation.backend.dto.response.UserResponse;
import com.massagereservation.backend.entity.*;
import com.massagereservation.backend.exception.BusinessException;
import com.massagereservation.backend.exception.ForbiddenException;
import com.massagereservation.backend.exception.ResourceNotFoundException;
import com.massagereservation.backend.mapper.UserMapper;
import com.massagereservation.backend.repository.AdminProfileRepository;
import com.massagereservation.backend.repository.AppUserRepository;
import com.massagereservation.backend.repository.CustomerProfileRepository;
import com.massagereservation.backend.repository.NotificationChannelCatalogRepository;
import com.massagereservation.backend.repository.RoleRepository;
import com.massagereservation.backend.repository.TherapistProfileRepository;
import com.massagereservation.backend.repository.UserRoleRepository;
import com.massagereservation.backend.repository.UserStatusCatalogRepository;
import com.massagereservation.backend.repository.UserTypeCatalogRepository;
import com.massagereservation.backend.security.service.TokenSessionService;
import com.massagereservation.backend.service.UserService;
import com.massagereservation.backend.util.GenericMessageCode;
import com.massagereservation.backend.util.GenericMessageCodeError;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashMap;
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
  private final AdminProfileRepository adminProfileRepository;
  private final CustomerProfileRepository customerProfileRepository;
  private final TherapistProfileRepository therapistProfileRepository;
  private final NotificationChannelCatalogRepository notificationChannelCatalogRepository;

  @Override
  @Transactional
  public UserResponse createUser(UserCreateRequest request, Long actorUserId, String traceId) {
    validateAdminCreationRules(request, actorUserId);
    appUserRepository
        .findByEmailIgnoreCase(request.email())
        .ifPresent(
            existing -> {
              throw new BusinessException(
                  GenericMessageCodeError.EMAIL_ALREADY_EXISTS,
                  GenericMessageCodeError.EMAIL_ALREADY_EXISTS_MESSAGE,
                  HttpStatus.CONFLICT);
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
            .orElseThrow(
                () -> new ResourceNotFoundException(GenericMessageCodeError.USER_TYPE_NOT_FOUND)));
    user.setUserStatus(
        userStatusCatalogRepository
            .findByCode(request.userStatusCode())
            .orElseThrow(
                () ->
                    new ResourceNotFoundException(GenericMessageCodeError.USER_STATUS_NOT_FOUND)));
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
                                  new ResourceNotFoundException(
                                      GenericMessageCodeError.ROLE_NOT_FOUND + roleCode));
                  UserRole userRole = new UserRole();
                  userRole.setUser(persisted);
                  userRole.setRole(role);
                  userRole.setAssignedByUserId(actorUserId);
                  userRole.setAssignedAtLocal(
                      LocalDateTime.now(ZoneId.of(GenericMessageCode.ZONE_ID_DEFAULT)));
                  return userRole;
                })
            .toList());

    if (GenericMessageCode.USER_TYPE_ADMINISTRATOR.equalsIgnoreCase(request.userTypeCode())) {
      AdminProfile adminProfile = new AdminProfile();
      adminProfile.setUser(persisted);
      adminProfile.setCreatedAtLocal(
          LocalDateTime.now(ZoneId.of(GenericMessageCode.ZONE_ID_DEFAULT)));
      adminProfile.setUpdatedAtLocal(
          LocalDateTime.now(ZoneId.of(GenericMessageCode.ZONE_ID_DEFAULT)));
      adminProfile.setInternalCode("ADM-" + String.format("%03d", persisted.getUserId()));
      try {
        adminProfileRepository.save(adminProfile);
      } catch (Exception e) {
        throw new BusinessException(
            GenericMessageCodeError.USER_PROFILE_CREATION_FAILED,
            GenericMessageCodeError.USER_PROFILE_CREATION_FAILED_MESSAGE,
            HttpStatus.INTERNAL_SERVER_ERROR);
      }
    } else if (GenericMessageCode.USER_TYPE_CUSTOMER.equalsIgnoreCase(request.userTypeCode())) {
      CustomerProfile customerProfile = new CustomerProfile();
      customerProfile.setUser(persisted);
      customerProfile.setCreatedAtLocal(
          LocalDateTime.now(ZoneId.of(GenericMessageCode.ZONE_ID_DEFAULT)));
      customerProfile.setUpdatedAtLocal(
          LocalDateTime.now(ZoneId.of(GenericMessageCode.ZONE_ID_DEFAULT)));
      // Default values for CustomerProfile
      customerProfile.setPreferredNotificationChannel(
          notificationChannelCatalogRepository
              .findByCode(GenericMessageCode.WHATSAPP_NOTIFICATION_CHANNEL_CODE)
              .orElseThrow(
                  () ->
                      new ResourceNotFoundException(
                          GenericMessageCodeError.NOTIFICATION_CHANNEL_NOT_FOUND)));
      try {
        customerProfileRepository.save(customerProfile);
      } catch (Exception e) {
        throw new BusinessException(
            GenericMessageCodeError.USER_PROFILE_CREATION_FAILED,
            GenericMessageCodeError.USER_PROFILE_CREATION_FAILED_MESSAGE,
            HttpStatus.INTERNAL_SERVER_ERROR);
      }
    } else if (GenericMessageCode.USER_TYPE_THERAPIST.equalsIgnoreCase(request.userTypeCode())) {
      TherapistProfile therapistProfile = new TherapistProfile();
      therapistProfile.setUser(persisted);
      therapistProfile.setCreatedAtLocal(
          LocalDateTime.now(ZoneId.of(GenericMessageCode.ZONE_ID_DEFAULT)));
      therapistProfile.setUpdatedAtLocal(
          LocalDateTime.now(ZoneId.of(GenericMessageCode.ZONE_ID_DEFAULT)));
      therapistProfile.setProfessionalLicense(
          "LICENSE-" + String.format("%03d", persisted.getUserId()));
      therapistProfile.setCanHomeService(false);
      therapistProfile.setCanLocalService(true);
      therapistProfile.setHomeServiceExtraPct(15.0);
      therapistProfile.setBaseCurrencyCode("MXN");
      therapistProfile.setApprovalRequired(true);

      try {
        therapistProfileRepository.save(therapistProfile);
      } catch (Exception e) {
        throw new BusinessException(
            GenericMessageCodeError.USER_PROFILE_CREATION_FAILED,
            GenericMessageCodeError.USER_PROFILE_CREATION_FAILED_MESSAGE,
            HttpStatus.INTERNAL_SERVER_ERROR);
      }
    } else {
      throw new BusinessException(
          GenericMessageCodeError.USER_CREATE,
          GenericMessageCodeError.USER_TYPE_NOT_FOUND,
          HttpStatus.BAD_REQUEST);
    }

    auditService.log(
        actorUserId,
        null,
        persisted.getUserId(),
        null,
        null,
        GenericMessageCode.AUDIT_LOG_TABLA_APP_USER,
        persisted.getUserId(),
        GenericMessageCodeError.USER_CREATE,
        GenericMessageCodeError.USER_CREATE_MESSAGE,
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
      user.setUserStatus(
          userStatusCatalogRepository
              .findByCode(
                  request.active()
                      ? GenericMessageCode.USER_STATUS_ACTIVE
                      : GenericMessageCode.USER_STATUS_INACTIVE)
              .orElseThrow(
                  () ->
                      new ResourceNotFoundException(
                          GenericMessageCodeError.USER_STATUS_NOT_FOUND)));
    }
    user.setUpdatedByUserId(actorUserId);
    AppUser saved = appUserRepository.save(user);
    auditService.log(
        actorUserId,
        null,
        saved.getUserId(),
        null,
        null,
        GenericMessageCode.AUDIT_LOG_TABLA_APP_USER,
        saved.getUserId(),
        GenericMessageCodeError.USER_UPDATE,
        GenericMessageCodeError.USER_UPDATE_MESSAGE,
        null,
        saved.getEmail());
    return mapResponse(saved);
  }

  @Override
  @Transactional
  public UserResponse assignRoles(
      Long userId, UserRoleAssignRequest request, Long actorUserId, String traceId) {
    AppUser user = fetchUser(userId);
    if (request.roleCodes().contains(GenericMessageCode.ROLE_ADMIN_CODE) && !isAdmin(actorUserId)) {
      throw new ForbiddenException(GenericMessageCodeError.USER_ASSIGN_ADMIN_ROLE_ERROR);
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
                                  new ResourceNotFoundException(
                                      GenericMessageCodeError.ROLE_NOT_FOUND + roleCode));
                  UserRole userRole = new UserRole();
                  userRole.setUser(user);
                  userRole.setRole(role);
                  userRole.setAssignedByUserId(actorUserId);
                  userRole.setAssignedAtLocal(
                      LocalDateTime.now(ZoneId.of(GenericMessageCode.ZONE_ID_DEFAULT)));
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
        GenericMessageCode.AUDIT_LOG_TABLA_USER_ROLE,
        userId,
        GenericMessageCodeError.USER_ROLES_UPDATED,
        GenericMessageCodeError.USER_ROLES_UPDATED_MESSAGE,
        null,
        request.roleCodes());
    return mapResponse(user);
  }

  @Override
  public UserResponse updateProfile(
      Long userId,
      TherapistProfileRequest request,
      Long actorUserId,
      boolean adminUpdate,
      String traceId) {

    AppUser user = fetchUser(userId);
    if (!GenericMessageCode.USER_TYPE_THERAPIST.equalsIgnoreCase(user.getUserType().getCode())) {
      throw new BusinessException(
          GenericMessageCodeError.USER_PROFILE_UPDATE_FAILED,
          GenericMessageCodeError.USER_PROFILE_UPDATE_FAILED_MESSAGE,
          HttpStatus.BAD_REQUEST);
    }
    TherapistProfile therapistProfile = therapistProfileRepository.findByUserUserId(userId);
    if (therapistProfile == null) {
      throw new ResourceNotFoundException(
          GenericMessageCodeError.THERAPIST_PROFILE_NOT_FOUND + " ID: " + userId);
    }

    therapistProfile.setProfessionalLicense(request.professionalLicense());
    therapistProfile.setCanHomeService(request.canHomeService());
    therapistProfile.setCanLocalService(request.canLocalService());
    therapistProfile.setHomeServiceExtraPct(request.homeServiceExtraPct());
    therapistProfile.setBaseCurrencyCode(request.baseCurrencyCode());
    therapistProfile.setUpdatedAtLocal(
        LocalDateTime.now(ZoneId.of(GenericMessageCode.ZONE_ID_DEFAULT)));

    try {
      therapistProfileRepository.save(therapistProfile);
    } catch (Exception e) {
      throw new BusinessException(
          GenericMessageCodeError.USER_PROFILE_UPDATE_FAILED,
          GenericMessageCodeError.THERAPIST_PROFILE_UPDATE_FAILED_MESSAGE,
          HttpStatus.INTERNAL_SERVER_ERROR);
    }

    auditService.log(
        actorUserId,
        null,
        userId,
        null,
        null,
        GenericMessageCode.AUDIT_LOG_TABLA_APP_USER,
        userId,
        GenericMessageCodeError.USER_PROFILE_UPDATE_FAILED,
        GenericMessageCodeError.THERAPIST_PROFILE_UPDATE_FAILED_MESSAGE,
        null,
        request);

    return mapResponse(user);
  }

  @Override
  public UserResponse updateProfile(
      Long userId,
      CustomerProfileRequest request,
      Long actorUserId,
      boolean adminUpdate,
      String traceId) {

    AppUser user = fetchUser(userId);
    if (!GenericMessageCode.USER_TYPE_CUSTOMER.equalsIgnoreCase(user.getUserType().getCode())) {
      throw new BusinessException(
          GenericMessageCodeError.USER_PROFILE_UPDATE_FAILED,
          GenericMessageCodeError.USER_PROFILE_UPDATE_FAILED_MESSAGE,
          HttpStatus.BAD_REQUEST);
    }
    CustomerProfile customerProfile = customerProfileRepository.findByUserUserId(userId);
    if (customerProfile == null) {
      throw new ResourceNotFoundException(
          GenericMessageCodeError.CUSTOMER_PROFILE_NOT_FOUND + " ID: " + userId);
    }

    customerProfile.setPreferredNotificationChannel(
        notificationChannelCatalogRepository
            .findById(request.preferredNotificationChannelId())
            .orElseThrow(
                () ->
                    new ResourceNotFoundException(
                        GenericMessageCodeError.NOTIFICATION_CHANNEL_NOT_FOUND)));
    customerProfile.setEmergencyContactName(request.emergencyContactName());
    customerProfile.setEmergencyContactPhone(request.emergencyContactPhone());
    customerProfile.setMedicalNotes(request.medicalNotes());
    customerProfile.setUpdatedAtLocal(
        LocalDateTime.now(ZoneId.of(GenericMessageCode.ZONE_ID_DEFAULT)));

    try {
      customerProfileRepository.save(customerProfile);
    } catch (Exception e) {
      throw new BusinessException(
          GenericMessageCodeError.USER_PROFILE_UPDATE_FAILED,
          GenericMessageCodeError.CUSTOMER_PROFILE_UPDATE_FAILED_MESSAGE,
          HttpStatus.INTERNAL_SERVER_ERROR);
    }

    auditService.log(
        actorUserId,
        null,
        userId,
        null,
        null,
        GenericMessageCode.AUDIT_LOG_TABLA_APP_USER,
        userId,
        GenericMessageCodeError.USER_PROFILE_UPDATE_FAILED,
        GenericMessageCodeError.CUSTOMER_PROFILE_UPDATE_FAILED_MESSAGE,
        null,
        request);

    return mapResponse(user);
  }

  private void validateAdminCreationRules(UserCreateRequest request, Long actorUserId) {
    boolean wantsAdminType =
        GenericMessageCode.USER_TYPE_ADMINISTRATOR.equalsIgnoreCase(request.userTypeCode());
    boolean wantsAdminRole = request.roleCodes().contains(GenericMessageCode.ROLE_ADMIN_CODE);
    if ((wantsAdminType || wantsAdminRole) && !isAdmin(actorUserId)) {
      throw new ForbiddenException(GenericMessageCodeError.USER_ASSIGN_ADMIN_ROLE_ERROR);
    }
  }

  private boolean isAdmin(Long actorUserId) {
    return actorUserId != null
        && userRoleRepository.findByUserUserId(actorUserId).stream()
            .map(UserRole::getRole)
            .map(BaseCodeCatalogEntity::getCode)
            .anyMatch(GenericMessageCode.ROLE_ADMIN_CODE::equals);
  }

  private AppUser fetchUser(Long userId) {
    return appUserRepository
        .findById(Objects.requireNonNull(userId))
        .orElseThrow(
            () ->
                new ResourceNotFoundException(
                    GenericMessageCodeError.USER_NOT_FOUND + " ID: " + userId));
  }

  private UserResponse mapResponse(AppUser user) {
    Set<String> roles =
        userRoleRepository.findByUserUserId(user.getUserId()).stream()
            .map(UserRole::getRole)
            .map(BaseCodeCatalogEntity::getCode)
            .collect(Collectors.toSet());

    // Validate user type and fetch details accordingly
    HashMap<String, String> detailUser = new HashMap<>();
    if (GenericMessageCode.USER_TYPE_ADMINISTRATOR.equalsIgnoreCase(user.getUserType().getCode())) {
      AdminProfile adminProfile = adminProfileRepository.findByUserUserId(user.getUserId());
      if (adminProfile != null) {
        detailUser.put("internalCode", adminProfile.getInternalCode());
      }
    } else if (GenericMessageCode.USER_TYPE_CUSTOMER.equalsIgnoreCase(
        user.getUserType().getCode())) {
      CustomerProfile customerProfile =
          customerProfileRepository.findByUserUserId(user.getUserId());
      if (customerProfile != null) {
        detailUser.put(
            "preferredNotificationChannel",
            customerProfile.getPreferredNotificationChannel().getCode());
        detailUser.put("emergencyContactName", customerProfile.getEmergencyContactName());
        detailUser.put("emergencyContactPhone", customerProfile.getEmergencyContactPhone());
        detailUser.put("medicalNotes", customerProfile.getMedicalNotes());
      }
    } else if (GenericMessageCode.USER_TYPE_THERAPIST.equalsIgnoreCase(
        user.getUserType().getCode())) {
      TherapistProfile therapistProfile =
          therapistProfileRepository.findByUserUserId(user.getUserId());
      if (therapistProfile != null) {
        detailUser.put("professionalLicense", therapistProfile.getProfessionalLicense());
        detailUser.put("canHomeService", String.valueOf(therapistProfile.getCanHomeService()));
        detailUser.put("canLocalService", String.valueOf(therapistProfile.getCanLocalService()));
        detailUser.put(
            "homeServiceExtraPct", String.valueOf(therapistProfile.getHomeServiceExtraPct()));
        detailUser.put("baseCurrencyCode", therapistProfile.getBaseCurrencyCode());
      }
    }

    return userMapper.toResponse(user, roles, detailUser);
  }
}
