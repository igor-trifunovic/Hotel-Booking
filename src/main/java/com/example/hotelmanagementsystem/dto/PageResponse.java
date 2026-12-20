package com.example.hotelmanagementsystem.dto;

import org.springframework.data.domain.Page;

import java.util.List;

// Stable JSON shape for paged endpoints. Spring Data's own Page serialization
// is not a documented contract and has changed between versions, so the API
// exposes this record instead of returning Page directly.
public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean last
) {
    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(
            page.getContent(),
            page.getNumber(),
            page.getSize(),
            page.getTotalElements(),
            page.getTotalPages(),
            page.isLast()
        );
    }
}
