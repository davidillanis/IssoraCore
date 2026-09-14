# IssoraCore

A Java backend library that standardizes API responses, utilities, object mapping, and common components for Spring Boot applications.
**Group:** `com.issora.core` | **Current Version:** `0.1.2` | **Java:** 21 | **Spring Boot:** 4.1.0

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
return BaseResponseUtils.responseCore(() -> PageResponseDTO.of(service.findPage(pageable)));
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
## Robustez, compatibilidad y uso con Spring MVC

La base de compatibilidad es Java 21 y Spring Boot 4. Las firmas existentes,
los códigos HTTP y el formato JSON se mantienen. En particular, las variantes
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
