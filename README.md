# IssoraCore

A Java backend library that standardizes API responses, utilities, object mapping, and common components for Spring Boot applications.
**Group:** `com.issora.core` | **Current Version:** `0.1.1` | **Java:** 21 | **Spring Boot:** 4.1.0

---
## Architecture
```
com.issora.core/
├── application/
│   └── validation/        # OnCreate, OnUpdate
├── domain/
│   └── exception/         # ResourceNotFoundException
└── infrastructure/
    ├── dto/
    │   ├── request/       # GenericRequest
    │   └── response/      # GenericResponse, ResponseStatusDTO
    ├── entity/            # GenericEntity
    ├── graphql/
    │   ├── dto/           # PageRequestDTO, PageResponseDTO, GraphQLResponseDTO
    │   └── utils/         # GraphQLResponseUtils
    ├── mapper/            # MapperObject
    └── util/              # BaseResponseUtils, ConfigUtils, EMessage, EDirection
```
---

## Dependencies Principals
| Dependencia                                       | Propósito                            |
|---------------------------------------------------|--------------------------------------|
| `spring-boot-starter`                             | Core de Spring Boot                  |
| `spring-data-commons`                             | Paginación y repositorios            |
| `spring-boot-starter-validation`                  | Validación con `@Valid`              |
| `spring-web`                                      | Controladores REST (scope: provided) |
| `jackson-annotations` / `jackson-datatype-jsr310` | Serialización JSON y fechas          |

> **Note:** Some dependencies use the `provided` scope. They must be included by the consuming application.

---

## Core Components
### REST Responses

**`ResponseStatusDTO`** — Standard DTO for HTTP responses.
```java
ResponseStatusDTO.of(true, EMessage.SUCCESSFUL, List.of(), data);
ResponseStatusDTO.fromBindingResult(bindingResult, EMessage.ERROR_VALIDATION);
```

**`BaseResponseUtils`** — Utility methods for REST controllers.

```java
// POST/PUT
return BaseResponseUtils.responseCore(bindingResult, () -> service.create(dto));
// GET by ID
return BaseResponseUtils.responseCore(() -> service.findById(id));
// DELETE
return BaseResponseUtils.responseCore(() -> service.delete(id));
// List response
return BaseResponseUtils.listResponse(service.findAll());
```
---
### GraphQL Responses

**`GraphQLResponseDTO`** — Standard DTO for GraphQL operations.

```java
GraphQLResponseDTO.success(data);
GraphQLResponseDTO.error(EMessage.INTERNAL_SERVER_ERROR, errors);
```

**`GraphQLResponseUtils`** — Utility methods for GraphQL resolvers.

```java
return GraphQLResponseUtils.responseCore(() -> service.findById(id));
```

---

### Pagination

**`PageRequestDTO`** — Standard pagination request.

```java
PageRequestDTO request = new PageRequestDTO(0, 10, "name", EDirection.ASC);
Pageable pageable = request.toPageable();
```

**`PageResponseDTO`** — Standard pagination response.

```java
PageResponseDTO.of(page); // Converts Page<T> into a standardized DTO
```
---

### Object Mapping

**`MapperObject`** — Utilities for object conversion.

```java
Map<String, Object> map = MapperObject.toMap(entity, "excludedField");
MyDTO dto = MapperObject.toEntity(map, MyDTO.class);

String json = MapperObject.toJson(entity);
MyEntity entity = MapperObject.fromJson(json, MyEntity.class);
```

---

### Base Interfaces

**`GenericEntity`** — Base interface for entities.

```java
public class User implements GenericEntity {
    // collectionName() returns "User" by default
}
```

**`GenericRequest`** — Base interface for request DTOs.

```java
public record CreateUserRequest(String name) implements GenericRequest<User> {

    @Override
    public User toEntity(Object id) {
        return new User(id, name);
    }
}
```

---

### Validation Groups

```java
public record CreateUserRequest(

    @NotBlank(groups = OnCreate.class)
    String name,

    @NotBlank(groups = OnUpdate.class)
    String code
) {}
```

Controller example:

```java
@PostMapping
public ResponseEntity<?> create(
    @Validated(OnCreate.class)
    @RequestBody CreateUserRequest request
) {
    ...
}
```

---

### Date and Time Utilities

**`ConfigUtils`** — Provides the standard Peru time zone.

```java
LocalDateTime now = ConfigUtils.nowLocal();
ZonedDateTime zoned = ConfigUtils.nowZoned();
```

---

## Enums

### `EMessage`

Standard response messages.

| Constant                | Message                          |
|-------------------------|----------------------------------|
| `SUCCESSFUL`            | Successful operation             |
| `ERROR_VALIDATION`      | Validation failed                |
| `RESOURCE_NOT_FOUND`    | Resource not found               |
| `BAD_REQUEST`           | Bad request                      |
| `INTERNAL_SERVER_ERROR` | Internal server error            |
| `UNAUTHORIZED`          | Unauthorized                     |
| `AUTHORIZED`            | Authorization successful         |
| `UNAUTHENTICATED`       | Not authenticated                |
| `AUTHENTICATED`         | Authenticated successfully       |
| `ERROR_GENERIC`         | An unexpected error has occurred |

### `EDirection`

Sorting direction.

- `ASC`
- `DESC`

---

## License
MIT License