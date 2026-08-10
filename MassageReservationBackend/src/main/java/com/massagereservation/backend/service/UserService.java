package com.massagereservation.backend.service;

import com.massagereservation.backend.dto.request.UserCreateRequest;
import com.massagereservation.backend.dto.request.UserRoleAssignRequest;
import com.massagereservation.backend.dto.request.UserUpdateRequest;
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
}
