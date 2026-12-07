# Arquitectura recomendada de IssoraCore

## Decisión principal

Mantener **un JAR Maven y organizar el código por capacidades**. IssoraCore se usa mediante llamadas explícitas desde los controladores de Spring Boot. El caso habitual debe requerir una sola llamada y sus parámetros imprescindibles. Cada aplicación puede aportar un error público propio cuando lo necesite.

La consulta individual `RestResponses.get` está disponible desde `0.3.2`. El JAR de desarrollo `0.3.3-SNAPSHOT` agrega altas validadas, listas y respuestas con estado explícito para casos como la paginación. [Propuesta de RestResponses](propuesta-rest-responses.md) · [Plan de implementación](plan-implementacion.md) · [Plan de verificación y validación](plan-verificacion-validacion.md)

## Responsabilidades y dependencias

```mermaid
flowchart LR
    C["Controlador de la aplicación"] --> R["API REST de IssoraCore"]
    C --> S["Servicio de la aplicación"]
    R --> W["Spring Web"]
    R --> V["Spring Validation<br/>cuando la operación lo requiere"]
    C --> P["Utilidades de paginación"]
    P --> D["Spring Data"]
```

El controlador entrega a IssoraCore la operación que debe ejecutar. IssoraCore usa el resultado para formar la respuesta. El servicio conserva las reglas de negocio, permisos, persistencia y transacciones. La librería devuelve un `ResponseEntity` y Spring MVC se encarga de la respuesta HTTP y de la serialización.

| Capacidad | Responsabilidad | Evolución recomendada |
|---|---|---|
| **Respuestas REST** | Ejecutar una operación concreta y construir su respuesta HTTP, con valores predeterminados y errores públicos extensibles. | `com.issora.core.rest` contiene la consulta individual, la creación validada, el listado simple y la respuesta con estado explícito. |
| **Validación REST** | Presentar los errores de campo y los errores de toda la solicitud. La aplicación define sus restricciones. | `RestResponses.create` usa la conversión de `BindingResult` y admite un código principal opcional. |
| **Paginación** | Convertir parámetros a `Pageable` y representar el resultado. El consumidor puede indicar campos de ordenación y desplazamiento máximo. | Reutilizar `PageRequestDTO` y `PageResponseDTO`. Evaluar un paquete propio si al evolucionar la API se necesita un punto de entrada nuevo. |
| **Otras utilidades y contratos existentes** | Mantener las utilidades de mapeo, fechas y geografía, además de los contratos actuales de integración y GraphQL. | Evolucionar cada capacidad según sus casos de uso. REST y GraphQL conservan sus propios contratos de respuesta. |

## Operaciones propuestas

| Método | Responsabilidad |
|---|---|
| `get` | Consultar un recurso individual. La ausencia confirmada se representa como `404`. |
| `create` | Crear un recurso con respuesta `201` o presentar los errores de validación recibidos del controlador. |
| `getAll` | Devolver una colección simple. Una colección vacía válida devuelve `200` con `data: []`. |
| `execute` | Armar una respuesta con el estado de éxito elegido por el controlador. Sirve para acciones, datos de la aplicación y páginas ya construidas. |
| `delete` (candidata, aún no implementada) | Confirmar una eliminación o revocación con `204` sin cuerpo, solo si un consumidor real lo requiere y prueba sus errores. |

El controlador elige la operación por el contrato que necesita su cliente. Define las rutas y los encabezados del endpoint, y conserva el control del acceso y de las reglas de negocio en su aplicación. Las cuatro operaciones implementadas comparten el formato de los errores públicos; el éxito `204` de una eventual `delete` no llevaría cuerpo. No se añaden variantes `update`, `patch`, `post` o `page` que solo deleguen en `execute`. Mientras no exista `delete`, el consumidor puede responder `204` con Spring MVC directamente.

## Primera entrega · Consultar un recurso individual

### API pública propuesta

```text
com.issora.core.rest
├── RestResponses.java       # Operaciones para construir respuestas
├── RestResponse.java        # Cuerpo de respuesta con datos o errores
└── PublicRestException.java # Error público explícito de la aplicación
```

`RestResponses.get` recibe un `Supplier<Optional<T>>` y devuelve un `ResponseEntity<RestResponse<T>>`. `Optional.empty()` representa que la consulta se completó y el recurso está ausente. El consumidor puede adaptar el resultado de su servicio cuando este devuelve un valor anulable.

```java
@GetMapping("/resources/{id}")
ResponseEntity<RestResponse<ResourceDto>> find(@PathVariable UUID id) {
    return RestResponses.get(() -> service.findById(id));
}
```

En este ejemplo, `service.findById(id)` devuelve `Optional<ResourceDto>`. La llamada cubre la consulta normal completa.

| Resultado | Respuesta |
|---|---|
| La consulta devuelve un valor | `200` con el recurso en `data`. |
| La consulta devuelve `Optional.empty()` o señala `ResourceNotFoundException` | `404` con un mensaje predeterminado o el detalle público que la aplicación haya indicado. |
| La aplicación señala `ConflictException` | `409` con el mensaje público de la excepción. |
| La aplicación señala un error público propio | Estado de cliente `4xx`, mensaje general, detalles públicos y código opcional. |
| Se produce un fallo inesperado, como una excepción de persistencia | `500` con mensaje genérico y diagnóstico en el registro del servidor. |

### Extensión para errores propios

La operación puede señalar un error público con el tipo propuesto `PublicRestException`. El consumidor define su estado, su mensaje general, sus detalles y su código opcional. La librería valida que el estado declarado pertenezca a la familia `4xx`. Ejemplo ilustrativo dentro de una operación que usa la nueva API:

```java
throw PublicRestException.of(
        HttpStatus.CONFLICT,
        "Conflicto",
        List.of("El recurso ya se encuentra cerrado."),
        "RESOURCE_ALREADY_CLOSED"
);
```

El cuerpo propuesto conserva `isSuccess`, `message`, `errors` y `data`. El campo `code` se omite en JSON cuando no se proporciona. Se incluye como máximo un código por respuesta y `errors` admite varios mensajes, por ejemplo cuando fallan dos campos de un formulario. Los estados predeterminados, la conversión de fallos y la construcción del cuerpo pueden vivir en métodos privados de `RestResponses` al empezar. [Ejemplos y reglas de detalle público](../DISENO-ISSORACORE.md#formato-clasificación-y-detalle-público)

## Compatibilidad y adopción

1. **Agregar la nueva API junto a la existente.** Conservar las firmas, el DTO y el comportamiento de `BaseResponseUtils.responseCore` durante la adopción. La entrada nueva tiene su propio DTO para publicar el código opcional. [API actual](../src/main/java/com/issora/core/infrastructure/util/BaseResponseUtils.java) · [DTO actual](../src/main/java/com/issora/core/infrastructure/dto/response/ResponseStatusDTO.java)
2. **Probar desde la perspectiva de un consumidor.** Verificar la consulta exitosa, el recurso ausente, la clasificación de las excepciones conocidas, un error público con y sin código, varios detalles y un fallo inesperado. Comprobar el estado HTTP y el JSON con Spring MVC. Aprovechar el proyecto [consumer-smoke](../consumer-smoke/) para verificar que la API se puede consumir desde el JAR. Ampliar su cobertura HTTP al implementar la capacidad.
3. **Comprobar que se puede usar con recursos distintos.** Revisar los proyectos disponibles o usar ejemplos propios según lo que permita verificar cada caso. El contrato de IssoraCore sirve de referencia aunque cambien los proyectos disponibles.
4. **Adoptar en un controlador representativo.** Comparar la llamada y la respuesta con el comportamiento anterior. La utilidad está lista para extenderse si reduce el trabajo en el controlador y admite el error propio cuando hace falta.
5. **Ampliar por operación.** Aplicar el mismo criterio a listados, solicitudes con validación y paginación. Cada operación declara sus reglas, como el comportamiento de una lista vacía, antes de incorporarlas a la API nueva.

La unidad de entrega es una operación que se puede usar y verificar. La primera es `RestResponses.get`. Su diseño se evalúa con el caso habitual de una sola llamada y con la posibilidad de personalizar un fallo esperado.
