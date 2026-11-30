package com.issora.core.infrastructure.util;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public class FieldParserUtils {
    private FieldParserUtils() {}

    public static List<String> parse(String fieldsParam) {
        if (fieldsParam == null || fieldsParam.isBlank()) {
            throw new IllegalArgumentException("El parámetro fields no puede estar vacío");
        }

        var res = Arrays.stream(fieldsParam.split(",", -1))
                .map(String::trim)
                .filter(field -> !field.isBlank())
                .toList();
        if (res.isEmpty()) {
            throw new IllegalArgumentException("El parámetro fields no puede estar vacío");
        }
        return res;
    }

    public static List<String> parse(String fieldsParam, String... ignored) {
        var ignoredFields = ignored == null ? List.<String>of() : Arrays.stream(ignored)
                .filter(Objects::nonNull)
                .map(String::trim)
                .toList();
        var res = parse(fieldsParam).stream()
                .filter(field -> !ignoredFields.contains(field))
                .toList();
        if (res.isEmpty()) {
            throw new IllegalArgumentException("El parámetro fields no contiene campos permitidos");
        }
        return res;
    }
}
