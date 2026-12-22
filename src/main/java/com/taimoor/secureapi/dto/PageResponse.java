package com.taimoor.secureapi.dto;

import java.util.List;
import org.springframework.data.domain.Page;

/**
 * Stable pagination envelope. Clients can rely on these fields instead of
 * parsing Spring Data's default page JSON, which leaks internal details.
 */
public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {
    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isFirst(),
                page.isLast());
    }
}
