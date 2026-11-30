package com.issora.core.infrastructure.graphql.dto;

import com.issora.core.infrastructure.util.EDirection;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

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

    @Test
    void guardedPageableAllowsInclusiveOffsetAndRejectsTheNextOne() {
        PageRequestDTO request = new PageRequestDTO(2, 25, null, null);
        assertEquals(PageRequest.of(2, 25), request.toPageable(Set.of(), 50));
        assertThrows(IllegalArgumentException.class, () -> request.toPageable(Set.of(), 49));

        PageRequestDTO huge = new PageRequestDTO(Integer.MAX_VALUE, 100, null, null);
        assertEquals(214_748_364_700L, huge.toPageable().getOffset());
        assertThrows(IllegalArgumentException.class, () -> huge.toPageable(Set.of(), 1_000));
    }

    @Test
    void guardedPageableUsesEffectiveDefaultsBeforeCalculatingOffset() {
        PageRequestDTO request = new PageRequestDTO(5, 101, null, null);
        assertEquals(PageRequest.of(5, 10), request.toPageable(Set.of(), 50));
        assertThrows(IllegalArgumentException.class, () -> request.toPageable(Set.of(), 49));
        assertEquals(PageRequest.of(0, 10),
                new PageRequestDTO(-1, 0, null, null).toPageable(Set.of(), 0));
        assertEquals(PageRequest.of(0, 10),
                new PageRequestDTO(null, null, "  ", null).toPageable(Set.of(), 0));
    }

    @Test
    void guardedPageableRequiresExactAllowedSortField() {
        PageRequestDTO allowed = new PageRequestDTO(0, 10, "name", EDirection.DESC);
        assertEquals(PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "name")),
                allowed.toPageable(Set.of("name"), 0));
        assertThrows(IllegalArgumentException.class, () -> allowed.toPageable(Set.of(), 0));
        assertThrows(IllegalArgumentException.class,
                () -> new PageRequestDTO(0, 10, " name ", null).toPageable(Set.of("name"), 0));
        assertThrows(IllegalArgumentException.class,
                () -> new PageRequestDTO(0, 10, "Name", null).toPageable(Set.of("name"), 0));
    }

    @Test
    void guardedPageableRejectsInvalidPolicyConfiguration() {
        PageRequestDTO request = new PageRequestDTO(0, 10, null, null);
        assertThrows(IllegalArgumentException.class, () -> request.toPageable(Set.of(), -1));
        assertThrows(NullPointerException.class, () -> request.toPageable(null, 0));
    }
}
