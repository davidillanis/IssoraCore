package com.issora.core.infrastructure.dto.request;

import com.issora.core.infrastructure.entity.GenericEntity;

public interface GenericRequest<T extends GenericEntity> extends GenericEntity {
    T toEntity(Object id);
}
