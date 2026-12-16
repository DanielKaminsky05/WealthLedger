package com.wealthledger.portfolio.common;

import java.util.List;
import org.springframework.data.domain.Page;

/**
 * Stable JSON shape for paginated list endpoints (avoids serializing Spring's PageImpl directly).
 */
public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
    public static <S, T> PageResponse<T> from(Page<S> page, java.util.function.Function<S, T> mapper) {
        return new PageResponse<>(
                page.map(mapper).getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages());
    }
}
