package com.example.carshop.security;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityServiceTest {

  private final SecurityService securityService = new SecurityService();

  @AfterEach
  void clearContext() {
    SecurityContextHolder.clearContext();
  }

  private static void login(String... roles) {
    Jwt token = Jwt.withTokenValue("token").header("alg", "none").claim("sub", "user").build();
    SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(token,
        Stream.of(roles).map(SimpleGrantedAuthority::new).toList()));
  }

  @Test
  void managerRoleIsRecognised() {
    login(Roles.MANAGE_CARS, "offline_access");
    assertThat(securityService.isManager()).isTrue();
    assertThat(securityService.hasRole(Roles.MANAGE_CARS)).isTrue();
    assertThat(securityService.hasRole("admin")).isFalse();
  }

  @Test
  void userWithoutRoleIsNotManager() {
    login("offline_access");
    assertThat(securityService.isManager()).isFalse();
  }

  @Test
  void anonymousIsNotManager() {
    assertThat(securityService.isManager()).isFalse();
    SecurityContextHolder.getContext().setAuthentication(new AnonymousAuthenticationToken("key",
        "anonymous", List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS"))));
    assertThat(securityService.isManager()).isFalse();
  }
}
