package com.issora.core.infrastructure.mapper;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.util.Map;
import java.util.Objects;

public final class MapperObject {

    private static final ObjectMapper objectMapper;

    static {
        objectMapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .setVisibility(PropertyAccessor.FIELD, JsonAutoDetect.Visibility.ANY)
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    private MapperObject() {}

    /**
     * Returns an independently configurable copy of the mapper. Changes to the returned
     * instance do not affect the static conversion methods or later copies.
     */
    public static ObjectMapper getInstance() {
        return objectMapper.copy();
    }

    /**
     * Converts an object into a {@code Map<String, Object>}.
     *
     * @param source         The object to convert. Must not be {@code null}.
     * @param excludeFields  Optional top-level keys removed after converting the entire object.
     *                       Repeated names are ignored.
     *                       This does not filter nested values or prevent sensitive data from
     *                       being traversed. Use an explicit output DTO for public data.
     * @return               A {@code Map<String, Object>} representation of the object.
     * @throws NullPointerException if {@code source} is {@code null}.
     */
    public static Map<String, Object> toMap(Object source, String... excludeFields) {
        Objects.requireNonNull(source, "Source object cannot be null");

        Map<String, Object> resultMap = objectMapper.convertValue(source, new TypeReference<Map<String, Object>>() {});

        if (excludeFields != null && excludeFields.length > 0) {
            for (String field : excludeFields) {
                resultMap.remove(Objects.requireNonNull(field, "Excluded field cannot be null"));
            }
        }

        return resultMap;
    }

    /**
     * Converts a {@code Map<String, Object>} to an instance of the specified class type.
     *
     * @param data  The map to convert. Must not be {@code null}.
     * @param type  The target class type. Must not be {@code null}.
     * @param <T>   The type of the target object.
     * @return      A new instance of the specified type with mapped values.
     * @throws NullPointerException if {@code data} or {@code type} is {@code null}.
     */
    public static <T> T toEntity(Map<String, Object> data, Class<T> type) {
        Objects.requireNonNull(data, "Input data map cannot be null");
        Objects.requireNonNull(type, "Target class type cannot be null");

        return objectMapper.convertValue(data, type);
    }

    /**
     * Serializes a Java object into a JSON string.
     *
     * @param source  The object to serialize.
     * @return        A JSON string representation of the object.
     * @throws RuntimeException if serialization fails.
     */
    public static String toJson(Object source) {
        try {
            return objectMapper.writeValueAsString(source);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Error serializing object to JSON", e);
        }
    }

    /**
     * Deserializes a JSON string into an object of the specified type.
     *
     * @param json  The JSON string to deserialize.
     * @param type  The target class type.
     * @param <T>   The type of the resulting object.
     * @return      A deserialized object of the specified type.
     * @throws RuntimeException if deserialization fails.
     */
    public static <T> T fromJson(String json, Class<T> type) {
        try {
            return objectMapper.readValue(json, type);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Error deserializing JSON to object", e);
        }
    }
}
