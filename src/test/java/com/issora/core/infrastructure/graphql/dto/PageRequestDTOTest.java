package com.issora.core.infrastructure.graphql.dto;

import com.issora.core.infrastructure.util.EDirection;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PageRequestDTOTest {

    @Test
    void toPageableUsesDefaultsForNullValues() {
        PageRequestDTO request = new PageRequestDTO(null, null, null, null);

        assertEquals(PageRequest.of(0, 10), request.toPageable());
    }

    @Test
    void toPageableClampsInvalidValues() {
        PageRequestDTO request = new PageRequestDTO(-1, 0, null, null);

        assertEquals(PageRequest.of(0, 10), request.toPageable());
    }

    @Test
    void toPageableAppliesSortDirection() {
        PageRequestDTO request = new PageRequestDTO(2, 25, "name", EDirection.DESC);

        PageRequest expected = PageRequest.of(2, 25, Sort.by(Sort.Direction.DESC, "name"));
        assertEquals(expected, request.toPageable());
    }

    @Test
    void toPageableAppliesAscendingByDefault() {
        PageRequestDTO request = new PageRequestDTO(0, 5, "name", null);

        PageRequest expected = PageRequest.of(0, 5, Sort.by(Sort.Direction.ASC, "name"));
        assertEquals(expected, request.toPageable());
    }
}
