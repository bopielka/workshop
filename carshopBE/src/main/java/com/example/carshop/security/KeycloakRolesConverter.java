package com.example.carshop.security;

import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Maps Keycloak realm roles ({@code realm_access.roles}) and client roles
 * ({@code resource_access.*.roles}) to authorities named exactly like the role.
 */
public class KeycloakRolesConverter implements Converter<Jwt, Collection<GrantedAuthority>> {

  @Override
  public Collection<GrantedAuthority> convert(Jwt jwt) {
    Set<String> roles = new HashSet<>();
    addRoles(jwt.getClaimAsMap("realm_access"), roles);

    Map<String, Object> resourceAccess = jwt.getClaimAsMap("resource_access");
    if (resourceAccess != null) {
      for (Object client : resourceAccess.values()) {
        if (client instanceof Map<?, ?> clientAccess) {
          addRoles(clientAccess, roles);
        }
      }
    }

    return roles.stream().map(SimpleGrantedAuthority::new).collect(Collectors.toSet());
  }

  private static void addRoles(Map<?, ?> access, Set<String> roles) {
    if (access != null && access.get("roles") instanceof Collection<?> values) {
      values.forEach(role -> roles.add(String.valueOf(role)));
    }
  }
}
