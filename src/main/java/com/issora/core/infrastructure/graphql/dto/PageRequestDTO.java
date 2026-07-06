package com.issora.core.infrastructure.graphql.dto;

import com.issora.core.infrastructure.util.EDirection;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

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

    private Sort.Direction parseDirection(EDirection direction) {
        if (direction == EDirection.DESC) {
            return Sort.Direction.DESC;
        }
        return Sort.Direction.ASC;
    }
}