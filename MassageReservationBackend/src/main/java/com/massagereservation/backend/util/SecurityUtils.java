package com.massagereservation.backend.util;

import com.massagereservation.backend.exception.UnauthorizedException;
import com.massagereservation.backend.security.service.AuthenticatedUser;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static AuthenticatedUser currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthenticatedUser authenticatedUser)) {
            throw new UnauthorizedException("No existe un usuario autenticado");
        }
        return authenticatedUser;
    }
}
