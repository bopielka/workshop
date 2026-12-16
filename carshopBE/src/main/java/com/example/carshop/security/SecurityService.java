package com.example.carshop.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

/**
 * Answers questions about the user of the current request. {@link RequiresRole} refers to this bean
 * by name, hence the explicit one.
 */
@Service("securityService")
public class SecurityService {

  /** Whether the current request carries a valid access token with the given role. */
  public boolean hasRole(String role) {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    return authentication != null && authentication.isAuthenticated() && authentication
        .getAuthorities().stream().map(GrantedAuthority::getAuthority).anyMatch(role::equals);
  }

  public boolean isManager() {
    return hasRole(Roles.MANAGE_CARS);
  }
}
