package com.example.carshop.domain.dto;

/**
 * Query parameters of {@code GET /cars}; each one left out does not filter. The ranges include
 * their ends.
 */
public record CarFilter(String search, Integer yearFrom, Integer yearTo, Integer mileageFrom,
    Integer mileageTo) {
}
