package com.issora.core.infrastructure.entity;

public interface GenericEntity {
    default String collectionName() {
        return getClass().getSimpleName();
    }
}
