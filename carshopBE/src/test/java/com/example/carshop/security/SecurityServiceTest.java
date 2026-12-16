package com.example.carshop.security;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityServiceTest {

  private final SecurityService securityService = new SecurityService();

  @AfterEach
  void clearContext() {
    SecurityContextHolder.clearContext();
  }

  private static void login(String... roles) {
    SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken
        .authenticated("admin", null, Stream.of(roles).map(SimpleGrantedAuthority::new).toList()));
  }

  @Test
  void managerRoleIsRecognised() {
    login(Roles.MANAGE_CARS, "other");
    assertThat(securityService.isManager()).isTrue();
    assertThat(securityService.hasRole(Roles.MANAGE_CARS)).isTrue();
    assertThat(securityService.hasRole("admin")).isFalse();
    assertThat(securityService.currentUser()).hasValueSatisfying(user -> {
      assertThat(user.username()).isEqualTo("admin");
      assertThat(user.roles()).containsExactly(Roles.MANAGE_CARS, "other");
    });
  }

  @Test
  void userWithoutRoleIsNotManager() {
    login("other");
    assertThat(securityService.isManager()).isFalse();
  }

  @Test
  void anonymousIsNotManager() {
    assertThat(securityService.isManager()).isFalse();
    SecurityContextHolder.getContext().setAuthentication(new AnonymousAuthenticationToken("key",
        "anonymous", List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS"))));
    assertThat(securityService.isManager()).isFalse();
    assertThat(securityService.currentUser()).isEmpty();
  }
}
