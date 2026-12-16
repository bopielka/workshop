package com.example.carshop.domain.dto;

import java.util.List;

import org.springframework.data.domain.Page;

public record PaginatedResponse<T>(int pageNumber, int pageSize, long totalRecordCount,
    int recordsPerPage, List<T> resources) {

  public static <T> PaginatedResponse<T> from(Page<T> page) {
    return new PaginatedResponse<>(page.getNumber(), page.getSize(), page.getTotalElements(),
        page.getNumberOfElements(), page.getContent());
  }
}
