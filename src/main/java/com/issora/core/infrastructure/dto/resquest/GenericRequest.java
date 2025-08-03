package com.issora.core.infrastructure.dto.resquest;

import com.issora.core.infrastructure.entity.GenericEntity;

public interface GenericRequest<T extends GenericEntity> extends GenericEntity {
    T toEntity(Object id);
}
