package com.issora.core.infrastructure.mapper;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MapperObjectTest {

    private record Person(String name, int age, LocalDate birthDate) {
    }

    private record Wrapper(Person person, String privateNote) {
    }

    @Test
    void toMapConvertsObjectAndExcludesFields() {
        Person person = new Person("Alice", 30, LocalDate.of(1995, 1, 1));

        Map<String, Object> map = MapperObject.toMap(person, "age");

        assertFalse(map.containsKey("age"));
        assertEquals("Alice", map.get("name"));
    }

    @Test
    void repeatedExclusionsAreIdempotentButNullNamesRemainInvalid() {
        Person person = new Person("Alice", 30, null);
        Map<String, Object> map = MapperObject.toMap(person, "age", "age", "unknown");
        assertFalse(map.containsKey("age"));
        assertEquals("Alice", map.get("name"));
        assertThrows(NullPointerException.class,
                () -> MapperObject.toMap(person, "age", null));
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

    @Test
    void exclusionsPreserveNullableFields() {
        Map<String, Object> result = MapperObject.toMap(new Person("Alice", 30, null), "age");
        assertFalse(result.containsKey("age"));
        assertTrue(result.containsKey("birthDate"));
        assertNull(result.get("birthDate"));
        assertEquals("Alice", result.get("name"));
    }

    @Test
    void configuringReturnedMapperDoesNotChangeSharedConversions() {
        var first = MapperObject.getInstance();
        var second = MapperObject.getInstance();
        assertNotSame(first, second);

        first.enable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        first.enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

        Person person = new Person("Alice", 30, LocalDate.of(1995, 1, 1));
        String sharedJson = MapperObject.toJson(person);
        assertTrue(sharedJson.contains("\"birthDate\":\"1995-01-01\""));
        assertEquals(person, MapperObject.fromJson(
                "{\"name\":\"Alice\",\"age\":30,\"birthDate\":\"1995-01-01\",\"unknown\":true}",
                Person.class));
        assertFalse(second.isEnabled(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS));
        assertFalse(second.isEnabled(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES));
    }

    @Test
    void exclusionsOnlyRemoveTopLevelKeysAfterConversion() {
        Wrapper wrapper = new Wrapper(new Person("Alice", 30, null), "sensitive-note");

        Map<String, Object> map = MapperObject.toMap(wrapper, "privateNote", "age");

        assertFalse(map.containsKey("privateNote"));
        assertEquals(30, ((Map<?, ?>) map.get("person")).get("age"));
        assertTrue(MapperObject.toJson(wrapper).contains("sensitive-note"));
    }

    @Test
    void concurrentConversionsKeepRequestsIsolated() {
        var futures = java.util.stream.IntStream.range(0, 200)
                .mapToObj(i -> java.util.concurrent.CompletableFuture.runAsync(() -> {
                    Person person = new Person("person-" + i, i, null);
                    assertEquals(person, MapperObject.fromJson(MapperObject.toJson(person), Person.class));
                    assertEquals(person.name(), MapperObject.toMap(person, "age").get("name"));
                })).toList();
        futures.forEach(java.util.concurrent.CompletableFuture::join);
    }
}
