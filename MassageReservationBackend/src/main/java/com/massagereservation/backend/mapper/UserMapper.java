package com.massagereservation.backend.mapper;

import com.massagereservation.backend.dto.response.UserResponse;
import com.massagereservation.backend.entity.AppUser;
import java.util.Set;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface UserMapper {

    @Mapping(target = "userTypeCode", source = "user.userType.code")
    @Mapping(target = "userStatusCode", source = "user.userStatus.code")
    @Mapping(target = "roles", source = "roleCodes")
    UserResponse toResponse(AppUser user, Set<String> roleCodes);
}
