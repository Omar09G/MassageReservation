package com.massagereservation.backend.controller;

import com.massagereservation.backend.dto.common.ApiResponse;
import com.massagereservation.backend.dto.request.ChangePasswordRequest;
import com.massagereservation.backend.dto.request.LoginRequest;
import com.massagereservation.backend.dto.request.RefreshTokenRequest;
import com.massagereservation.backend.dto.request.RegisterRequest;
import com.massagereservation.backend.dto.response.LoginResponse;
import com.massagereservation.backend.service.auth.AuthService;
import com.massagereservation.backend.util.GenericMessageCode;
import com.massagereservation.backend.util.SecurityUtils;
import com.massagereservation.backend.util.TraceIdUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

  private final AuthService authService;

  @PostMapping("/register")
  public ApiResponse<LoginResponse> register(
      @Valid @RequestBody RegisterRequest request, HttpServletRequest httpRequest) {
    String traceId = TraceIdUtils.getOrCreate(httpRequest);
    return ApiResponse.success(
        GenericMessageCode.REGISTER_SUCCESS,
        authService.register(request, traceId, httpRequest.getRemoteAddr()),
        traceId);
  }

  @PostMapping("/login")
  public ApiResponse<LoginResponse> login(
      @Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
    String traceId = TraceIdUtils.getOrCreate(httpRequest);
    return ApiResponse.success(
        GenericMessageCode.LOGIN_SUCCESS,
        authService.login(request, traceId, httpRequest.getRemoteAddr()),
        traceId);
  }

  @PostMapping("/refresh")
  public ApiResponse<LoginResponse> refresh(
      @Valid @RequestBody RefreshTokenRequest request, HttpServletRequest httpRequest) {
    String traceId = TraceIdUtils.getOrCreate(httpRequest);
    return ApiResponse.success(
        GenericMessageCode.REFRESH_SUCCESS,
        authService.refresh(request, traceId, httpRequest.getRemoteAddr()),
        traceId);
  }

  @PostMapping("/logout")
  public ApiResponse<Void> logout(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
      HttpServletRequest httpRequest) {
    String traceId = TraceIdUtils.getOrCreate(httpRequest);
    String token =
        authorization != null && authorization.startsWith("Bearer ")
            ? authorization.substring(7)
            : "";
    authService.logout(token, traceId);
    return ApiResponse.success(GenericMessageCode.LOGOUT_SUCCESS, null, traceId);
  }

  @PostMapping("/change-password")
  public ApiResponse<Void> changePassword(
      @Valid @RequestBody ChangePasswordRequest request, HttpServletRequest httpRequest) {
    String traceId = TraceIdUtils.getOrCreate(httpRequest);
    authService.changePassword(SecurityUtils.currentUser().userId(), request, traceId);
    return ApiResponse.success(GenericMessageCode.PASSWORD_CHANGED, null, traceId);
  }
}
