package com.example.carshop.controllers;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.carshop.domain.dto.CurrentUserDto;
import com.example.carshop.security.SecurityService;

/**
 * Who is logged in. Login and logout themselves are handled by Spring Security, see
 * {@code SecurityConfig}.
 */
@RestController
@RequestMapping("/auth")
public class AuthController {

  private final SecurityService securityService;

  public AuthController(SecurityService securityService) {
    this.securityService = securityService;
  }

  /** 200 with the user, or 204 for an anonymous visitor (also sets the XSRF-TOKEN cookie). */
  @GetMapping("/me")
  public ResponseEntity<CurrentUserDto> me() {
    return securityService.currentUser().map(ResponseEntity::ok)
        .orElseGet(() -> ResponseEntity.noContent().build());
  }
}
