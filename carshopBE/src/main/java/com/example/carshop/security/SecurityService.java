package com.example.carshop.security;

import java.util.Optional;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.FactorGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import com.example.carshop.domain.dto.CurrentUserDto;

/**
 * Answers questions about the user of the current request. {@link RequiresRole} refers to this bean
 * by name, hence the explicit one.
 */
@Service("securityService")
public class SecurityService {

  /** Whether the current request belongs to a logged-in user with the given role. */
  public boolean hasRole(String role) {
    return loggedInUser().map(Authentication::getAuthorities).stream()
        .flatMap(authorities -> authorities.stream().map(GrantedAuthority::getAuthority))
        .anyMatch(role::equals);
  }

  public boolean isManager() {
    return hasRole(Roles.MANAGE_CARS);
  }

  /**
   * The logged-in user with their roles, empty for anonymous visitors. Without the {@code FACTOR_*}
   * authorities Spring Security adds for the way the user logged in.
   */
  public Optional<CurrentUserDto> currentUser() {
    return loggedInUser().map(authentication -> new CurrentUserDto(authentication.getName(),
        authentication.getAuthorities().stream()
            .filter(authority -> !(authority instanceof FactorGrantedAuthority))
            .map(GrantedAuthority::getAuthority).sorted().toList()));
  }

  private static Optional<Authentication> loggedInUser() {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    if (authentication == null || !authentication.isAuthenticated()
        || authentication instanceof AnonymousAuthenticationToken) {
      return Optional.empty();
    }
    return Optional.of(authentication);
  }
}
