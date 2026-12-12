package com.example.app.common;

import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;

/** Transport shape for a page of results, so Spring's {@code Page} never reaches the API contract. */
public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages) {

    public static <E, T> PageResponse<T> of(Page<E> page, Function<E, T> mapper) {
        return new PageResponse<>(
                page.getContent().stream().map(mapper).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages());
    }
}
