package com.massagereservation.backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.massagereservation.backend.controller.support.ControllerSliceTestSupport;
import com.massagereservation.backend.controller.support.MethodSecurityTestConfig;
import com.massagereservation.backend.controller.support.WithAuthenticatedUser;
import com.massagereservation.backend.dto.request.CustomerProfileRequest;
import com.massagereservation.backend.dto.request.TherapistProfileRequest;
import com.massagereservation.backend.dto.response.UserResponse;
import com.massagereservation.backend.security.filter.JwtAuthenticationFilter;
import com.massagereservation.backend.service.UserService;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(
    controllers = UserController.class,
    excludeFilters =
        @ComponentScan.Filter(
            type = FilterType.ASSIGNABLE_TYPE,
            classes = JwtAuthenticationFilter.class))
@Import(MethodSecurityTestConfig.class)
class UserControllerTest extends ControllerSliceTestSupport {

  @Autowired private MockMvc mockMvc;

  @MockBean private UserService userService;

  private UserResponse user() {
    return UserResponse.builder()
        .userId(1L)
        .email("jane@example.com")
        .firstName("Jane")
        .lastName("Smith")
        .userTypeCode("CUSTOMER")
        .userStatusCode("ACTIVE")
        .active(true)
        .roles(Set.of("CUSTOMER"))
        .details(new HashMap<>())
        .build();
  }

  @Test
  @WithAuthenticatedUser(
      authorities = {"ADMIN.MANAGE_ALL"},
      permissions = {"ADMIN.MANAGE_ALL"})
  void createReturnsCreatedUser() throws Exception {
    when(userService.createUser(any(), any(Long.class), any())).thenReturn(user());

    mockMvc
        .perform(
            post("/api/v1/users")
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "email":"jane@example.com",
                      "password":"password123",
                      "firstName":"Jane",
                      "lastName":"Smith",
                      "userTypeCode":"CUSTOMER",
                      "userStatusCode":"ACTIVE",
                      "roleCodes":["CUSTOMER"]
                    }
                    """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.message").value("User created"))
        .andExpect(jsonPath("$.data.userId").value(1))
        .andExpect(jsonPath("$.data.email").value("jane@example.com"));
  }

  @Test
  @WithAuthenticatedUser(
      authorities = {"ADMIN.MANAGE_ALL"},
      permissions = {"ADMIN.MANAGE_ALL"})
  void createWithInvalidBodyReturnsBadRequest() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/users")
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "email":"jane@example.com",
                      "password":"password123",
                      "firstName":"",
                      "lastName":"Smith",
                      "userTypeCode":"CUSTOMER",
                      "userStatusCode":"ACTIVE",
                      "roleCodes":[]
                    }
                    """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.title").value("Datos de entrada inválidos"))
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.errors").isArray());
  }

  @Test
  @WithAuthenticatedUser(
      authorities = {"ADMIN.MANAGE_ALL"},
      permissions = {"ADMIN.MANAGE_ALL"})
  void listReturnsUsers() throws Exception {
    when(userService.listUsers()).thenReturn(List.of(user()));

    mockMvc
        .perform(get("/api/v1/users"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.message").value("Users consulted"))
        .andExpect(jsonPath("$.data[0].userId").value(1))
        .andExpect(jsonPath("$.data[0].firstName").value("Jane"));
  }

  @Test
  @WithAuthenticatedUser(userId = 1)
  void getOwnUserReturnsUser() throws Exception {
    when(userService.getUser(1L)).thenReturn(user());

    mockMvc
        .perform(get("/api/v1/users/1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.message").value("User consulted"))
        .andExpect(jsonPath("$.data.userId").value(1))
        .andExpect(jsonPath("$.data.userTypeCode").value("CUSTOMER"));
  }

  @Test
  @WithAuthenticatedUser(userId = 1)
  void updateOwnUserReturnsUpdatedUser() throws Exception {
    when(userService.updateUser(any(Long.class), any(), any(Long.class), anyBoolean(), any()))
        .thenReturn(user());

    mockMvc
        .perform(
            put("/api/v1/users/1")
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"firstName":"Jane","lastName":"Doe","active":true}
                    """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.message").value("User updated"))
        .andExpect(jsonPath("$.data.lastName").value("Smith"));
  }

  @Test
  @WithAuthenticatedUser(
      authorities = {"ADMIN.MANAGE_ALL"},
      permissions = {"ADMIN.MANAGE_ALL"})
  void assignRolesReturnsUpdatedUser() throws Exception {
    when(userService.assignRoles(any(Long.class), any(), any(Long.class), any()))
        .thenReturn(user());

    mockMvc
        .perform(
            put("/api/v1/users/1/roles")
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"roleCodes":["CUSTOMER","THERAPIST"]}
                    """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.message").value("User roles updated"))
        .andExpect(jsonPath("$.data.userId").value(1));
  }

  @Test
  @WithAuthenticatedUser(
      authorities = {"ADMIN.MANAGE_ALL"},
      permissions = {"ADMIN.MANAGE_ALL"})
  void updateTherapistProfileReturnsUpdatedUser() throws Exception {
    when(userService.updateProfile(
            any(Long.class),
            any(TherapistProfileRequest.class),
            any(Long.class),
            anyBoolean(),
            any()))
        .thenReturn(user());

    mockMvc
        .perform(
            put("/api/v1/users/1/profile/therapist")
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "therapistUserId": 1,
                      "professionalLicense": "LIC-1",
                      "canHomeService": true,
                      "canLocalService": true,
                      "homeServiceExtraPct": 10.0,
                      "baseCurrencyCode": "USD",
                      "yearsOfExperience": 5,
                      "biography": "Experienced",
                      "approvalRequired": false
                    }
                    """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.message").value("User updated"))
        .andExpect(jsonPath("$.data.userId").value(1));
  }

  @Test
  @WithAuthenticatedUser(userId = 1)
  void updateOwnCustomerProfileReturnsUpdatedUser() throws Exception {
    when(userService.updateProfile(
            any(Long.class),
            any(CustomerProfileRequest.class),
            any(Long.class),
            anyBoolean(),
            any()))
        .thenReturn(user());

    mockMvc
        .perform(
            put("/api/v1/users/1/profile/customer")
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "preferredNotificationChannelId": 2,
                      "emergencyContactName": "Jane",
                      "emergencyContactPhone": "555-1234",
                      "medicalNotes": "None"
                    }
                    """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.message").value("User updated"))
        .andExpect(jsonPath("$.data.userId").value(1));
  }

  @Test
  @WithAuthenticatedUser(userId = 1)
  void accessOtherUserWithoutAdminReturnsForbidden() throws Exception {
    mockMvc.perform(get("/api/v1/users/99")).andExpect(status().isForbidden());
  }
}
