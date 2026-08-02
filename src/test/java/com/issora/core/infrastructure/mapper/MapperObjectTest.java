package com.issora.core.infrastructure.mapper;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MapperObjectTest {

    private record Person(String name, int age, LocalDate birthDate) {
    }

    @Test
    void toMapConvertsObjectAndExcludesFields() {
        Person person = new Person("Alice", 30, LocalDate.of(1995, 1, 1));

        Map<String, Object> map = MapperObject.toMap(person, "age");

        assertFalse(map.containsKey("age"));
        assertEquals("Alice", map.get("name"));
    }

    @Test
    void toJsonAndFromJsonRoundTrip() {
        Person person = new Person("Bob", 25, LocalDate.of(2000, 6, 15));

        String json = MapperObject.toJson(person);
        Person restored = MapperObject.fromJson(json, Person.class);

        assertEquals(person, restored);
    }

    @Test
    void toEntityConvertsMapToObject() {
        Map<String, Object> data = Map.of("name", "Carol", "age", 40);

        Person person = MapperObject.toEntity(data, Person.class);

        assertEquals("Carol", person.name());
        assertEquals(40, person.age());
        assertNull(person.birthDate());
    }

    @Test
    void toMapRejectsNullSource() {
        assertThrows(NullPointerException.class, () -> MapperObject.toMap(null));
    }

    @Test
    void toEntityRejectsNullInput() {
        assertThrows(NullPointerException.class, () -> MapperObject.toEntity(null, Person.class));
        assertThrows(NullPointerException.class, () -> MapperObject.toEntity(Map.of(), null));
    }

    @Test
    void jsonRoundTripKeepsDataUnchanged() {
        Person person = new Person("Dave", 35, LocalDate.of(1990, 12, 31));

        String json = MapperObject.toJson(person);

        assertTrue(json.contains("\"name\":\"Dave\""));
        assertEquals(person, MapperObject.fromJson(json, Person.class));
    }
}
