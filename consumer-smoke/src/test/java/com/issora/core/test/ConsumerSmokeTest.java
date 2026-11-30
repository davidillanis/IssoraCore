package com.issora.core.test;

import com.issora.core.infrastructure.mapper.MapperObject;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ConsumerSmokeTest {
    private record Event(String name, LocalDate date) {}

    @Test
    void mapperWorksUsingOnlyTheInstalledLibrary() {
        Event event = new Event("launch", LocalDate.of(2026, 11, 30));
        assertEquals(event, MapperObject.fromJson(MapperObject.toJson(event), Event.class));
        Map<String, Object> data = MapperObject.toMap(event);
        assertEquals(event, MapperObject.toEntity(data, Event.class));
    }
}
