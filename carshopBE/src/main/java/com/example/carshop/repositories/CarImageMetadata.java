package com.example.carshop.repositories;

/** Image row without the binary data – used for listings so photos are not read from the DB. */
public record CarImageMetadata(Long id, Long carId, String filename, String contentType, long size,
    boolean isMain) {
}
