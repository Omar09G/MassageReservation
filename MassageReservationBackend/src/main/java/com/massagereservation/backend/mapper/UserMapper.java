package com.massagereservation.backend.mapper;

import com.massagereservation.backend.dto.response.UserResponse;
import com.massagereservation.backend.entity.AppUser;
import java.util.HashMap;
import java.util.Set;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface UserMapper {

  @Mapping(target = "userId", source = "user.userId")
  @Mapping(target = "email", source = "user.email")
  @Mapping(target = "firstName", source = "user.firstName")
  @Mapping(target = "lastName", source = "user.lastName")
  @Mapping(target = "phoneNumber", source = "user.phoneNumber")
  @Mapping(target = "birthDate", source = "user.birthDate")
  @Mapping(target = "active", source = "user.active")
  @Mapping(target = "userTypeCode", source = "user.userType.code")
  @Mapping(target = "userStatusCode", source = "user.userStatus.code")
  @Mapping(target = "roles", source = "roleCodes")
  @Mapping(target = "details", source = "detailUser")
  UserResponse toResponse(AppUser user, Set<String> roleCodes, HashMap<String, String> detailUser);
}
