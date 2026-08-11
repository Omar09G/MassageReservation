package com.massagereservation.backend.service;

import com.massagereservation.backend.dto.request.*;
import com.massagereservation.backend.dto.response.UserResponse;
import java.util.List;

public interface UserService {

  UserResponse createUser(UserCreateRequest request, Long actorUserId, String traceId);

  List<UserResponse> listUsers();

  UserResponse getUser(Long userId);

  UserResponse updateUser(
      Long userId,
      UserUpdateRequest request,
      Long actorUserId,
      boolean adminUpdate,
      String traceId);

  UserResponse assignRoles(
      Long userId, UserRoleAssignRequest request, Long actorUserId, String traceId);

  UserResponse updateProfile(
      Long userId,
      TherapistProfileRequest request,
      Long actorUserId,
      boolean adminUpdate,
      String traceId);

  UserResponse updateProfile(
      Long userId,
      CustomerProfileRequest request,
      Long actorUserId,
      boolean adminUpdate,
      String traceId);
}
