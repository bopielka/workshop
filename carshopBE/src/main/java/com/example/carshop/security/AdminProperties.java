package com.example.carshop.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;

/**
 * The only account of the application: the administrator who manages the listings. Set with
 * {@code ADMIN_USERNAME} and {@code ADMIN_PASSWORD}; the application does not start without them,
 * or with a password shorter than 12 characters. {@code allowWeakPassword} lifts the length limit
 * for admin / admin on localhost; never set it on a server.
 */
@Validated
@ConfigurationProperties("app.admin")
public record AdminProperties(@NotBlank String username, @NotBlank String password,
    boolean allowWeakPassword) {

  @AssertTrue(message = "the administrator's password needs at least 12 characters")
  public boolean isPasswordLongEnough() {
    return allowWeakPassword || password == null || password.length() >= 12;
  }
}
