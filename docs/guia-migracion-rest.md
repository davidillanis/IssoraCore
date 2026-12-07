# Migración gradual de las respuestas REST

## Destino y compatibilidad

Para **código nuevo**, usar `RestResponses` y `RestResponse`. `BaseResponseUtils` y
`ResponseStatusDTO` siguen disponibles para endpoints existentes; sustituir una
llamada cambia el tipo Java del cuerpo y puede cambiar el estado HTTP y el JSON.
No migrar todos los controladores por sustitución mecánica. Una versión compatible
no debe retirar las clases ni cambiar el JSON de los endpoints antiguos. Una
retirada o ruptura del contrato requiere versión mayor, inventario de consumidores
y pruebas de integración.

El contrato nuevo tiene `errors: null` en éxito; en error, `errors` es una lista
posiblemente vacía y `data: null`. `code` se omite si no existe y permite a la
aplicación declarar un identificador estable. El contrato antiguo usa
`ResponseStatusDTO` con un `EMessage` serializado como texto y no incluye `code`.
La similitud de algunos JSON no convierte ambos tipos Java en intercambiables.

## Elegir por comportamiento, no por nombre

| API anterior | Candidata nueva | Diferencia que hay que aceptar y probar |
|---|---|---|
| `responseCore(Supplier<T>)` | `get(() -> Optional.ofNullable(service.find(id)))` | Antes, resultado `null` → `404`; `get` exige un `Optional` **no nulo** y `Optional.empty()` → `404`. Un `Optional` nulo → `500`. |
| `responseCore(BindingResult, Supplier<T>)` | `create(binding, action)` | Ambas responden `201` o `400` por validación, pero antes un resultado `null` podía ser éxito con `data: null`; ahora es `500`. Cambia el DTO Java; `code` puede aparecer solo si se aporta. |
| `responseCore(BindingResult, HttpStatus, Supplier<T>)` | `create` si se espera `201`; `execute(binding, status, action)` para otros éxitos con cuerpo | La API anterior acepta `status == null` (usa `201`) y éxito con resultado `null`; `execute` exige un estado `2xx` con cuerpo y **admite** resultado `null`. `create` no admite resultado `null`. |
| `responseCore(Runnable)` | `execute(HttpStatus.OK, () -> { action.run(); return null; })` | `200` y cuerpo con `data: null` en ambos casos, pero cambia el tipo Java del cuerpo. No usar la candidata `delete`: no está implementada y, si llega, su éxito será `204` **sin cuerpo**. |
| `responseCore(BindingResult, Runnable)` | `execute(binding, HttpStatus.CREATED, () -> { action.run(); return null; })` | Conserva `201` y la validación, pero cambia el tipo del cuerpo. La antigua variante con estado nulo usa `201`; la nueva exige un estado válido. |
| `responseCore(HttpStatus, Supplier<T>)` | `get` para ausencia → `404`, o `execute(status, action)` para un resultado con cuerpo | La anterior interpreta `null` como `404` incluso con estado explícito y acepta estado nulo (usa `201`). `execute` permite `data: null` y no infiere ausencia; `get` fija `200` para éxito. No hay sustitución única que preserve todos los casos. |
| `list`, `listResponse`, `mappedList` | `getAll(() -> service.listDtos())` **solo si se acuerda el cambio de contrato** | Antes: lista vacía o nula → `204` sin cuerpo; elementos → `200` con arreglo JSON directo. Ahora: vacía → `200` con `RestResponse` y `data: []`; nula → `500`. Mapear y filtrar en el servicio; `getAll` no hace el mapeo. |
| `asyncList` | Sin sustituto equivalente | Devuelve `CompletableFuture<ResponseEntity<?>>`, con `204` para vacío y arreglo directo en éxito. `getAll` es síncrono y publica otro cuerpo; conservar la API anterior mientras ese contrato sea necesario. |
| `customResponse(status, EMessage, ...)` | Evaluar caso por caso | Permite elegir el mensaje de **éxito** y admite resultado nulo. `RestResponses` usa el mensaje predeterminado de éxito; `execute` solo elige el estado. No hay reemplazo directo si el mensaje es parte del contrato. |

También permanecen las variantes `responseCore(HttpStatus, Runnable)` y
`responseCore(BindingResult, HttpStatus, Runnable)`: elegir `execute` solamente
si el estado indicado permite cuerpo y se acepta el nuevo DTO. La antigua
`responseCore(HttpStatus, Supplier)` devuelve `404` por `null` aunque se solicite
otro estado; no confundir esto con `execute`.

Ejemplo de consulta con un servicio anulable, preservando la semántica de ausencia:

```java
// Antes: null → 404; ResponseStatusDTO en la respuesta.
return BaseResponseUtils.responseCore(() -> service.findNullable(id));

// Después (si el cliente acepta RestResponse):
return RestResponses.get(() -> Optional.ofNullable(service.findNullable(id)));
```

Ejemplo de lista que **no** se debe migrar sin acuerdo con el cliente:

```java
// Antes: [] → 204, sin cuerpo; con datos → arreglo JSON directo.
return BaseResponseUtils.list(service.findAll()).join();

// Después: [] → 200 y {"isSuccess":true,...,"errors":null,"data":[]}.
return RestResponses.getAll(() -> service.findAll());
```

`PublicRestException` permite errores públicos propios dentro de las acciones
nuevas, con estado `4xx`, detalles y código opcional. La API antigua clasifica
`ResourceNotFoundException` y `ConflictException`, pero no convierte por sí
misma un `PublicRestException` en su estado declarado. Probar los errores
antes de cambiar el controlador. El advice MVC optativo aborda errores
anteriores a la acción; añadirlo afecta a más rutas que una migración individual.

## Deprecación y verificación

1. Inventariar por endpoint la firma antigua, estado y cuerpo de éxito
   (incluidos `null` y lista vacía), validación, errores conocidos, errores
   inesperados, cabeceras y carácter síncrono/asíncrono.
2. Elegir el método nuevo por contrato. Si no existe equivalente, conservar
   el antiguo y documentar el motivo; adaptar `null` a `Optional.empty()`
   **solo** cuando signifique recurso ausente.
3. Comparar por HTTP estado, cabeceras y JSON antes/después en el consumidor
   que vaya a migrar. El cliente debe aceptar expresamente las diferencias.
4. Marcar `@Deprecated` **por firma**, solo tras comprobar un sustituto claro
   para los consumidores. Documentar `@deprecated` con la alternativa y sus
   diferencias; mantener la firma y el comportamiento durante versiones
   compatibles. No deprecar en bloque `ResponseStatusDTO`, `BaseResponseUtils`,
   listas `204`, métodos asíncronos ni mensajes de éxito personalizados.
5. Reservar la retirada para una versión mayor con pruebas de regresión del
   artefacto anterior y verificación de los consumidores migrados.

Evidencia ya disponible: [pruebas de la API anterior](../src/test/java/com/issora/core/infrastructure/util/BaseResponseUtilsTest.java)
(`null`/`404`, validación, listas vacías `204`, errores y asíncrono),
[pruebas de `RestResponses`](../src/test/java/com/issora/core/rest/RestResponsesTest.java),
[pruebas de creación, listado y ejecución](../src/test/java/com/issora/core/rest/RestCollectionResponsesTest.java)
y [contratos HTTP de ambos caminos](../consumer-smoke/src/test/java/com/issora/core/test/RestContractSmokeTest.java).
Estas pruebas verifican cada API por separado; **no** prueban que todo
controlador existente sea migrable sin cambio de contrato.
