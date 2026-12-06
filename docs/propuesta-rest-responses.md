# Propuesta de API REST para IssoraCore

## Decisión

Usar `RestResponses` como una API explícita y pequeña. El controlador elige una operación, pasa la llamada al servicio e IssoraCore arma la respuesta. El caso habitual se resuelve con **una sola llamada**. Para un estado de éxito particular, el controlador puede indicarlo. Para un fallo de negocio propio, puede aportar un error público.

Los métodos representan el resultado que se quiere entregar al cliente. El verbo y los encabezados específicos se definen en el controlador. La aplicación conserva la búsqueda, los filtros, los permisos y las reglas de negocio. [Arquitectura recomendada](arquitectura.md)

La revisión de 227 métodos HTTP en 44 controladores mostró consultas individuales, altas, colecciones, páginas, acciones y respuestas especiales. Los proyectos revisados aportan ejemplos. La API se diseña para cualquier consumidor REST compatible.

## Métodos propuestos

`get` está disponible desde `0.3.2`. `create`, `getAll` y `execute` están implementados y verificados en el JAR de desarrollo `0.3.3-SNAPSHOT`. `delete` sigue en diseño.

| Método | Cuándo usarlo | Éxito | Entrega |
|---|---|---|---|
| `get(consulta)` | Resolver una consulta que devuelve un `Optional<T>`. | `200` con el recurso. `Optional.empty()` da `404`. | Implementada en Fase 1 |
| `create(validación, acción)` | Crear un recurso después de revisar el `BindingResult` de Spring. La variante `create(validación, código, acción)` añade un código principal a los errores de validación. | `201` con el resultado. Si el `BindingResult` contiene errores, devuelve `400` y la acción queda sin ejecutar. | Fase 5 |
| `getAll(consulta)` | Entregar todos los elementos devueltos por una consulta de lista simple. La aplicación puede filtrar el resultado, como en una búsqueda o una lista de sugerencias. | `200` con los resultados en `data`. Una lista vacía válida se representa como `data: []`. | Fase 5 |
| `execute(estado, acción)` | Devolver un resultado con un estado explícito, por ejemplo una actualización, una confirmación o una página ya construida. | El estado `2xx` indicado por el controlador, con el cuerpo común. | Fase 6 |
| `delete(acción)` | Ejecutar una eliminación o revocación cuyo contrato termina con `204`. | `204` con cuerpo vacío. Ante un fallo, se aplica el contrato de errores. | Al adoptar ese caso |

`execute` requiere un estado `2xx` que admita un cuerpo. Rechaza `204`, `205` y los estados fuera de `2xx` antes de ejecutar la acción. La regla de ausencia que produce `404` pertenece a `get`. Los endpoints con otra representación pueden usar Spring MVC directamente.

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

Las acciones de `create` devuelven el recurso creado y las consultas de `getAll` devuelven una lista. En ambos casos un resultado nulo produce un `500` genérico. Para validar y construir páginas en el consumidor, hay un ejemplo completo con atributos de ordenación permitidos y un máximo de desplazamiento. [Controlador de catálogo](../consumer-smoke/src/test/java/com/issora/core/test/CatalogExampleController.java)

## Errores y formato JSON

Los métodos comparten la clasificación de errores. El cuerpo propuesto conserva `isSuccess`, `message`, `errors` y `data`. Se omite `code` cuando no se proporciona. Una respuesta puede llevar un código principal y varios mensajes en `errors`.

En `get`, una consulta exitosa devuelve `errors: null`. Un `PublicRestException` puede llevar solo el mensaje general si se le pasa una lista vacía, que se serializa como `errors: []`. La fábrica rechaza estados fuera de `4xx`, una lista nula y mensajes, detalles o códigos en blanco. Si se lanza `ResponseStatusException` de Spring dentro de la consulta, `get` responde con `500` genérico y registra el diagnóstico. La aplicación puede declarar un `4xx` propio con `PublicRestException`.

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

| Caso observado | Decisión para migrar |
|---|---|
| Consulta de producto por ID en Delivery | Buen candidato para `get`. El servicio ya ofrece un `Optional` que el controlador convierte a `null` para usar la API anterior. |
| Consulta por ID que hoy pasa `Optional.empty()` como dato | Comparar el resultado actual con el `404` de `get`. Adoptar el nuevo contrato cuando el cambio esté acordado y cubierto por una prueba. |
| Alta que devuelve `201` y alta que devuelve `200` | Migrar la primera con `create`. Para la segunda, usar `execute` con el estado vigente mientras ese sea el contrato del cliente. |
| Listado paginado o búsqueda con filtros | El servicio conserva los filtros y la consulta. Usar `execute` con el resultado paginado actual. Para una lista simple, usar `getAll` si el cliente espera el cuerpo nuevo y acepta una colección vacía en `data`. |
| Cancelación, confirmación o actualización parcial | Si devuelve un resultado, usar `execute` con el estado acordado. Para eliminar o revocar con `204`, usar `delete`. |
| Login, PIN, webhook y otros flujos especiales | Conservar el status, el cuerpo y los encabezados que necesita cada cliente. Verificar el login y los filtros de seguridad de forma independiente del formato común, y mantener encabezados del endpoint como `Cache-Control: no-store`. |
| GraphQL y STOMP | Mantener sus mecanismos de respuesta propios. |

## Orden de implementación y criterio de cierre

1. **Consulta individual.** `get`, `RestResponse<T>` y `PublicRestException` están implementados. Las pruebas de la librería cubren recurso existente, ausencia, error público con y sin código, varios detalles y fallo inesperado. [Pruebas](../src/test/java/com/issora/core/rest/RestResponsesTest.java)
2. **Publicación y piloto.** Verificar el JAR instalado con el consumidor Maven independiente, publicar la versión y probar el artefacto remoto. Migrar un controlador de un proyecto disponible y comparar el contrato anterior con el nuevo mediante pruebas de integración locales o en CI.
3. **Ampliación por uso.** Incorporar `create` y `getAll` a partir de los casos revisados. Añadir `execute` y `delete` cuando se vayan a migrar controladores que los necesiten. Cada incorporación debe simplificar un caso representativo y conservar el comportamiento que el consumidor espera.
4. **Evaluación posterior.** Los métodos adicionales se justifican cuando el caso observado tenga un comportamiento propio o cuando reduzca trabajo repetido que los métodos anteriores dejan en el controlador.

Se cierra cada capacidad cuando el controlador habitual usa una sola llamada, el cliente recibe el estado y cuerpo acordados, el consumidor puede seguir definiendo sus errores públicos y la suite existente de IssoraCore pasa. [Plan de implementación](plan-implementacion.md) · [Plan de verificación y validación](plan-verificacion-validacion.md)
