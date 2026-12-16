package com.example.carshop.domain.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.NotNull;

/** Body of {@code PUT /cars/{id}/draft}: {@code {"isDraft": false}} publishes a draft. */
public record DraftStatusDto(@JsonProperty("isDraft") @NotNull Boolean isDraft) {
}
