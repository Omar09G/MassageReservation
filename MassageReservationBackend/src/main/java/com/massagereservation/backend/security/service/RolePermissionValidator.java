package com.massagereservation.backend.security.service;

import com.massagereservation.backend.entity.AppUser;
import com.massagereservation.backend.exception.InvalidTokenException;
import com.massagereservation.backend.exception.UnauthorizedException;
import com.massagereservation.backend.repository.AppUserRepository;
import com.massagereservation.backend.repository.UserRoleRepository;
import com.massagereservation.backend.security.jwt.JwtClaims;
import com.massagereservation.backend.util.GenericMessageCodeError;
import java.util.Objects;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RolePermissionValidator {

  private final AppUserRepository appUserRepository;
  private final UserRoleRepository userRoleRepository;

  @Transactional(readOnly = true)
  public AppUser validateUserAndRoles(JwtClaims claims) {

    if (claims.userId() == null || claims.roles() == null || claims.permissions() == null) {
      throw new InvalidTokenException(GenericMessageCodeError.JWT_MISSING_REQUIRED_INFORMATION);
    }

    if (!appUserRepository.existsByUserIdAndActiveTrue(claims.userId())) {
      throw new UnauthorizedException(GenericMessageCodeError.JWT_USER_NOT_ACTIVE);
    }

    if (claims.userId() == null) {
      throw new InvalidTokenException(GenericMessageCodeError.JWT_MISSING_USER_ID);
    }

    AppUser user =
        appUserRepository
            .findById(Objects.requireNonNull(claims.userId()))
            .filter(listUser -> listUser.getActive())
            .orElseThrow(
                () ->
                    new UnauthorizedException(GenericMessageCodeError.JWT_USER_NOT_ACTIVE_MESSAGE));

    if (!userRoleRepository.existsByUserUserId(user.getUserId())) {
      throw new InvalidTokenException(GenericMessageCodeError.JWT_USER_NO_ROLES_ASSIGNED);
    }

    Set<String> rolesInDb =
        userRoleRepository.findByUserUserId(user.getUserId()).stream()
            .map(listRole -> listRole.getRole())
            .map(role -> role.getCode())
            .collect(java.util.stream.Collectors.toSet());

    Set<String> permissionsInDb = userRoleRepository.findPermissionsByUserId(user.getUserId());
    if (!rolesInDb.equals(claims.roles()) || !permissionsInDb.equals(claims.permissions())) {
      throw new InvalidTokenException(GenericMessageCodeError.JWT_ROLES_PERMISSIONS_MISMATCH);
    }

    return user;
  }
}
