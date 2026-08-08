package com.massagereservation.backend.security.service;

import java.util.Collection;
import java.util.Set;
import lombok.Builder;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

@Builder
public record AuthenticatedUser(
    Long userId,
    String email,
    String userType,
    String sessionId,
    Set<String> roles,
    Set<String> permissions,
    Collection<? extends GrantedAuthority> authorities,
    boolean enabled
) implements UserDetails {

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return "";
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }
}
