package com.massagereservation.backend.security.service;

import java.util.Objects;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.massagereservation.backend.entity.AppUser;
import com.massagereservation.backend.exception.InvalidTokenException;
import com.massagereservation.backend.exception.UnauthorizedException;
import com.massagereservation.backend.repository.AppUserRepository;
import com.massagereservation.backend.repository.UserRoleRepository;
import com.massagereservation.backend.security.jwt.JwtClaims;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class RolePermissionValidator {

    private final AppUserRepository appUserRepository;
    private final UserRoleRepository userRoleRepository;

    @Transactional(readOnly = true)
    public AppUser validateUserAndRoles(JwtClaims claims) {

        if (claims.userId() == null || claims.roles() == null || claims.permissions() == null) {
            throw new InvalidTokenException("El JWT no contiene la información necesaria");
        }

        if (!appUserRepository.existsByUserIdAndActiveTrue(claims.userId())) {
            throw new UnauthorizedException("El usuario del JWT no está activo o no existe");
        }

        if (claims.userId() == null) {
            throw new InvalidTokenException("El JWT no contiene el ID de usuario");
        }

        AppUser user = appUserRepository.findById(Objects.requireNonNull(claims.userId()))
                .filter(listUser -> listUser.getActive())
                .orElseThrow(() -> new UnauthorizedException("El usuario del JWT no está activo"));

        if (!userRoleRepository.existsByUserUserId(user.getUserId())) {
            throw new InvalidTokenException("El usuario del JWT no tiene roles asignados");
        }

        Set<String> rolesInDb = userRoleRepository.findByUserUserId(user.getUserId()).stream()
                .map(listRole -> listRole.getRole())
                .map(role -> role.getCode())
                .collect(java.util.stream.Collectors.toSet());

        Set<String> permissionsInDb = userRoleRepository.findPermissionsByUserId(user.getUserId());
        if (!rolesInDb.equals(claims.roles()) || !permissionsInDb.equals(claims.permissions())) {
            throw new InvalidTokenException("El JWT no coincide con los roles/permisos actuales en base de datos");
        }

        return user;
    }
}
