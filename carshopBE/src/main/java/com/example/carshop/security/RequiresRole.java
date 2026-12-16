package com.example.carshop.security;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.springframework.security.access.prepost.PreAuthorize;

/**
 * Allows the call only for a logged-in user with the given role. Without a login the response is
 * 401, logged in but without the role 403.
 *
 * <pre>
 * &#64;RequiresRole(Roles.MANAGE_CARS)
 * </pre>
 */
@Target({ ElementType.METHOD, ElementType.TYPE })
@Retention(RetentionPolicy.RUNTIME)
@Documented
@PreAuthorize("@securityService.hasRole('{value}')")
public @interface RequiresRole {

  /** Role name, see {@link Roles}. */
  String value();
}
