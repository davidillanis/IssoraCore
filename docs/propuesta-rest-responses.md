# Propuesta de API REST para IssoraCore

## Decisión

Usar `RestResponses` como una API explícita y pequeña. El controlador elige una operación, pasa la llamada al servicio e IssoraCore arma la respuesta. El caso habitual se resuelve con **una sola llamada**. Para un estado de éxito particular, el controlador puede indicarlo. Para un fallo de negocio propio, puede aportar un error público.

Los métodos representan el resultado que se quiere entregar al cliente. El verbo y los encabezados específicos se definen en el controlador. La aplicación conserva la búsqueda, los filtros, los permisos y las reglas de negocio. [Arquitectura recomendada](arquitectura.md)

La revisión de 227 métodos HTTP en 44 controladores mostró consultas individuales, altas, colecciones, páginas, acciones y respuestas especiales. Los proyectos revisados aportan ejemplos. La API se diseña para cualquier consumidor REST compatible.

## Métodos propuestos

`get` está disponible desde `0.3.2`. `create`, `getAll` y `execute` están implementados y verificados en el JAR de desarrollo `0.3.3-SNAPSHOT`. **No existe `delete` en la API pública**: es una candidata condicionada a un consumidor que necesite `204` sin cuerpo.

| Método | Cuándo usarlo | Éxito | Entrega |
|---|---|---|---|
| `get(consulta)` | Resolver una consulta que devuelve un `Optional<T>`. | `200` con el recurso. `Optional.empty()` da `404`. | Implementada en Fase 1 |
| `create(validación, acción)` | Crear un recurso después de revisar el `BindingResult` de Spring. La variante `create(validación, código, acción)` añade un código principal a los errores de validación. | `201` con el resultado. Si el `BindingResult` contiene errores, devuelve `400` y la acción queda sin ejecutar. | Fase 5 |
| `getAll(consulta)` | Entregar todos los elementos devueltos por una consulta de lista simple. La aplicación puede filtrar el resultado, como en una búsqueda o una lista de sugerencias. | `200` con los resultados en `data`. Una lista vacía válida se representa como `data: []`. | Fase 5 |
| `execute(estado, acción)` | Devolver un resultado con un estado explícito, por ejemplo una actualización, una confirmación o una página ya construida. | El estado `2xx` indicado por el controlador, con el cuerpo común. | Fase 6 |
| `delete(acción)` (candidata, no disponible) | Solo si un consumidor requiere `204` sin cuerpo. | `204` sin cuerpo; ante un fallo, `RestResponse` de error. | Pendiente de un caso real y pruebas HTTP |

`execute` requiere un estado `2xx` que admita un cuerpo. Rechaza `204`, `205` y los estados fuera de `2xx` antes de ejecutar la acción. La regla de ausencia que produce `404` pertenece a `get`. `execute` también representa acciones sin resultado: admite que la acción devuelva `null` y responde con `data: null` y un cuerpo JSON; no equivale a `204 No Content`. Los endpoints con otra representación pueden usar Spring MVC directamente.

La API crece por **semántica de respuesta**, no por cada verbo HTTP: no añadir `update`, `patch`, `post` o `page` si solo delegarían en `execute`. Cuando un consumidor necesite `204`, podrá usarse Spring MVC directamente hasta justificar la candidata `delete(Runnable acción)`. Antes de incorporarla, comprobar con pruebas HTTP que la acción se ejecuta una sola vez, que el `204` no tiene cuerpo y que los errores públicos conservan su estado y JSON; los fallos inesperados deben registrarse y devolver `500` sin detalles internos. `Runnable` no devuelve un valor con el que inferir `404`: la aplicación debe declarar la ausencia. Un éxito `204` sería una excepción deliberada al contrato de cuerpos `RestResponse`.

Para paginar, se reutilizan `PageRequestDTO` y `PageResponseDTO`. Si una aplicación ya publica un `Page<T>` de Spring Data, puede devolverlo con `execute` y conservar su formato. Un método `page` se justifica cuando una prueba con controladores muestre qué trabajo adicional puede ahorrar.

## Ejemplos desde un controlador

Los nombres de servicios y DTO de estos fragmentos pertenecen a la aplicación de ejemplo. Las llamadas ilustran la API propuesta.

```java
// Consultar un producto. El servicio devuelve Optional<ProductDto>.
return RestResponses.get(() -> productService.findById(id));

// Crear después de validar el formulario.
return RestResponses.create(bindingResult, () -> productService.create(request));

// Dar un código común a los errores de validación.
return RestResponses.create(bindingResult, "INVALID_PRODUCT", () -> productService.create(request));

// Buscar coincidencias. Una búsqueda sin resultados devuelve List.of().
return RestResponses.getAll(() -> productService.suggestNames(query));

// Confirmar una entrega. La acción devuelve un resultado y el contrato usa 200.
return RestResponses.execute(HttpStatus.OK, () -> orderService.confirmDelivery(id));

// Entregar una página que el servicio ya construyó.
return RestResponses.execute(HttpStatus.OK, () -> productService.list(pageRequest));
```

Las acciones de `create` devuelven el recurso creado y las consultas de `getAll` devuelven una lista. En ambos casos un resultado nulo produce un `500` genérico. `get` exige un `Optional` no nulo y devuelve `404` si está vacío; no representa éxito con `data: null`. Para validar y construir páginas en el consumidor, hay un ejemplo completo con atributos de ordenación permitidos y un máximo de desplazamiento. [Controlador de catálogo](../consumer-smoke/src/test/java/com/issora/core/test/CatalogExampleController.java)

## Errores y formato JSON

Los métodos comparten la clasificación de errores. El cuerpo propuesto conserva `isSuccess`, `message`, `errors` y `data`. Se omite `code` cuando no se proporciona. Una respuesta puede llevar un código principal y varios mensajes en `errors`.

Contrato de los cuerpos **generados por `RestResponses`** y por el advice MVC optativo:

| Resultado | `isSuccess` | `errors` en JSON | `data` en JSON | `code` en JSON |
|---|---|---|---|---|
| Éxito | `true` | `null` (propiedad presente) | Resultado, o `null` solo si la operación lo permite (`execute`) | Ausente |
| Error sin detalles | `false` | `[]` (propiedad presente) | `null` | Ausente salvo código explícito |
| Error con detalles | `false` | Lista ordenada (propiedad presente) | `null` | Ausente salvo código explícito |

`message` es texto público para personas; cuando se aporta `code`, debe ser un identificador estable definido por la aplicación para lógica de cliente. `code: null` **no** se serializa. `RestResponse` sigue siendo un record construible directamente; estas reglas describen los cuerpos generados por las fábricas, no introducen validaciones nuevas en su constructor.

En `get`, una consulta exitosa devuelve `errors: null`. Un `PublicRestException` puede llevar solo el mensaje general si se le pasa una lista vacía, que se serializa como `errors: []`. La fábrica rechaza estados fuera de `4xx`, una lista nula y mensajes, detalles o códigos en blanco. Si se lanza `ResponseStatusException` de Spring dentro de la consulta, `get` responde con `500` genérico y registra el diagnóstico. La aplicación puede declarar un `4xx` propio con `PublicRestException`.

`PublicRestException.of(status, details)` elige un mensaje público en español para **cada estado 4xx definido en `HttpStatus`**, sin traducir dinámicamente `getReasonPhrase()`: por ejemplo, `400` → «Solicitud incorrecta», `401` → «No autenticado», `403` → «Prohibido», `404` → «Recurso no encontrado», `409` → «Conflicto» y `422` → «Contenido no procesable». Para un código 4xx sin entrada conocida (como `499`) usa «Error del cliente»; si se necesita otro texto, se usa `of(status, message, details)` o la variante con código. `401` señala falta de autenticación y `403` denegación de acceso; `EMessage.UNAUTHORIZED` se reserva para la denegación y tiene el texto «Prohibido», mientras que `EMessage.UNAUTHENTICATED` mantiene su valor anterior para preservar las respuestas existentes. `message` es texto para personas, no un identificador estable: para lógica de cliente se debe proporcionar un `code` mediante la sobrecarga explícita. La sobrecarga nueva no asigna un código y acepta `details` vacío.

### Errores previos al controlador: integración MVC optativa

`RestResponses.respond(...)` solo ve excepciones lanzadas dentro de la acción. Para manejar excepciones de Spring MVC antes de entrar al controlador, la aplicación puede optar por el advice del JAR:

```java
@SpringBootApplication
@Import(IssoraMvcExceptionHandler.class)
public class Application { }
```

Importar `com.issora.core.rest.mvc.IssoraMvcExceptionHandler` requiere que el consumidor aporte Spring MVC (`spring-boot-starter-webmvc`); `spring-webmvc` y Servlet tienen alcance `provided` en el JAR. No hay autoconfiguración ni registro automático por dependencia. Evitar incluir el paquete del advice en un escaneo amplio de componentes si no se desea activarlo.

| Error MVC | Estado | `message` | `errors` |
|---|---|---|---|
| `@Valid` sin `BindingResult` en el controlador | 400 | `Validation failed` | Errores de campo y globales en orden |
| JSON ilegible | 400 | `Bad request` | `["Invalid request body"]` |
| Parámetro de consulta requerido ausente | 400 | `Bad request` | `["Required parameter: nombre"]` |
| Parámetro con tipo incorrecto | 400 | `Bad request` | Nombre y tipo esperado; no se publica el valor recibido |
| Validación de parámetros de método | 400 | `Validation failed` | Nombre del parámetro y mensaje de validación |
| Método HTTP no permitido | 405 | `Method not allowed` | Métodos permitidos; se conserva `Allow` |
| Tipo de contenido no admitido | 415 | `Unsupported media type` | Tipos admitidos |
| Recurso MVC inexistente | 404 | `Resource not found` | `[]` |
| `PublicRestException` fuera de un supplier | Estado declarado | Mensaje declarado | Detalles declarados; se conserva el código opcional |
| Error inesperado | 500 | `Internal server error` | `["An error has occurred"]`; diagnóstico solo en el log |

Otros errores gestionados por MVC conservan su estado y cabeceras, sin publicar detalles técnicos; el mensaje breve depende del estado y `errors` puede estar vacío. Los errores de validación del valor de retorno son fallos del servidor, no errores del cliente. Si `Accept` no permite JSON (por ejemplo, un `406`), MVC podría no poder serializar `RestResponse`; tampoco se puede prometer un cuerpo nuevo después de enviar la respuesta. Los errores de filtros y de Spring Security no necesariamente pasan por MVC: la aplicación debe configurar `AuthenticationEntryPoint` o `AccessDeniedHandler` si necesita ese mismo JSON para ellos. Para correlacionar los logs de fallos `500`, el consumidor puede configurar un identificador de traza en su infraestructura de observabilidad sin publicar la causa interna.

| Resultado | Responsabilidad de IssoraCore |
|---|---|
| Recurso ausente | `404` con el detalle predeterminado o el detalle público de `ResourceNotFoundException`. |
| Conflicto conocido | `409` y el mensaje público de `ConflictException`. |
| Validación explícita | `400` con los errores de campo y globales. La acción no se ejecuta. |
| Error público propio | Aceptar un estado `4xx`, un mensaje general, una lista de detalles públicos y un código opcional. |
| Fallo inesperado | `500` con un mensaje genérico. El diagnóstico se registra en el servidor. |

Por ejemplo, una aplicación puede declarar este error dentro de una acción que usa `RestResponses`.

```java
throw PublicRestException.of(
        HttpStatus.CONFLICT,
        "Conflicto",
        List.of("El pedido ya fue entregado y no se puede cancelar."),
        "ORDER_ALREADY_DELIVERED"
);
```

Respuesta propuesta con estado HTTP `409`.

```json
{
  "isSuccess": false,
  "message": "Conflicto",
  "code": "ORDER_ALREADY_DELIVERED",
  "errors": ["El pedido ya fue entregado y no se puede cancelar."],
  "data": null
}
```

## Cómo aplicar la propuesta a los controladores existentes

Para equivalencias por firma, diferencias de estado/cuerpo y criterios de deprecación gradual, consultar la [guía de migración REST](guia-migracion-rest.md).

| Caso observado | Decisión para migrar |
|---|---|
| Consulta de producto por ID en Delivery | Buen candidato para `get`. El servicio ya ofrece un `Optional` que el controlador convierte a `null` para usar la API anterior. |
| Consulta por ID que hoy pasa `Optional.empty()` como dato | Comparar el resultado actual con el `404` de `get`. Adoptar el nuevo contrato cuando el cambio esté acordado y cubierto por una prueba. |
| Alta que devuelve `201` y alta que devuelve `200` | Migrar la primera con `create`. Para la segunda, usar `execute` con el estado vigente mientras ese sea el contrato del cliente. |
| Listado paginado o búsqueda con filtros | El servicio conserva los filtros y la consulta. Usar `execute` con el resultado paginado actual. Para una lista simple, usar `getAll` si el cliente espera el cuerpo nuevo y acepta una colección vacía en `data`. |
| Cancelación, confirmación o actualización parcial | Si la respuesta lleva cuerpo, usar `execute` con el estado acordado. Para eliminar o revocar con `204`, usar Spring MVC directamente hasta que un consumidor justifique incorporar `delete`. |
| Login, PIN, webhook y otros flujos especiales | Conservar el status, el cuerpo y los encabezados que necesita cada cliente. Verificar el login y los filtros de seguridad de forma independiente del formato común, y mantener encabezados del endpoint como `Cache-Control: no-store`. |
| GraphQL y STOMP | Mantener sus mecanismos de respuesta propios. |

## Orden de implementación y criterio de cierre

1. **Consulta individual.** `get`, `RestResponse<T>` y `PublicRestException` están implementados. Las pruebas de la librería cubren recurso existente, ausencia, error público con y sin código, varios detalles y fallo inesperado. [Pruebas](../src/test/java/com/issora/core/rest/RestResponsesTest.java)
2. **Publicación y piloto.** Verificar el JAR instalado con el consumidor Maven independiente, publicar la versión y probar el artefacto remoto. Migrar un controlador de un proyecto disponible y comparar el contrato anterior con el nuevo mediante pruebas de integración locales o en CI.
3. **Ampliación por uso.** `create`, `getAll` y `execute` ya están implementados. Evaluar `delete` solo ante un consumidor con contrato `204` sin cuerpo y las pruebas de éxito y error descritas arriba. Cada incorporación debe simplificar un caso representativo y conservar el comportamiento que el consumidor espera.
4. **Evaluación posterior.** Los métodos adicionales se justifican cuando el caso observado tenga un comportamiento propio o cuando reduzca trabajo repetido que los métodos anteriores dejan en el controlador.

Se cierra cada capacidad cuando el controlador habitual usa una sola llamada, el cliente recibe el estado y cuerpo acordados, el consumidor puede seguir definiendo sus errores públicos y la suite existente de IssoraCore pasa. [Plan de implementación](plan-implementacion.md) · [Plan de verificación y validación](plan-verificacion-validacion.md)
