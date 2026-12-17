package com.example.carshop.domain.dto;

/**
 * Body of {@code GET /cars/ranges}: the span of the published cars, the bounds of the list's
 * filters. All null when nothing is published.
 */
public record CarRangesDto(Integer minYear, Integer maxYear, Integer minMileage,
    Integer maxMileage) {
}
