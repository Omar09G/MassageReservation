package com.massagereservation.backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.massagereservation.backend.controller.support.ControllerSliceTestSupport;
import com.massagereservation.backend.controller.support.MethodSecurityTestConfig;
import com.massagereservation.backend.controller.support.WithAuthenticatedUser;
import com.massagereservation.backend.dto.request.ChangePasswordRequest;
import com.massagereservation.backend.dto.request.LoginRequest;
import com.massagereservation.backend.dto.request.RefreshTokenRequest;
import com.massagereservation.backend.dto.request.RegisterRequest;
import com.massagereservation.backend.dto.response.LoginResponse;
import com.massagereservation.backend.security.filter.JwtAuthenticationFilter;
import com.massagereservation.backend.service.auth.AuthService;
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
    controllers = AuthController.class,
    excludeFilters =
        @ComponentScan.Filter(
            type = FilterType.ASSIGNABLE_TYPE,
            classes = JwtAuthenticationFilter.class))
@Import(MethodSecurityTestConfig.class)
class AuthControllerTest extends ControllerSliceTestSupport {

  @Autowired private MockMvc mockMvc;

  @MockBean private AuthService authService;

  private LoginResponse loginResponse() {
    return LoginResponse.builder()
        .accessToken("access-token")
        .refreshToken("refresh-token")
        .userId(1L)
        .email("test@example.com")
        .userType("CUSTOMER")
        .roles(Set.of("CUSTOMER"))
        .permissions(Set.of("RESERVATIONS.CREATE"))
        .build();
  }

  @Test
  @WithAuthenticatedUser
  void registerReturnsLoginResponse() throws Exception {
    when(authService.register(any(RegisterRequest.class), anyString(), anyString()))
        .thenReturn(loginResponse());

    mockMvc
        .perform(
            post("/api/v1/auth/register")
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "email":"new@example.com",
                      "password":"password123",
                      "firstName":"John",
                      "lastName":"Doe"
                    }
                    """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.message").value("Register successful"))
        .andExpect(jsonPath("$.data.accessToken").value("access-token"))
        .andExpect(jsonPath("$.data.userId").value(1));

    verify(authService).register(any(RegisterRequest.class), anyString(), anyString());
  }

  @Test
  @WithAuthenticatedUser
  void registerWithInvalidBodyReturnsBadRequest() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/auth/register")
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"email":"not-an-email","password":"short","firstName":"","lastName":""}
                    """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.title").value("Datos de entrada inválidos"))
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.errors").isArray());
  }

  @Test
  @WithAuthenticatedUser
  void loginReturnsLoginResponse() throws Exception {
    when(authService.login(any(LoginRequest.class), anyString(), anyString()))
        .thenReturn(loginResponse());

    mockMvc
        .perform(
            post("/api/v1/auth/login")
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"email":"test@example.com","password":"password123"}
                    """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.message").value("Login successful"))
        .andExpect(jsonPath("$.data.refreshToken").value("refresh-token"))
        .andExpect(jsonPath("$.data.userType").value("CUSTOMER"));
  }

  @Test
  @WithAuthenticatedUser
  void refreshReturnsLoginResponse() throws Exception {
    when(authService.refresh(any(RefreshTokenRequest.class), anyString(), anyString()))
        .thenReturn(loginResponse());

    mockMvc
        .perform(
            post("/api/v1/auth/refresh")
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"refreshToken":"some-refresh-token"}
                    """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.message").value("Refresh successful"))
        .andExpect(jsonPath("$.data.accessToken").value("access-token"));
  }

  @Test
  @WithAuthenticatedUser
  void logoutReturnsSuccess() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/auth/logout")
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .header("Authorization", "Bearer token-value"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.message").value("Logout successful"))
        .andExpect(jsonPath("$.data").doesNotExist());

    verify(authService).logout(eq("token-value"), anyString());
  }

  @Test
  @WithAuthenticatedUser
  void changePasswordReturnsSuccess() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/auth/change-password")
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"currentPassword":"old-pass","newPassword":"new-password"}
                    """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.message").value("Password changed successfully"));

    verify(authService).changePassword(eq(1L), any(ChangePasswordRequest.class), anyString());
  }
}
