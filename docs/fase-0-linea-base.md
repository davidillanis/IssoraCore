# Fase 0 · Línea base y contrato de consulta individual

## Evidencia local

| Comprobación | Resultado |
|---|---|
| Revisión de IssoraCore | `0.3.1`, commit `a9a6f021e93e907cf6fa162d6e38fc449fe88176` |
| Suite de IssoraCore | `./mvnw -o -B -ntp test` con Java 21.0.13.1 y Maven Wrapper 3.9.11. **66 pruebas**, 0 fallos, 0 errores y 0 omitidas. |
| Respuesta HTTP de referencia | Controlador aislado con MockMvc, Spring MVC 7.0.9 y Jackson 3.1.8. Se usaron las clases compiladas de `0.3.1` y, para la comparación con Delivery, el JAR local de `0.2.8`. |
| Código revisado de Delivery | Commit `3bba58acda87a69d2ae4f4f19fb0151961527be1`. Su POM declara IssoraCore `0.2.8`. La revisión de los controladores y servicios fue estática. |

## Contrato vigente de `responseCore`

La siguiente referencia corresponde a `BaseResponseUtils.responseCore(Supplier<T>)`. Para repetir la comparación de [V09](plan-verificacion-validacion.md#matriz-del-primer-hito), usar un controlador que llame a esa sobrecarga con los valores y excepciones de la tabla. Comparar el estado y los valores JSON sin depender del orden de las propiedades. Mantener el orden de los elementos de `errors`.

| Resultado del proveedor en la prueba | Estado | `isSuccess` | `message` | `errors` | `data` |
|---|---|---|---|---|---|
| Devuelve un mapa con `id = 17` | `200` | `true` | `Successful operation` | `null` | `{"id":17}` |
| Devuelve `null` | `404` | `false` | `Resource not found` | `["Resource not found"]` | `null` |
| Entrega `Optional.empty()` como dato | `200` | `true` | `Successful operation` | `null` | `null` |
| Lanza `new ResourceNotFoundException("fixture")` | `404` | `false` | `Resource not found` | `["Resource not found"]` | `null` |
| Lanza `new ConflictException("fixture")` | `409` | `false` | `Conflict` | `["fixture"]` | `null` |
| Lanza `new IllegalStateException("fixture")` | `500` | `false` | `Internal server error` | `["An error has occurred"]` | `null` |

El JSON vigente carece de `code`. `ResourceNotFoundException.withPublicMessage(...)` permite publicar un detalle explícito. Las pruebas de la librería también comprueban que los fallos inesperados se registren en el servidor, que `BindingResult` inválido devuelva `400` con errores de campo y globales sin ejecutar la acción y que `list(List)` devuelva `200` con la lista o `204` si está vacía o es nula. Estos comportamientos forman parte de la regresión de la API vigente. [Pruebas REST](../src/test/java/com/issora/core/infrastructure/util/BaseResponseUtilsTest.java) · [DTO de respuesta](../src/main/java/com/issora/core/infrastructure/dto/response/ResponseStatusDTO.java)

Con el JAR `0.2.8`, devolver `null` produjo `404` con `errors: ["This resource does not exist"]`. Una excepción inesperada produjo `404` e incluyó su mensaje en `errors`. Esas diferencias deben constar al comparar el piloto con su versión de origen.

## Dos consultas de Delivery

### Producto por ID

`GET /product/byId/{id}?fields=id` en `ProductController.byId` pasa a `responseCore` el resultado de `EntityServiceImpl.getByIdFields` convertido con `.orElse(null)`. El servicio devuelve `Optional<Map<String, Object>>`. El controlador conserva la autenticación, el uso de caché y el procesamiento de los campos solicitados. La proyección y la consulta siguen en Delivery.

La llamada candidata entrega el resultado de `getByIdFields` directamente.

```java
return RestResponses.get(() ->
        entityService.getByIdFields(id, FieldParserUtils.parse(fieldsParam), ProductEntity.class));
```

| Caso que debe cubrir el piloto | Respuesta esperada |
|---|---|
| Producto existente con una proyección válida | `200` con los campos solicitados en `data`. |
| Producto inexistente con una proyección válida | `404`. Comparar el detalle público de la respuesta anterior con el de la API nueva. |
| Producto existente y selección sin campos válidos | Mantener el `404` en el primer piloto. El servicio puede entregar `Optional.empty()` antes de consultar el producto. |
| Fallo de persistencia inesperado | `500` con mensaje público genérico. Registrar el cambio de estado frente a `0.2.8` y comprobar que el diagnóstico quede en el servidor. |

El cambio a `400` por una selección sin campos válidos queda para una entrega posterior. En esa entrega, Delivery distinguirá ese caso de un producto ausente, que seguirá dando `404`.

### Consulta administrativa de usuario por ID

`GET /user-role/byId/{uuid}?search=id` en `UserRoleController.byIdAdmin` llama a `UserServiceImpl.byUUID`, que convierte a `null` un resultado vacío de la proyección. La adaptación de ese resultado anulable requiere una sola llamada. El controlador conserva su autorización y Delivery decide qué campos proyectar.

```java
return RestResponses.get(() -> Optional.ofNullable(userService.byUUID(uuid, search)));
```

Con campos válidos, la consulta debe producir `200` si existe el usuario y `404` si está ausente. La adaptación permite conservar el contrato anulable del servicio.

## Contrato de `RestResponses.get` para la Fase 1

La firma usa un `Supplier<Optional<T>>`. Cada llamada ejecuta la consulta una vez. El cuerpo común conserva `isSuccess`, `message`, `errors` y `data`. `code` se omite cuando falta y, si se incluye, tiene un solo valor. Los detalles públicos se conservan en el orden declarado.

| Resultado de la consulta | Respuesta de la API nueva | Verificación prevista |
|---|---|---|
| `Optional.of(recurso)` | `200` con el recurso en `data`. | V01, V08 |
| `Optional.empty()` | `404` con el detalle público predeterminado. | V02 |
| `ResourceNotFoundException` | `404` con detalle predeterminado o el detalle explícitamente público. | V03 |
| `ConflictException` | `409` con el detalle público de la excepción. | V03 |
| Error público propio | El estado `4xx` elegido por la aplicación, mensaje general, detalles y código opcional. El constructor rechaza estados fuera de `4xx`. | V04–V06 |
| Fallo inesperado o proveedor que devuelve `null` en lugar de un `Optional` | `500` con mensaje público genérico y diagnóstico en el registro del servidor. | V07 |

Los estados y el JSON de `responseCore` se vuelven a comparar en V09 con el JAR nuevo. Las peticiones a los endpoints reales de Delivery, su configuración de serialización y la comparación de cualquier diferencia visible quedan para el piloto. [Plan de verificación y validación](plan-verificacion-validacion.md)
