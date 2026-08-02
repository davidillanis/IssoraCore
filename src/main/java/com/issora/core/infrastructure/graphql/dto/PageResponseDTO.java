package com.issora.core.infrastructure.graphql.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import org.springframework.data.domain.Page;

import java.util.Collections;
import java.util.List;

@JsonPropertyOrder({"content", "page", "size", "totalElements", "totalPages"})
public record PageResponseDTO<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {

    public PageResponseDTO {
        content = content == null ? Collections.emptyList() : content;
    }

    public static <T> PageResponseDTO<T> empty() {
        return new PageResponseDTO<>(Collections.emptyList(), 0, 0, 0, 0);
    }

    public static <T> PageResponseDTO<T> of(List<T> content, int page, int size, long totalElements, int totalPages) {
        return new PageResponseDTO<>(content, page, size, totalElements, totalPages);
    }

    public static <T> PageResponseDTO<T> of(Page<T> page) {
        if (page == null) {
            return empty();
        }
        return new PageResponseDTO<>(page.getContent(), page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }
}
