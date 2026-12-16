package com.example.carshop.domain.dto;

import java.util.List;

/** The logged-in user as the frontend sees it. */
public record CurrentUserDto(String username, List<String> roles) {
}
