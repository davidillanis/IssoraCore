package com.issora.core.infrastructure.graphql.dto;

import com.issora.core.infrastructure.util.EDirection;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Objects;
import java.util.Set;

public record PageRequestDTO(
        Integer page,
        Integer size,
        String sortBy,
        EDirection direction
) {
    private static final int DEFAULT_PAGE = 0;
    private static final int DEFAULT_SIZE = 10;
    private static final int MAX_SIZE = 100;

    public Pageable toPageable() {
        int validPage = (page == null || page < 0) ? DEFAULT_PAGE : page;
        int validSize = (size == null || size <= 0 || size > MAX_SIZE) ? DEFAULT_SIZE : size;

        if (sortBy == null || sortBy.isBlank()) {
            return PageRequest.of(validPage, validSize);
        }

        Sort.Direction sortDirection = parseDirection(direction);
        return PageRequest.of(validPage, validSize, Sort.by(sortDirection, sortBy));
    }

    /**
     * Builds a pageable with an inclusive maximum offset and an exact allowlist
     * of sort properties. Uses the same page and size defaults as {@link #toPageable()}.
     * A blank sort field requires no allowlist entry; all nonblank fields must match
     * exactly (without trimming or case conversion).
     *
     * @throws IllegalArgumentException if the offset exceeds the limit, the limit is
     *                                  negative, or the sort field is not allowed
     * @throws NullPointerException if {@code allowedSortFields} is null
     */
    public Pageable toPageable(Set<String> allowedSortFields, long maxOffset) {
        Objects.requireNonNull(allowedSortFields, "Allowed sort fields cannot be null");
        if (maxOffset < 0) {
            throw new IllegalArgumentException("Maximum offset cannot be negative");
        }

        int validPage = (page == null || page < 0) ? DEFAULT_PAGE : page;
        int validSize = (size == null || size <= 0 || size > MAX_SIZE) ? DEFAULT_SIZE : size;
        long offset = (long) validPage * validSize;
        if (offset > maxOffset) {
            throw new IllegalArgumentException("Page offset exceeds the maximum allowed");
        }
        if (sortBy != null && !sortBy.isBlank() && !allowedSortFields.contains(sortBy)) {
            throw new IllegalArgumentException("Sort field is not allowed: " + sortBy);
        }

        return toPageable();
    }

    private Sort.Direction parseDirection(EDirection direction) {
        if (direction == EDirection.DESC) {
            return Sort.Direction.DESC;
        }
        return Sort.Direction.ASC;
    }
}
