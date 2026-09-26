# IssoraCore

A Java backend library that standardizes API responses, utilities, object mapping, and common components for Spring Boot applications.
**Group:** `com.issora.core` | **Current Version:** `0.1.5` | **Java:** 21 | **Spring Boot:** 4.1.0

---

## Installation

Requires Java 21. This project uses Spring Boot 4.1.0 and produces a library JAR.

To install the current source version in your local Maven repository:

```bash
./mvnw clean install
```

Add the dependency to the consuming application:

```xml
<dependency>
    <groupId>com.issora.core</groupId>
    <artifactId>issora-core</artifactId>
    <version>0.1.5</version>
</dependency>
```

For published artifacts, configure the GitHub Packages repository and Maven
credentials described in [the publishing and installation guide](deploy.md).
Use the version declared above; the guide includes older version examples.
[Docker and Koyeb configuration](deploy-proyect-koyeb.md) covers consuming
applications that download this library during their build.

## Changes in 0.1.5

- `responseCore` overloads accept an explicit `HttpStatus` for successful operations,
  with or without `BindingResult`, for both `Supplier<T>` and `Runnable`.
- `customResponse` supports configurable success and failure statuses and messages,
  for operations with or without returned data.
- `ResponseStatusDTO` preserves the supplied `errors` value, including `null`.
  REST success responses built by `BaseResponseUtils` now use `errors = null`.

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

> **Note:** `spring-web` uses the `provided` scope and must be supplied by the consuming application. GraphQL helpers do not include a GraphQL server or schema; these belong to the consuming application.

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
return BaseResponseUtils.responseCore(() -> PageResponseDTO.of(service.findPage(pageable)));
```

### Configurable HTTP Status

```java
// Update with validation and a 200 response
return BaseResponseUtils.responseCore(
        bindingResult, HttpStatus.OK, () -> service.update(dto));

// Create without BindingResult and return 201
return BaseResponseUtils.responseCore(
        HttpStatus.CREATED, () -> service.create(dto));

// Operation without returned data (Runnable)
return BaseResponseUtils.responseCore(HttpStatus.OK, () -> {
    service.delete(id);
});
```

The explicit status applies only to successful operations. Passing `null` as the
status defaults to **201 CREATED**, including overloads without validation.

| Overload | Success | Validation errors | Exception / missing result |
|----------|---------|-------------------|----------------------------|
| `responseCore(binding, action)` | 201 | 400 | 500 on exception |
| `responseCore(binding, status, action)` | Supplied status, or 201 | 400 | 500 on exception |
| `responseCore(supplier)` | 200 | — | 404 on exception or null result |
| `responseCore(runnable)` | 200 | — | 404 on exception |
| `responseCore(status, supplier)` | Supplied status, or 201 | — | 404 on exception or null result |
| `responseCore(status, runnable)` | Supplied status, or 201 | — | 404 on exception |

The validated `Supplier` overloads accept a null result as a successful response.
`ResponseStatusDTO` contains `isSuccess`, `message`, `errors`, and `data`;
its factories do not normalize null error lists.

### Custom Success and Failure Responses

```java
return BaseResponseUtils.customResponse(
        HttpStatus.OK,
        HttpStatus.BAD_REQUEST,
        EMessage.SUCCESSFUL,
        EMessage.BAD_REQUEST,
        () -> service.update(dto));
```

A `Runnable` overload uses the same parameters for operations without data.
These methods use the supplied failure status and message when the action throws;
there is no automatic validation or null-result check.

---
### GraphQL Responses

**`GraphQLResponseDTO`** — Standard DTO for GraphQL operations.

```java
GraphQLResponseDTO.success(data);
GraphQLResponseDTO.error(EMessage.INTERNAL_SERVER_ERROR, errors);
GraphQLResponseDTO.error(EMessage.BAD_REQUEST, "Invalid input");
```

**`GraphQLResponseUtils`** — Utility methods for GraphQL resolvers.

```java
return GraphQLResponseUtils.responseCore(() -> service.findById(id));

// Runnable: successful operation with null data
return GraphQLResponseUtils.responseCore(() -> {
    service.delete(id);
});
```

`GraphQLResponseDTO` normalizes null error lists to an empty list. Its `error`
factories log the response at ERROR level; the single-string variant substitutes
`EMessage.ERROR_GENERIC` when the error is null. `GraphQLResponseUtils` returns
`RESOURCE_NOT_FOUND` for a null supplier result and `INTERNAL_SERVER_ERROR` when
an action throws. These are DTO messages, not HTTP status codes.

---

### Pagination

**`PageRequestDTO`** — Standard pagination request.

```java
PageRequestDTO request = new PageRequestDTO(0, 10, "name", EDirection.ASC);
Pageable pageable = request.toPageable();
```

**`PageResponseDTO`** — Standard pagination response.

```java
PageResponseDTO.of(page); // Converts Page<T>; null produces an empty response
PageResponseDTO.empty();
PageResponseDTO.of(content, pageNumber, size, totalElements, totalPages);
```
---

`toPageable()` uses page 0 for a null or negative page. A null size, a size of
0 or less, or a size above 100 falls back to **10** (it is not clamped to 100).
A blank `sortBy` disables sorting; a null direction defaults to `ASC`.
`PageResponseDTO` contains `content`, `page`, `size`, `totalElements`, and
`totalPages`, and normalizes null content to an empty list.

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
| `UNAUTHORIZED`          | Not Unauthorized                 |
| `AUTHORIZED`            | Authorization successful         |
| `UNAUTHENTICATED`       | Not authenticated                |
| `AUTHENTICATED`         | Authenticated successfully       |
| `UNSUPPORTED_REVERSAL`  | Unsupported reversal operation   |
| `ERROR_GENERIC`         | An error has occurred            |

### `EDirection`

Sorting direction.

- `ASC`
- `DESC`

---

## Robustez, compatibilidad y uso con Spring MVC

La base de compatibilidad es Java 21 y Spring Boot 4. Las firmas existentes,
los códigos HTTP predeterminados se mantienen. En 0.1.5, las respuestas REST
de éxito usan `errors = null`; GraphQL conserva una lista vacía. Las variantes
antiguas de consulta y eliminación de `responseCore` siguen devolviendo 404
cuando capturan una excepción, y las variantes con validación devuelven 201.
Los mensajes de excepción existentes siguen siendo parte de la respuesta;
cuando son nulos se utiliza `EMessage.ERROR_GENERIC`.

Esta política conserva consumidores existentes, pero los mensajes internos
pueden contener información sensible. Una futura política de errores con
clasificación de excepciones y mensajes públicos seguros deberá adoptarse
explícitamente; no está implementada en esta revisión.

### Listas y ejecución

- `list` y `listResponse` devuelven un `CompletableFuture` ya completado:
  200 con la lista, o 204 para una lista vacía o nula.
- No programan una tarea adicional. Las continuaciones no asíncronas pueden
  ejecutarse inmediatamente en el hilo llamador; revise continuaciones costosas.
- `asyncList` transforma tanto excepciones inmediatas del proveedor como
  fallos del futuro en una respuesta 500. No administra executor, timeout,
  cancelación ni límites de concurrencia; corresponden a la aplicación.
- `listMapped(entities, dtoClass)` conserva su ejecución antigua en el
  common pool. No se recomienda para entidades JPA administradas.
- Las listas suministradas no se copian: no deben modificarse concurrentemente.

### Mapeo explícito para DTO y JPA/Hibernate

La alternativa `mappedList` acepta objetos que no implementan interfaces
de IssoraCore y evita la conversión intermedia a Map:

```java
// Dentro de un servicio transaccional, con las relaciones necesarias disponibles:
return BaseResponseUtils.mappedList(entities,
        entity -> new UserDTO(entity.getId(), entity.getName()));
```

El mapeo se ejecuta en el hilo llamador y propaga sus excepciones al llamador.
No inicia transacciones ni carga relaciones de forma controlada. Invocarlo en
un controlador después de cerrar la transacción no resuelve relaciones lazy.
Para mantener el servicio independiente de HTTP, convierta allí a DTO y use
`BaseResponseUtils.list(dtos)` desde el controlador.

Seleccione explícitamente los campos públicos. El mapper JSON antiguo conserva
su acceso a campos privados y no garantiza conversión segura de proxies,
relaciones cíclicas ni grafos arbitrarios de Hibernate.

### Escalabilidad

IssoraCore no impone driver SQL, dialecto, pool de conexiones ni base de datos.
La aplicación consumidora gestiona las consultas, transacciones y despliegue.

Utilice consultas paginadas antes de construir las respuestas. El máximo de
100 en `PageRequestDTO` solo aplica cuando se utiliza `toPageable()`; no
limita listas previamente cargadas. Los campos de ordenación deben validarse
según los permitidos por cada aplicación.

Las pruebas de regresión cubren contratos de respuestas, valores nulos,
errores asíncronos, mapeo explícito y conversiones concurrentes. No constituyen
un benchmark ni certifican una cantidad de peticiones por segundo. Quedan
pendientes pruebas en una aplicación MVC con Hibernate y una base SQL real,
medición de consultas, latencia p95/p99, memoria y recuperación tras sobrecarga.


## Development

Run the regression suite with:

```bash
./mvnw test
```

## License

MIT License
