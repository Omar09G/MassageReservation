package com.massagereservation.backend.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.massagereservation.backend.dto.request.CustomerProfileRequest;
import com.massagereservation.backend.dto.request.TherapistProfileRequest;
import com.massagereservation.backend.dto.request.UserCreateRequest;
import com.massagereservation.backend.dto.request.UserRoleAssignRequest;
import com.massagereservation.backend.dto.request.UserUpdateRequest;
import com.massagereservation.backend.dto.response.UserResponse;
import com.massagereservation.backend.entity.AdminProfile;
import com.massagereservation.backend.entity.AppUser;
import com.massagereservation.backend.entity.CustomerProfile;
import com.massagereservation.backend.entity.NotificationChannelCatalog;
import com.massagereservation.backend.entity.Role;
import com.massagereservation.backend.entity.TherapistProfile;
import com.massagereservation.backend.entity.UserRole;
import com.massagereservation.backend.entity.UserStatusCatalog;
import com.massagereservation.backend.entity.UserTypeCatalog;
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
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

  @Mock private AppUserRepository appUserRepository;
  @Mock private UserTypeCatalogRepository userTypeCatalogRepository;
  @Mock private UserStatusCatalogRepository userStatusCatalogRepository;
  @Mock private RoleRepository roleRepository;
  @Mock private UserRoleRepository userRoleRepository;
  @Mock private PasswordEncoder passwordEncoder;
  @Mock private UserMapper userMapper;
  @Mock private AuditService auditService;
  @Mock private TokenSessionService tokenSessionService;
  @Mock private AdminProfileRepository adminProfileRepository;
  @Mock private CustomerProfileRepository customerProfileRepository;
  @Mock private TherapistProfileRepository therapistProfileRepository;
  @Mock private NotificationChannelCatalogRepository notificationChannelCatalogRepository;

  @InjectMocks private UserServiceImpl service;

  @Test
  void createUser_customer_completeFlow_auditsAndMaps() {
    UserTypeCatalog customerType = userType("CUSTOMER");
    UserStatusCatalog active = new UserStatusCatalog();
    active.setCode("ACTIVE");
    Role customerRole = role("ROLE_CUSTOMER");
    NotificationChannelCatalog whatsapp = new NotificationChannelCatalog();
    whatsapp.setCode("WHATSAPP");

    AppUser persisted = user(10L);
    persisted.setEmail("cliente@mail.com");

    when(appUserRepository.findByEmailIgnoreCase("Cliente@mail.com")).thenReturn(Optional.empty());
    when(passwordEncoder.encode("clave123")).thenReturn("encoded-hash");
    when(userTypeCatalogRepository.findByCode("CUSTOMER")).thenReturn(Optional.of(customerType));
    when(userStatusCatalogRepository.findByCode("ACTIVE")).thenReturn(Optional.of(active));
    when(roleRepository.findByCode("ROLE_CUSTOMER")).thenReturn(Optional.of(customerRole));
    when(appUserRepository.save(any(AppUser.class))).thenReturn(persisted);
    when(userRoleRepository.saveAll(any(Iterable.class))).thenReturn(List.of());
    when(notificationChannelCatalogRepository.findByCode("WHATSAPP"))
        .thenReturn(Optional.of(whatsapp));
    when(customerProfileRepository.save(any(CustomerProfile.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    when(userRoleRepository.findByUserUserId(10L)).thenReturn(List.of(userRole(customerRole)));
    when(userMapper.toResponse(any(AppUser.class), any(Set.class), any(HashMap.class)))
        .thenReturn(UserResponse.builder().userId(10L).email("cliente@mail.com").build());

    UserCreateRequest request =
        new UserCreateRequest(
            "Cliente@mail.com",
            "clave123",
            "Ana",
            "Perez",
            "123456",
            LocalDate.of(1990, 1, 1),
            "CUSTOMER",
            "ACTIVE",
            Set.of("ROLE_CUSTOMER"));

    UserResponse result = service.createUser(request, 20L, "trace");

    assertThat(result.userId()).isEqualTo(10L);
    ArgumentCaptor<AppUser> userCaptor = ArgumentCaptor.forClass(AppUser.class);
    verify(appUserRepository).save(userCaptor.capture());
    assertThat(userCaptor.getValue().getEmail()).isEqualTo("cliente@mail.com");
    assertThat(userCaptor.getValue().getPasswordHash()).isEqualTo("encoded-hash");
    verify(customerProfileRepository).save(any(CustomerProfile.class));
    verify(auditService)
        .log(
            org.mockito.ArgumentMatchers.eq(20L),
            org.mockito.ArgumentMatchers.eq(null),
            org.mockito.ArgumentMatchers.eq(10L),
            org.mockito.ArgumentMatchers.eq(null),
            org.mockito.ArgumentMatchers.eq(null),
            org.mockito.ArgumentMatchers.eq("app_user"),
            org.mockito.ArgumentMatchers.eq(10L),
            org.mockito.ArgumentMatchers.eq("USER.CREATE"),
            any(),
            org.mockito.ArgumentMatchers.eq(null),
            org.mockito.ArgumentMatchers.eq("cliente@mail.com"));
  }

  @Test
  void createUser_adminType_withAdminActor_createsAdminProfile() {
    UserTypeCatalog adminType = userType("ADMINISTRATOR");
    UserStatusCatalog active = new UserStatusCatalog();
    active.setCode("ACTIVE");
    Role adminRole = role("ROLE_ADMIN");

    when(userRoleRepository.findByUserUserId(20L)).thenReturn(List.of(userRole(adminRole)));

    AppUser persisted = user(11L);
    persisted.setEmail("admin@mail.com");
    when(appUserRepository.findByEmailIgnoreCase("admin@mail.com")).thenReturn(Optional.empty());
    when(passwordEncoder.encode("clave123")).thenReturn("hash");
    when(userTypeCatalogRepository.findByCode("ADMINISTRATOR")).thenReturn(Optional.of(adminType));
    when(userStatusCatalogRepository.findByCode("ACTIVE")).thenReturn(Optional.of(active));
    when(roleRepository.findByCode("ROLE_ADMIN")).thenReturn(Optional.of(adminRole));
    when(appUserRepository.save(any(AppUser.class))).thenReturn(persisted);
    when(userRoleRepository.saveAll(any(Iterable.class))).thenReturn(List.of());
    when(adminProfileRepository.save(any(AdminProfile.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    when(userRoleRepository.findByUserUserId(11L)).thenReturn(List.of(userRole(adminRole)));
    when(userMapper.toResponse(any(AppUser.class), any(Set.class), any(HashMap.class)))
        .thenReturn(UserResponse.builder().userId(11L).build());

    UserCreateRequest request =
        new UserCreateRequest(
            "admin@mail.com",
            "clave123",
            "Ops",
            "Admin",
            null,
            null,
            "ADMINISTRATOR",
            "ACTIVE",
            Set.of("ROLE_ADMIN"));

    service.createUser(request, 20L, "trace");

    verify(adminProfileRepository).save(any(AdminProfile.class));
  }

  @Test
  void createUser_therapist_createsTherapistProfile() {
    UserTypeCatalog therapistType = userType("THERAPIST");
    UserStatusCatalog active = new UserStatusCatalog();
    active.setCode("ACTIVE");
    Role therapistRole = role("ROLE_THERAPIST");

    AppUser persisted = user(12L);
    persisted.setEmail("terapeuta@mail.com");
    when(appUserRepository.findByEmailIgnoreCase("terapeuta@mail.com"))
        .thenReturn(Optional.empty());
    when(passwordEncoder.encode("clave123")).thenReturn("hash");
    when(userTypeCatalogRepository.findByCode("THERAPIST")).thenReturn(Optional.of(therapistType));
    when(userStatusCatalogRepository.findByCode("ACTIVE")).thenReturn(Optional.of(active));
    when(roleRepository.findByCode("ROLE_THERAPIST")).thenReturn(Optional.of(therapistRole));
    when(appUserRepository.save(any(AppUser.class))).thenReturn(persisted);
    when(userRoleRepository.saveAll(any(Iterable.class))).thenReturn(List.of());
    when(therapistProfileRepository.save(any(TherapistProfile.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    when(userRoleRepository.findByUserUserId(12L)).thenReturn(List.of(userRole(therapistRole)));
    when(userMapper.toResponse(any(AppUser.class), any(Set.class), any(HashMap.class)))
        .thenReturn(UserResponse.builder().userId(12L).build());

    UserCreateRequest request =
        new UserCreateRequest(
            "terapeuta@mail.com",
            "clave123",
            "Juan",
            "Lopez",
            null,
            null,
            "THERAPIST",
            "ACTIVE",
            Set.of("ROLE_THERAPIST"));

    service.createUser(request, 20L, "trace");

    ArgumentCaptor<TherapistProfile> profileCaptor =
        ArgumentCaptor.forClass(TherapistProfile.class);
    verify(therapistProfileRepository).save(profileCaptor.capture());
    assertThat(profileCaptor.getValue().getCanLocalService()).isTrue();
    assertThat(profileCaptor.getValue().getApprovalRequired()).isTrue();
  }

  @Test
  void createUser_duplicateEmail_throwsBusinessException() {
    when(appUserRepository.findByEmailIgnoreCase("dupe@mail.com"))
        .thenReturn(Optional.of(user(1L)));

    UserCreateRequest request =
        new UserCreateRequest(
            "dupe@mail.com",
            "clave123",
            "Ana",
            "Perez",
            null,
            null,
            "CUSTOMER",
            "ACTIVE",
            Set.of("ROLE_CUSTOMER"));

    assertThatThrownBy(() -> service.createUser(request, 20L, "trace"))
        .isInstanceOf(BusinessException.class)
        .hasMessageContaining("Email already exists");

    verify(appUserRepository, never()).save(any());
  }

  @Test
  void createUser_nonAdminAsAdminType_throwsForbidden() {
    when(userRoleRepository.findByUserUserId(20L)).thenReturn(List.of());

    UserCreateRequest request =
        new UserCreateRequest(
            "a@mail.com",
            "clave123",
            "A",
            "B",
            null,
            null,
            "ADMINISTRATOR",
            "ACTIVE",
            Set.of("ROLE_ADMIN"));

    assertThatThrownBy(() -> service.createUser(request, 20L, "trace"))
        .isInstanceOf(ForbiddenException.class);
  }

  @Test
  void createUser_userTypeNotFound_throwsNotFound() {
    when(appUserRepository.findByEmailIgnoreCase("a@mail.com")).thenReturn(Optional.empty());
    when(passwordEncoder.encode("clave123")).thenReturn("hash");
    when(userTypeCatalogRepository.findByCode("CUSTOMER")).thenReturn(Optional.empty());

    UserCreateRequest request =
        new UserCreateRequest(
            "a@mail.com",
            "clave123",
            "A",
            "B",
            null,
            null,
            "CUSTOMER",
            "ACTIVE",
            Set.of("ROLE_CUSTOMER"));

    assertThatThrownBy(() -> service.createUser(request, 20L, "trace"))
        .isInstanceOf(ResourceNotFoundException.class)
        .hasMessageContaining("User type not found");
  }

  @Test
  void createUser_roleNotFound_throwsNotFound() {
    when(appUserRepository.findByEmailIgnoreCase("a@mail.com")).thenReturn(Optional.empty());
    when(passwordEncoder.encode("clave123")).thenReturn("hash");
    when(userTypeCatalogRepository.findByCode("CUSTOMER"))
        .thenReturn(Optional.of(userType("CUSTOMER")));
    when(userStatusCatalogRepository.findByCode("ACTIVE")).thenReturn(Optional.of(active()));
    when(appUserRepository.save(any(AppUser.class))).thenReturn(user(10L));
    when(roleRepository.findByCode("ROLE_CUSTOMER")).thenReturn(Optional.empty());

    UserCreateRequest request =
        new UserCreateRequest(
            "a@mail.com",
            "clave123",
            "A",
            "B",
            null,
            null,
            "CUSTOMER",
            "ACTIVE",
            Set.of("ROLE_CUSTOMER"));

    assertThatThrownBy(() -> service.createUser(request, 20L, "trace"))
        .isInstanceOf(ResourceNotFoundException.class)
        .hasMessageContaining("Role not found");
  }

  @Test
  void createUser_profileSaveFails_throwsBusinessException() {
    when(appUserRepository.findByEmailIgnoreCase("a@mail.com")).thenReturn(Optional.empty());
    when(passwordEncoder.encode("clave123")).thenReturn("hash");
    when(userTypeCatalogRepository.findByCode("CUSTOMER"))
        .thenReturn(Optional.of(userType("CUSTOMER")));
    when(userStatusCatalogRepository.findByCode("ACTIVE")).thenReturn(Optional.of(active()));
    when(appUserRepository.save(any(AppUser.class))).thenReturn(user(10L));
    when(roleRepository.findByCode("ROLE_CUSTOMER")).thenReturn(Optional.of(role("ROLE_CUSTOMER")));
    when(userRoleRepository.saveAll(any(Iterable.class))).thenReturn(List.of());
    when(notificationChannelCatalogRepository.findByCode("WHATSAPP"))
        .thenReturn(Optional.of(new NotificationChannelCatalog()));
    when(customerProfileRepository.save(any(CustomerProfile.class)))
        .thenThrow(new RuntimeException("db down"));

    UserCreateRequest request =
        new UserCreateRequest(
            "a@mail.com",
            "clave123",
            "A",
            "B",
            null,
            null,
            "CUSTOMER",
            "ACTIVE",
            Set.of("ROLE_CUSTOMER"));

    assertThatThrownBy(() -> service.createUser(request, 20L, "trace"))
        .isInstanceOf(BusinessException.class)
        .hasMessageContaining("profile");
  }

  @Test
  void createUser_unknownUserType_throwsBusinessException() {
    when(appUserRepository.findByEmailIgnoreCase("a@mail.com")).thenReturn(Optional.empty());
    when(passwordEncoder.encode("clave123")).thenReturn("hash");
    when(userTypeCatalogRepository.findByCode("MAGIC")).thenReturn(Optional.of(userType("MAGIC")));
    when(userStatusCatalogRepository.findByCode("ACTIVE")).thenReturn(Optional.of(active()));
    when(appUserRepository.save(any(AppUser.class))).thenReturn(user(10L));
    when(roleRepository.findByCode("ROLE_CUSTOMER")).thenReturn(Optional.of(role("ROLE_CUSTOMER")));
    when(userRoleRepository.saveAll(any(Iterable.class))).thenReturn(List.of());

    UserCreateRequest request =
        new UserCreateRequest(
            "a@mail.com",
            "clave123",
            "A",
            "B",
            null,
            null,
            "MAGIC",
            "ACTIVE",
            Set.of("ROLE_CUSTOMER"));

    assertThatThrownBy(() -> service.createUser(request, 20L, "trace"))
        .isInstanceOf(BusinessException.class);
  }

  @Test
  void listUsers_mapsEachUser() {
    AppUser u1 = user(1L);
    AppUser u2 = user(2L);
    when(appUserRepository.findAll()).thenReturn(List.of(u1, u2));
    when(userRoleRepository.findByUserUserId(1L)).thenReturn(List.of());
    when(userRoleRepository.findByUserUserId(2L)).thenReturn(List.of());
    when(userMapper.toResponse(any(AppUser.class), any(Set.class), any(HashMap.class)))
        .thenReturn(UserResponse.builder().userId(1L).build())
        .thenReturn(UserResponse.builder().userId(2L).build());

    var result = service.listUsers();

    assertThat(result).hasSize(2);
    assertThat(result.get(0).userId()).isEqualTo(1L);
    assertThat(result.get(1).userId()).isEqualTo(2L);
  }

  @Test
  void getUser_existingUser_returnsMapped() {
    AppUser existing = user(3L);
    when(appUserRepository.findById(3L)).thenReturn(Optional.of(existing));
    when(userRoleRepository.findByUserUserId(3L)).thenReturn(List.of());
    when(userMapper.toResponse(any(AppUser.class), any(Set.class), any(HashMap.class)))
        .thenReturn(UserResponse.builder().userId(3L).build());

    UserResponse result = service.getUser(3L);

    assertThat(result.userId()).isEqualTo(3L);
  }

  @Test
  void getUser_missingUser_throwsNotFound() {
    when(appUserRepository.findById(99L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.getUser(99L)).isInstanceOf(ResourceNotFoundException.class);
  }

  @Test
  void updateUser_adminUpdate_appliesActive() {
    AppUser existing = user(4L);
    existing.setActive(true);
    when(appUserRepository.findById(4L)).thenReturn(Optional.of(existing));
    when(appUserRepository.save(any(AppUser.class))).thenReturn(existing);
    when(userRoleRepository.findByUserUserId(4L)).thenReturn(List.of());
    when(userStatusCatalogRepository.findByCode("INACTIVE")).thenReturn(Optional.of(inactive()));
    when(userMapper.toResponse(any(AppUser.class), any(Set.class), any(HashMap.class)))
        .thenReturn(UserResponse.builder().userId(4L).build());

    UserUpdateRequest request = new UserUpdateRequest("Nuevo", "Apellido", null, null, false);

    service.updateUser(4L, request, 30L, true, "trace");

    assertThat(existing.getFirstName()).isEqualTo("Nuevo");
    assertThat(existing.getActive()).isFalse();
    verify(auditService)
        .log(
            org.mockito.ArgumentMatchers.eq(30L),
            org.mockito.ArgumentMatchers.eq(null),
            org.mockito.ArgumentMatchers.eq(4L),
            org.mockito.ArgumentMatchers.eq(null),
            org.mockito.ArgumentMatchers.eq(null),
            org.mockito.ArgumentMatchers.eq("app_user"),
            org.mockito.ArgumentMatchers.eq(4L),
            org.mockito.ArgumentMatchers.eq("USER.UPDATE"),
            any(),
            org.mockito.ArgumentMatchers.eq(null),
            org.mockito.ArgumentMatchers.eq("user4@mail.com"));
  }

  @Test
  void updateUser_nonAdmin_doesNotApplyActive() {
    AppUser existing = user(4L);
    existing.setActive(true);
    when(appUserRepository.findById(4L)).thenReturn(Optional.of(existing));
    when(appUserRepository.save(any(AppUser.class))).thenReturn(existing);
    when(userRoleRepository.findByUserUserId(4L)).thenReturn(List.of());
    when(userMapper.toResponse(any(AppUser.class), any(Set.class), any(HashMap.class)))
        .thenReturn(UserResponse.builder().userId(4L).build());

    UserUpdateRequest request = new UserUpdateRequest("Nuevo", "Apellido", null, null, false);

    service.updateUser(4L, request, 30L, false, "trace");

    assertThat(existing.getActive()).isTrue();
  }

  @Test
  void updateUser_missingUser_throwsNotFound() {
    when(appUserRepository.findById(99L)).thenReturn(Optional.empty());

    UserUpdateRequest request = new UserUpdateRequest("A", "B", null, null, null);

    assertThatThrownBy(() -> service.updateUser(99L, request, 30L, true, "trace"))
        .isInstanceOf(ResourceNotFoundException.class);
  }

  @Test
  void assignRoles_success_replacesRolesAndInvalidatesSessions() {
    AppUser existing = user(5L);
    Role customerRole = role("ROLE_CUSTOMER");
    when(appUserRepository.findById(5L)).thenReturn(Optional.of(existing));
    when(roleRepository.findByCode("ROLE_CUSTOMER")).thenReturn(Optional.of(customerRole));
    when(userRoleRepository.saveAll(any(Iterable.class))).thenReturn(List.of());
    when(userRoleRepository.findByUserUserId(5L)).thenReturn(List.of(userRole(customerRole)));
    when(userMapper.toResponse(any(AppUser.class), any(Set.class), any(HashMap.class)))
        .thenReturn(UserResponse.builder().userId(5L).build());

    UserRoleAssignRequest request = new UserRoleAssignRequest(Set.of("ROLE_CUSTOMER"));

    service.assignRoles(5L, request, 30L, "trace");

    verify(userRoleRepository).deleteByUserUserId(5L);
    verify(tokenSessionService).invalidateUserSessions(5L);
    verify(auditService)
        .log(
            org.mockito.ArgumentMatchers.eq(30L),
            org.mockito.ArgumentMatchers.eq(null),
            org.mockito.ArgumentMatchers.eq(5L),
            org.mockito.ArgumentMatchers.eq(null),
            org.mockito.ArgumentMatchers.eq(null),
            org.mockito.ArgumentMatchers.eq("user_role"),
            org.mockito.ArgumentMatchers.eq(5L),
            org.mockito.ArgumentMatchers.eq("USER.ROLES_UPDATED"),
            any(),
            org.mockito.ArgumentMatchers.eq(null),
            org.mockito.ArgumentMatchers.eq(Set.of("ROLE_CUSTOMER")));
  }

  @Test
  void assignRoles_nonAdminAssignsAdminRole_throwsForbidden() {
    when(appUserRepository.findById(5L)).thenReturn(Optional.of(user(5L)));
    when(userRoleRepository.findByUserUserId(30L)).thenReturn(List.of());

    UserRoleAssignRequest request = new UserRoleAssignRequest(Set.of("ROLE_ADMIN"));

    assertThatThrownBy(() -> service.assignRoles(5L, request, 30L, "trace"))
        .isInstanceOf(ForbiddenException.class);

    verify(userRoleRepository, never()).deleteByUserUserId(5L);
  }

  @Test
  void assignRoles_roleNotFound_throwsNotFound() {
    when(appUserRepository.findById(5L)).thenReturn(Optional.of(user(5L)));
    when(roleRepository.findByCode("ROLE_MISSING")).thenReturn(Optional.empty());

    UserRoleAssignRequest request = new UserRoleAssignRequest(Set.of("ROLE_MISSING"));

    assertThatThrownBy(() -> service.assignRoles(5L, request, 30L, "trace"))
        .isInstanceOf(ResourceNotFoundException.class)
        .hasMessageContaining("Role not found");

    verify(userRoleRepository).deleteByUserUserId(5L);
  }

  @Test
  void updateProfile_therapist_success() {
    AppUser therapist = user(7L);
    therapist.getUserType().setCode("THERAPIST");
    TherapistProfile profile = new TherapistProfile();
    when(appUserRepository.findById(7L)).thenReturn(Optional.of(therapist));
    when(therapistProfileRepository.findByUserUserId(7L)).thenReturn(profile);
    when(therapistProfileRepository.save(any(TherapistProfile.class))).thenReturn(profile);
    when(userRoleRepository.findByUserUserId(7L)).thenReturn(List.of());
    when(userMapper.toResponse(any(AppUser.class), any(Set.class), any(HashMap.class)))
        .thenReturn(UserResponse.builder().userId(7L).build());

    TherapistProfileRequest request =
        new TherapistProfileRequest(7L, "LIC-123", true, true, 15.0, "MXN", 5, "bio", false);

    service.updateProfile(7L, request, 30L, true, "trace");

    verify(therapistProfileRepository).save(profile);
    assertThat(profile.getProfessionalLicense()).isEqualTo("LIC-123");
    assertThat(profile.getBaseCurrencyCode()).isEqualTo("MXN");
    verify(auditService)
        .log(
            org.mockito.ArgumentMatchers.eq(30L),
            org.mockito.ArgumentMatchers.eq(null),
            org.mockito.ArgumentMatchers.eq(7L),
            org.mockito.ArgumentMatchers.eq(null),
            org.mockito.ArgumentMatchers.eq(null),
            org.mockito.ArgumentMatchers.eq("app_user"),
            org.mockito.ArgumentMatchers.eq(7L),
            org.mockito.ArgumentMatchers.eq("USER_PROFILE_UPDATE_FAILED"),
            any(),
            org.mockito.ArgumentMatchers.eq(null),
            org.mockito.ArgumentMatchers.eq(request));
  }

  @Test
  void updateProfile_therapistWrongUserType_throwsBusinessException() {
    AppUser customer = user(8L);
    customer.getUserType().setCode("CUSTOMER");
    when(appUserRepository.findById(8L)).thenReturn(Optional.of(customer));

    TherapistProfileRequest request =
        new TherapistProfileRequest(8L, "LIC", true, true, 15.0, "MXN", 5, "bio", true);

    assertThatThrownBy(() -> service.updateProfile(8L, request, 30L, true, "trace"))
        .isInstanceOf(BusinessException.class)
        .hasMessageContaining("profile");

    verify(therapistProfileRepository, never()).save(any());
  }

  @Test
  void updateProfile_therapistProfileMissing_throwsNotFound() {
    AppUser therapist = user(9L);
    therapist.getUserType().setCode("THERAPIST");
    when(appUserRepository.findById(9L)).thenReturn(Optional.of(therapist));
    when(therapistProfileRepository.findByUserUserId(9L)).thenReturn(null);

    TherapistProfileRequest request =
        new TherapistProfileRequest(9L, "LIC", true, true, 15.0, "MXN", 5, "bio", true);

    assertThatThrownBy(() -> service.updateProfile(9L, request, 30L, true, "trace"))
        .isInstanceOf(ResourceNotFoundException.class)
        .hasMessageContaining("Therapist profile not found");
  }

  @Test
  void updateProfile_customer_success() {
    AppUser customer = user(6L);
    customer.getUserType().setCode("CUSTOMER");
    CustomerProfile profile = new CustomerProfile();
    NotificationChannelCatalog channel = new NotificationChannelCatalog();
    channel.setCode("WHATSAPP");
    when(appUserRepository.findById(6L)).thenReturn(Optional.of(customer));
    when(customerProfileRepository.findByUserUserId(6L)).thenReturn(profile);
    when(notificationChannelCatalogRepository.findById(3L)).thenReturn(Optional.of(channel));
    when(customerProfileRepository.save(any(CustomerProfile.class))).thenReturn(profile);
    when(userRoleRepository.findByUserUserId(6L)).thenReturn(List.of());
    when(userMapper.toResponse(any(AppUser.class), any(Set.class), any(HashMap.class)))
        .thenReturn(UserResponse.builder().userId(6L).build());

    CustomerProfileRequest request = new CustomerProfileRequest(3L, "Maria", "555", "ninguna");

    service.updateProfile(6L, request, 30L, false, "trace");

    assertThat(profile.getPreferredNotificationChannel().getCode()).isEqualTo("WHATSAPP");
    assertThat(profile.getEmergencyContactName()).isEqualTo("Maria");
  }

  @Test
  void updateProfile_customerChannelNotFound_throwsNotFound() {
    AppUser customer = user(6L);
    customer.getUserType().setCode("CUSTOMER");
    when(appUserRepository.findById(6L)).thenReturn(Optional.of(customer));
    when(customerProfileRepository.findByUserUserId(6L)).thenReturn(new CustomerProfile());
    when(notificationChannelCatalogRepository.findById(77L)).thenReturn(Optional.empty());

    CustomerProfileRequest request = new CustomerProfileRequest(77L, "Maria", "555", "ninguna");

    assertThatThrownBy(() -> service.updateProfile(6L, request, 30L, false, "trace"))
        .isInstanceOf(ResourceNotFoundException.class)
        .hasMessageContaining("channel");
  }

  private AppUser user(Long id) {
    AppUser user = new AppUser();
    user.setUserId(id);
    user.setEmail("user" + id + "@mail.com");
    user.setUserType(userType("CUSTOMER"));
    user.setActive(true);
    return user;
  }

  private UserTypeCatalog userType(String code) {
    UserTypeCatalog type = new UserTypeCatalog();
    type.setCode(code);
    return type;
  }

  private UserStatusCatalog active() {
    UserStatusCatalog status = new UserStatusCatalog();
    status.setCode("ACTIVE");
    return status;
  }

  private UserStatusCatalog inactive() {
    UserStatusCatalog status = new UserStatusCatalog();
    status.setCode("INACTIVE");
    return status;
  }

  private Role role(String code) {
    Role role = new Role();
    role.setCode(code);
    return role;
  }

  private UserRole userRole(Role role) {
    UserRole userRole = new UserRole();
    userRole.setRole(role);
    return userRole;
  }
}
