package com.issora.core.infrastructure.graphql.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import org.springframework.data.domain.Page;
import java.util.Collections;
import java.util.List;

@JsonPropertyOrder({"content", "page", "size", "totalElements", "totalPages"})
public class PageResponseDTO<T> {
    private List<T> content;
    private int page;
    private int size;
    private long totalElements;
    private int totalPages;

    private PageResponseDTO() {
    }
    private PageResponseDTO(List<T> content, int page, int size, long totalElements, int totalPages) {
        this.content = content;
        this.page = page;
        this.size = size;
        this.totalElements = totalElements;
        this.totalPages = totalPages;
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


    public List<T> getContent() {
        return content;
    }

    public void setContent(List<T> content) {
        this.content = content;
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public int getSize() {
        return size;
    }

    public void setSize(int size) {
        this.size = size;
    }

    public long getTotalElements() {
        return totalElements;
    }

    public void setTotalElements(long totalElements) {
        this.totalElements = totalElements;
    }

    public int getTotalPages() {
        return totalPages;
    }

    public void setTotalPages(int totalPages) {
        this.totalPages = totalPages;
    }
}