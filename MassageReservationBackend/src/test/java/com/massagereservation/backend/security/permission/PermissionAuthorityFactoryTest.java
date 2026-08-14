package com.massagereservation.backend.security.permission;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

class PermissionAuthorityFactoryTest {

  private final PermissionAuthorityFactory factory = new PermissionAuthorityFactory();

  @Test
  void createAuthorities_combinesRolesAndPermissions() {
    var authorities =
        factory.createAuthorities(
            Set.of("ROLE_CUSTOMER", "ROLE_THERAPIST"), Set.of("AUTH.LOGIN", "USERS.VIEW_SELF"));

    assertThat(authorities)
        .containsExactlyInAnyOrder(
            new SimpleGrantedAuthority("ROLE_CUSTOMER"),
            new SimpleGrantedAuthority("ROLE_THERAPIST"),
            new SimpleGrantedAuthority("AUTH.LOGIN"),
            new SimpleGrantedAuthority("USERS.VIEW_SELF"));
  }

  @Test
  void createAuthorities_handlesEmptySets() {
    var authorities = factory.createAuthorities(Set.of(), Set.of());

    assertThat(authorities).isEmpty();
  }
}
