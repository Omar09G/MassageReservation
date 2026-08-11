package com.massagereservation.backend.controller;

import com.massagereservation.backend.dto.common.ApiResponse;
import com.massagereservation.backend.dto.request.*;
import com.massagereservation.backend.dto.response.UserResponse;
import com.massagereservation.backend.service.UserService;
import com.massagereservation.backend.util.GenericMessageCode;
import com.massagereservation.backend.util.SecurityUtils;
import com.massagereservation.backend.util.TraceIdUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

  private final UserService userService;

  @PreAuthorize("hasAuthority('ADMIN.MANAGE_ALL')")
  @PostMapping
  public ApiResponse<UserResponse> create(
      @Valid @RequestBody UserCreateRequest request, HttpServletRequest httpRequest) {
    String traceId = TraceIdUtils.getOrCreate(httpRequest);
    return ApiResponse.success(
        GenericMessageCode.USER_CREATED,
        userService.createUser(request, SecurityUtils.currentUser().userId(), traceId),
        traceId);
  }

  @PreAuthorize("hasAuthority('ADMIN.MANAGE_ALL')")
  @GetMapping
  public ApiResponse<List<UserResponse>> list(HttpServletRequest httpRequest) {
    String traceId = TraceIdUtils.getOrCreate(httpRequest);
    return ApiResponse.success(
        GenericMessageCode.USERS_CONSULTED, userService.listUsers(), traceId);
  }

  @PreAuthorize("hasAuthority('ADMIN.MANAGE_ALL') or #userId == authentication.principal.userId")
  @GetMapping("/{userId}")
  public ApiResponse<UserResponse> get(
      @PathVariable("userId") Long userId, HttpServletRequest httpRequest) {
    String traceId = TraceIdUtils.getOrCreate(httpRequest);
    return ApiResponse.success(
        GenericMessageCode.USER_CONSULTED, userService.getUser(userId), traceId);
  }

  @PreAuthorize("hasAuthority('ADMIN.MANAGE_ALL') or #userId == authentication.principal.userId")
  @PutMapping("/{userId}")
  public ApiResponse<UserResponse> update(
      @PathVariable("userId") Long userId,
      @Valid @RequestBody UserUpdateRequest request,
      HttpServletRequest httpRequest) {
    String traceId = TraceIdUtils.getOrCreate(httpRequest);
    boolean admin = SecurityUtils.currentUser().permissions().contains("ADMIN.MANAGE_ALL");
    return ApiResponse.success(
        GenericMessageCode.USER_UPDATED,
        userService.updateUser(
            userId, request, SecurityUtils.currentUser().userId(), admin, traceId),
        traceId);
  }

  @PreAuthorize("hasAuthority('ADMIN.MANAGE_ALL')")
  @PutMapping("/{userId}/roles")
  public ApiResponse<UserResponse> assignRoles(
      @PathVariable("userId") Long userId,
      @Valid @RequestBody UserRoleAssignRequest request,
      HttpServletRequest httpRequest) {
    String traceId = TraceIdUtils.getOrCreate(httpRequest);
    return ApiResponse.success(
        GenericMessageCode.USER_ROLES_UPDATED,
        userService.assignRoles(userId, request, SecurityUtils.currentUser().userId(), traceId),
        traceId);
  }

  // Update if UserProfile = Therapist, then update the TherapistProfile as well
  @PreAuthorize("hasAuthority('ADMIN.MANAGE_ALL') or #userId == authentication.principal.userId")
  @PutMapping("/{userId}/profile/therapist")
  public ApiResponse<UserResponse> updateProfile(
      @PathVariable("userId") Long userId,
      @Valid @RequestBody TherapistProfileRequest request,
      HttpServletRequest httpRequest) {
    String traceId = TraceIdUtils.getOrCreate(httpRequest);
    boolean admin = SecurityUtils.currentUser().permissions().contains("ADMIN.MANAGE_ALL");
    return ApiResponse.success(
        GenericMessageCode.USER_UPDATED,
        userService.updateProfile(
            userId, request, SecurityUtils.currentUser().userId(), admin, traceId),
        traceId);
  }

  @PreAuthorize("hasAuthority('ADMIN.MANAGE_ALL') or #userId == authentication.principal.userId")
  @PutMapping("/{userId}/profile/customer")
  public ApiResponse<UserResponse> updateProfile(
      @PathVariable("userId") Long userId,
      @Valid @RequestBody CustomerProfileRequest request,
      HttpServletRequest httpRequest) {
    String traceId = TraceIdUtils.getOrCreate(httpRequest);
    boolean admin = SecurityUtils.currentUser().permissions().contains("ADMIN.MANAGE_ALL");
    return ApiResponse.success(
        GenericMessageCode.USER_UPDATED,
        userService.updateProfile(
            userId, request, SecurityUtils.currentUser().userId(), admin, traceId),
        traceId);
  }
}
