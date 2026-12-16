package com.example.carshop.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * The only account of the application: the administrator who manages the listings. Set with
 * {@code ADMIN_USERNAME} and {@code ADMIN_PASSWORD}; the application does not start without them.
 */
@Validated
@ConfigurationProperties("app.admin")
public record AdminProperties(@NotBlank String username,
    @NotBlank @Size(min = 12) String password) {
}
