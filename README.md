# IssoraCore

Librería Java para aplicaciones Spring Boot que reúne respuestas REST y GraphQL, paginación, validación, mapeo de objetos y utilidades comunes. Se distribuye como JAR; no inicia un servidor ni proporciona controladores o esquemas GraphQL.

**Artefacto Maven** `com.issora.core:issora-core` · **Java** 21 · **Spring Boot del proyecto** 4.1.0

| Versión | Disponibilidad | API REST |
| --- | --- | --- |
| `0.3.2` | Publicada en GitHub Packages | `RestResponses.get`, `RestResponse<T>` y `PublicRestException` |
| `0.3.3` | Versión declarada en el POM de este repositorio; comprobar su publicación remota antes de usarla desde GitHub Packages. | Añade `create`, `getAll`, `execute`, validación compartida e integración MVC optativa |

### Cambios disponibles en el código

La consulta individual ejecuta el proveedor una vez y devuelve `404` para `Optional.empty()`. Los errores públicos pueden llevar un estado `4xx`, varios detalles y un código opcional. La API `BaseResponseUtils` permite migrar controlador por controlador. [Contrato REST](docs/propuesta-rest-responses.md)

El código con versión `0.3.3` también incorpora creación validada, listados que conservan `data: []`, acciones con estado explícito, `execute(binding, ...)` y un advice MVC **optativo** para errores anteriores al controlador. `delete` todavía no está implementado. Los endpoints existentes pueden seguir usando `BaseResponseUtils`; revisa sus diferencias antes de migrarlos. [Guía de migración](docs/guia-migracion-rest.md)

## Inicio rápido

Añade IssoraCore y Spring MVC al POM de tu aplicación. En el controlador, pasa a `RestResponses.get` una consulta que devuelve `Optional<T>`. En este ejemplo hay un producto con ID 17. [Configuración Maven](#instalación)

```java
import com.issora.core.rest.RestResponse;
import com.issora.core.rest.RestResponses;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

@RestController
class ProductController {
    @GetMapping("/products/{id}")
    ResponseEntity<RestResponse<ProductDto>> find(@PathVariable long id) {
        return RestResponses.get(() -> id == 17
                ? Optional.of(new ProductDto(17, "Café")) : Optional.empty());
    }

    record ProductDto(long id, String name) {}
}
```

`GET /products/17` devuelve `200` con el producto en `data`. `GET /products/99` devuelve `404`.

```json
{"isSuccess":true,"message":"Successful operation","errors":null,"data":{"id":17,"name":"Café"}}
```

Con un servicio real, usa `RestResponses.get(() -> productService.findById(id))`. Si el servicio retorna un valor anulable, adáptalo con `Optional.ofNullable(productService.findById(id))` dentro del proveedor. La aplicación define la ruta, los permisos, la consulta y el DTO que expone.

### Contenido

- [Instalación y dependencias](#instalación)
- [Estructura](#estructura)
- [Respuestas REST y listas](#respuestas-rest)
- [Respuestas GraphQL](#respuestas-graphql)
- [Paginación](#paginación)
- [Migración y resultados](#migración-y-resultados)
- [Mapeo de objetos](#mapeo-de-objetos)
- [Interfaces y validación](#interfaces-y-validación)
- [Utilidades de campos, geografía y tiempo](#utilidades-de-campos-geografía-y-tiempo)
- [Modelos de integración](#modelos-de-integración)
- [Compatibilidad y seguridad](#compatibilidad-y-seguridad)
- [Desarrollo](#desarrollo)

## Instalación

### Usar la versión publicada

Registra GitHub Packages en `<repositories>` del POM consumidor. La credencial de solo lectura se configura en un servidor con ID `github` en el `settings.xml` de Maven. [Guía de autenticación](deploy.md)

```xml
<repositories>
    <repository>
        <id>github</id>
        <url>https://maven.pkg.github.com/davidillanis/IssoraCore</url>
    </repository>
</repositories>
```

Añade las dependencias en `<dependencies>`. Si tu aplicación ya tiene un starter MVC de Spring Boot, basta con añadir IssoraCore.

```xml
<dependency>
    <groupId>com.issora.core</groupId>
    <artifactId>issora-core</artifactId>
    <version>0.3.2</version>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-webmvc</artifactId>
</dependency>
```

### Probar el código de este repositorio

Desde la raíz de IssoraCore, instala el código actual con Java 21 y el wrapper de Maven.

```bash
./mvnw clean install
```

Usa esa instalación desde el POM consumidor con la misma versión que declara el POM raíz (`0.3.3` actualmente). **No confundas la instalación local con una publicación remota.** `consumer-smoke/pom.xml` usa esa misma versión para probar el artefacto actual. Para compilaciones de aplicaciones consumidoras en Docker o Koyeb, consulta la configuración de Maven en la guía de despliegue. [Guía de despliegue](deploy-proyect-koyeb.md)

La aplicación consumidora debe aportar `spring-web` y, si activa la integración MVC, `spring-webmvc` y Servlet (declarados con alcance `provided` en esta librería), por ejemplo mediante su starter web habitual. Los módulos de GraphQL incluidos son DTO y utilidades: no instalan un servidor GraphQL. `MapperObject` usa Jackson **2** directamente (`com.fasterxml.jackson.*`); no comparte automáticamente la configuración de Jackson de la aplicación.

### Dependencias principales

| Dependencia | Uso |
| --- | --- |
| `spring-boot-starter` | Componentes básicos de Spring Boot |
| `spring-data-commons` | `Page`, `Pageable` y ordenación |
| `spring-boot-starter-validation` | Validación de solicitudes |
| `spring-web` (`provided`) | `ResponseEntity` y códigos HTTP |
| `spring-webmvc` y `jakarta.servlet-api` (`provided`) | Integración MVC optativa, aportada por la aplicación |
| Jackson 2 (`jackson-annotations`, `jackson-core`, `jackson-databind` y JSR-310) | JSON y tipos de fecha |

### Versiones efectivas en aplicaciones

Las versiones fijadas en el POM de IssoraCore se usan para compilar la librería, pero **no imponen** versiones a las aplicaciones. Si usas el padre de Spring Boot 4.1.0, configura en el POM de tu aplicación los mínimos respaldados por esta librería:

```xml
<properties>
    <spring-framework.version>7.0.9</spring-framework.version>
    <jackson-2-bom.version>2.21.8</jackson-2-bom.version>
    <logback.version>1.6.5</logback.version>
</properties>
```

Si usas otro BOM o gestionas las dependencias de otra manera, asegura al menos `spring-core:7.0.9`, `jackson-databind:2.21.8` y `logback-classic:1.6.5` junto con versiones compatibles de sus respectivas familias. Comprueba el árbol efectivo de **tu aplicación**; estas versiones mínimas no constituyen por sí solas una evaluación de seguridad.

Para verificar el JAR desde un consumidor Maven independiente, **iguala primero la versión de `consumer-smoke/pom.xml` a la del POM raíz** y ejecuta `bash consumer-smoke/verify.sh` desde cualquier directorio (requiere Maven, Java 21 y Python 3). El script instala la librería, ejecuta las pruebas de mapeo y las pruebas HTTP con Spring MVC, y guarda el árbol resuelto en `consumer-smoke/target/dependency-tree.json`. Comprueba los mínimos indicados arriba y Jackson 3.1.8 en el consumidor de ejemplo. Ejecuta también este comando en CI al cambiar dependencias o publicar una versión.

## Estructura

```text
com.issora.core
├── application
│   ├── model                 # UserPort, ApplicationPort, DTO de usuarios/notificaciones/billeteras y EOsType
│   └── validation            # OnCreate, OnUpdate, NonZero y DifferentTransferUsers
├── domain/exception          # ResourceNotFoundException, ConflictException
├── rest                      # RestResponses, RestResponse, PublicRestException y advice MVC optativo
└── infrastructure
    ├── dto                   # CoordinateDTO, GenericRequest, GenericResponse, ResponseStatusDTO
    ├── entity                # GenericEntity
    ├── graphql               # GraphQLResponseDTO, PageRequestDTO, PageResponseDTO, GraphQLResponseUtils
    ├── mapper                # MapperObject
    └── util                  # Respuestas, campos, geografía, fecha/hora y enumeraciones
```

## Respuestas REST

`RestResponses` es la clase que llamas desde un controlador. Sus métodos estáticos ejecutan la consulta o acción que proporciones y devuelven un `ResponseEntity<RestResponse<T>>`. `ResponseEntity` contiene el estado HTTP y `RestResponse<T>` representa el cuerpo JSON. `T` es el tipo de `data`, por ejemplo `ProductDto`, `List<ProductDto>` o `PageResponseDTO<ProductDto>`.

Para código nuevo, preferir `RestResponses`. Los controladores que usan `BaseResponseUtils` siguen siendo compatibles: no sustituirlos sin comparar estado y JSON, especialmente ante `null`, listas vacías y acciones sin resultado. [Guía de migración REST](docs/guia-migracion-rest.md).

| Campo | Cómo se usa |
| --- | --- |
| `isSuccess` | Booleano que indica si la operación terminó correctamente. |
| `message` | Mensaje general. Los éxitos usan `Successful operation`. |
| `data` | Resultado en éxito (`null` está permitido en `execute`). En error se devuelve `null`. |
| `errors` | `null` en éxito. En un error contiene los detalles públicos y puede ser un arreglo vacío. |
| `code` | Identificador opcional, estable y definido por la aplicación para lógica de cliente. Se omite del JSON cuando no hay código. |

Pasa la llamada al servicio **dentro de la lambda**. Así IssoraCore puede ejecutar la operación una vez, convertir un fallo en una respuesta HTTP y, para un alta inválida, omitir la ejecución. El servicio sigue definiendo la consulta, las reglas de negocio y los datos que se exponen.

| Operación | Uso | Respuesta |
| --- | --- | --- |
| `get(consulta)` | Consultar un recurso con `Supplier<Optional<T>>` | `200` con el recurso o `404` si el `Optional` está vacío |
| `create(binding, acción)` | Crear a partir de una solicitud validada | `201` con el recurso creado o `400` con los errores de validación |
| `getAll(consulta)` | Consultar una lista simple | `200` con los elementos. Una lista vacía produce `data: []` |
| `execute(estado, acción)` | Devolver una página, confirmación o resultado con estado explícito | Estado `2xx` seleccionado y cuerpo común. Rechaza `204`, `205` y estados fuera de `2xx` antes de llamar al proveedor |

`create` exige un resultado no nulo; `getAll` exige una lista no nula. `execute` permite `data: null`, pero **siempre devuelve un cuerpo**: un `204` sin cuerpo se construye directamente con Spring MVC. `delete` se reserva para un caso consumidor que justifique incorporarlo. [Contrato JSON y criterio de ampliación](docs/propuesta-rest-responses.md).

### Consultar un recurso con `get`

Si tu servicio ofrece `Optional<ProductDto> findById(long id)`, úsalo directamente. Si el servicio antiguo devuelve `ProductDto` o `null`, usa `Optional.ofNullable` dentro del proveedor. Escoge la línea que corresponda a la firma real del servicio.

```java
// Servicio que devuelve Optional<ProductDto>
return RestResponses.get(() -> productService.findById(id));

// Servicio que devuelve ProductDto anulable
return RestResponses.get(() -> Optional.ofNullable(productService.findNullableById(id)));
```

`Optional.empty()` expresa que la consulta terminó y el recurso está ausente. Si el proveedor devuelve `null` en lugar de un `Optional`, `get` devuelve `500` genérico. Un `404` por ausencia tiene este cuerpo.

```json
{
  "isSuccess": false,
  "message": "Resource not found",
  "errors": ["Resource not found"],
  "data": null
}
```

### Crear un recurso con `create`

Con el código `0.3.3`, coloca `BindingResult` inmediatamente después de `@Valid @RequestBody` en la firma del controlador. Spring valida `ProductRequest` y llena el resultado. Importa `jakarta.validation.Valid`, `jakarta.validation.constraints.NotBlank` y `org.springframework.validation.BindingResult`.

```java
record ProductRequest(@NotBlank(message = "El nombre es obligatorio") String name) {}

@PostMapping("/products")
ResponseEntity<RestResponse<ProductDto>> create(
        @Valid @RequestBody ProductRequest request, BindingResult binding) {
    return RestResponses.create(binding, "INVALID_PRODUCT", () -> productService.create(request));
}
```

`create` ejecuta la acción una vez si la solicitud es válida y devuelve `201` con el DTO creado. Si hay errores, devuelve `400` con los mensajes de campo y de objeto, en el orden del `BindingResult`, sin llamar al servicio. Usa `create(binding, acción)` si el cliente solo necesita los mensajes. Si proporcionas un código, debe contener texto y se usa únicamente en el error de validación. Una solicitud cuyo JSON no se puede leer se gestiona en Spring MVC antes de entrar al controlador.

```json
{
  "isSuccess": false,
  "message": "Validation failed",
  "code": "INVALID_PRODUCT",
  "errors": ["name: El nombre es obligatorio"],
  "data": null
}
```

Si el alta necesita la cabecera `Location`, la aplicación debe construirla a partir del recurso creado. `create` devuelve el estado y el cuerpo. Un resultado `null` de la acción se trata como fallo inesperado.

### Devolver una lista con `getAll`

Con el código `0.3.3`, el servicio devuelve una `List<ProductDto>` ya filtrada y proyectada. El controlador decide qué parámetros recibe y pasa la consulta a `getAll`.

```java
@GetMapping("/products")
ResponseEntity<RestResponse<List<ProductDto>>> list(@RequestParam(defaultValue = "") String prefix) {
    return RestResponses.getAll(() -> productService.findByNamePrefix(prefix));
}
```

Si la búsqueda no encuentra coincidencias, el servicio devuelve `List.of()`. El cliente recibe `200` y puede procesar `data` siempre como arreglo en las respuestas exitosas. Una lista `null` produce `500` genérico.

```json
{"isSuccess":true,"message":"Successful operation","errors":null,"data":[]}
```

### Elegir un estado de éxito con `execute`

Con el código `0.3.3`, usa `execute` cuando la aplicación elige el estado de éxito. Para un resultado inmediato puedes usar `200`. Para una acción aceptada cuyo trabajo sigue pendiente puedes usar `202`, siempre que tu servicio se encargue de ponerla en cola. IssoraCore llama al proveedor de forma síncrona y envuelve su resultado. Si el proveedor devuelve `null`, el cuerpo de éxito contiene `data: null`.

```java
@PostMapping("/exports")
ResponseEntity<RestResponse<ExportReceipt>> startExport() {
    return RestResponses.execute(HttpStatus.ACCEPTED, () -> exportService.enqueue());
}
```

Para una página, devuelve un `PageResponseDTO<T>` desde el servicio y usa `execute(HttpStatus.OK, ...)`. Para un endpoint cuyo contrato exige `204` sin cuerpo, usa `ResponseEntity.noContent().build()` en el controlador, después de ejecutar la operación. [Ejemplo paginado](#uso-de-pageresponsedto-y-pagerequestdto-en-controladores-rest)

Si recibes un `BindingResult` en una actualización, usa `execute(binding, estado, acción)`: devuelve `400` sin ejecutar la acción cuando hay errores. La variante `execute(binding, código, estado, acción)` añade un código solo a ese fallo de validación.

```java
@PutMapping("/products/{id}")
ResponseEntity<RestResponse<Integer>> update(@Valid @RequestBody ProductRequest request,
                                             BindingResult binding, @PathVariable long id) {
    return RestResponses.execute(binding, HttpStatus.OK, () -> productService.update(request, id));
}
```

### Errores anteriores al controlador (optativo)

`RestResponses` solo captura excepciones ocurridas dentro de la acción. Para respuestas `RestResponse` también ante `@Valid` sin `BindingResult`, JSON ilegible, parámetros faltantes y otros errores de Spring MVC, activa explícitamente el advice:

```java
@SpringBootApplication
@Import(IssoraMvcExceptionHandler.class)
public class Application {}
```

Importa `com.issora.core.rest.mvc.IssoraMvcExceptionHandler`. **No se registra automáticamente al añadir el JAR**; evita escanear su paquete si no quieres activarlo. El advice conserva los estados y cabeceras pertinentes, presenta detalles seguros en los errores conocidos y registra los fallos inesperados sin publicar diagnósticos internos. Los fallos de filtros y Spring Security requieren integración propia (`AuthenticationEntryPoint` / `AccessDeniedHandler`). [Alcance y contrato MVC](docs/propuesta-rest-responses.md#errores-previos-al-controlador-integración-mvc-optativa).

### Errores de negocio

Usa `PublicRestException` dentro de la consulta o acción para declarar un fallo que el cliente puede recibir. Este ejemplo devuelve `409` y permite que el cliente identifique el caso por `PRODUCT_EXISTS`.

```java
throw PublicRestException.of(
        HttpStatus.CONFLICT,
        "El producto ya existe",
        List.of("Elige otro nombre."),
        "PRODUCT_EXISTS");
```

Usa `List.of()` si basta el mensaje general. La variante de tres argumentos omite `code`. Para las excepciones comunes, `ResourceNotFoundException` devuelve `404` y puede incluir un detalle con `withPublicMessage(...)`. `ConflictException` devuelve `409` con su mensaje público. Un fallo inesperado, incluida una `ResponseStatusException` lanzada dentro del proveedor, devuelve `500` genérico y queda registrado en el servidor.

```json
{
  "isSuccess": false,
  "message": "El producto ya existe",
  "code": "PRODUCT_EXISTS",
  "errors": ["Elige otro nombre."],
  "data": null
}
```

Para un fallo esperado, declara un estado `4xx` y detalles pensados para el cliente. Un problema de configuración, como pasar un código de validación en blanco a `create` o un estado inválido a `execute`, lanza `IllegalArgumentException` antes de ejecutar la acción. [Pruebas de contrato HTTP](consumer-smoke/src/test/java/com/issora/core/test/CatalogContractSmokeTest.java)

### API compatible para controladores existentes

`ResponseStatusDTO<T>` contiene `isSuccess`, `message`, `errors` y `data`. Los mensajes de `EMessage` se serializan como texto. La fábrica `of` conserva el valor recibido en `errors`, incluso si es `null`; las respuestas REST correctas creadas por `BaseResponseUtils` usan `errors = null`.

Al construir un error de validación desde `BindingResult`, `errors` incluye tanto los errores de campo (`campo: mensaje`) como los globales (`objeto: mensaje`), en el orden recibido. Si Spring no proporciona un mensaje, se conserva el texto `null` tras los dos puntos.

```java
ResponseStatusDTO.of(true, EMessage.SUCCESSFUL, null, data);
ResponseStatusDTO.fromBindingResult(bindingResult, EMessage.ERROR_VALIDATION);
```

`BaseResponseUtils.responseCore` envuelve acciones de controladores REST:

```java
// Alta con validación: 201 si se completa; 400 si hay errores de validación.
return BaseResponseUtils.responseCore(bindingResult, () -> service.create(dto));

// Consulta: 200 con datos; 404 si el resultado es null.
return BaseResponseUtils.responseCore(() -> service.findById(id));

// Acción sin datos de retorno: 200 si se completa.
return BaseResponseUtils.responseCore((Runnable) () -> service.delete(id));

// Estado de éxito personalizado (con o sin BindingResult).
return BaseResponseUtils.responseCore(bindingResult, HttpStatus.OK,
        () -> service.update(dto));
return BaseResponseUtils.responseCore(HttpStatus.CREATED,
        () -> service.create(dto));
```

| Variante de `responseCore` | Éxito | Error de validación | Recurso ausente | Conflicto | Excepción inesperada |
| --- | --- | --- | --- | --- | --- |
| `(binding, action)` | 201 | 400 | 404 ante `ResourceNotFoundException` | 409 | 500 |
| `(binding, status, action)` | `status` o 201 si es `null` | 400 | 404 ante `ResourceNotFoundException` | 409 | 500 |
| `(supplier)` | 200 | — | 404 ante `null` o `ResourceNotFoundException` | 409 | 500 |
| `(runnable)` | 200 | — | 404 ante `ResourceNotFoundException` | 409 | 500 |
| `(status, supplier)` | `status` o 201 si es `null` | — | 404 ante `null` o `ResourceNotFoundException` | 409 | 500 |
| `(status, runnable)` | `status` o 201 si es `null` | — | 404 ante `ResourceNotFoundException` | 409 | 500 |

En la columna de conflicto, 409 significa que la acción lanza `ConflictException`; no se detecta automáticamente un conflicto por el estado del resultado. Las variantes con `BindingResult` aceptan un resultado `null` del `Supplier` como éxito. Solo los errores de `BindingResult` se clasifican como entrada inválida (400); no se convierte automáticamente cualquier excepción de argumento en 400.

En REST, `ResourceNotFoundException` devuelve 404 y el texto público predeterminado `"Resource not found"` en `errors`. Si se necesita una explicación apta para clientes, usa `ResourceNotFoundException.withPublicMessage("...")`: ese texto **sí** se expone en `errors` (no se expone el mensaje interno de los demás constructores). `ConflictException("...")` devuelve 409, `message = "Conflict"` y expone el mensaje suministrado en `errors`; si es nulo o blanco, usa `"Conflict"`. **No incluyas datos sensibles** en estos mensajes públicos. Un fallo inesperado devuelve 500 y `"An error has occurred"` en `errors`, sin publicar el diagnóstico de la excepción; la traza se registra en el servidor. Por ejemplo:

```java
// Alternativas para lanzar desde la lógica de tu aplicación:
if (missingReceipt) {
    throw ResourceNotFoundException.withPublicMessage("No existe el comprobante solicitado");
}
if (alreadyProcessed) {
    throw new ConflictException("Esta operación ya se procesó");
}
```

Para personalizar el estado y mensaje de **éxito**, usa `customResponse`:

```java
return BaseResponseUtils.customResponse(
        HttpStatus.OK, EMessage.SUCCESSFUL,
        () -> service.update(dto));
```

También hay una variante `Runnable` para operaciones sin datos. Las firmas antiguas con `statusFail` y `messageFail` siguen disponibles, pero están obsoletas: esos parámetros ya no alteran la clasificación de errores. `customResponse` devuelve 404 para `ResourceNotFoundException`, 409 para `ConflictException` y 500 para fallos inesperados; no valida automáticamente ni considera error un resultado `null`. Esta clasificación cambia el contrato anterior de respuestas: los errores inesperados ya no incluyen el mensaje de la excepción en `errors`; los mensajes explícitamente públicos de 404 y 409 sí se incluyen.

### Listas y mapeo de DTO

```java
// Ambas devuelven CompletableFuture<ResponseEntity<?>> ya completado.
BaseResponseUtils.list(dtos);
BaseResponseUtils.listResponse(genericResponses);

// Mapeo explícito, síncrono, en el hilo llamador (solo si aún está en la transacción).
BaseResponseUtils.mappedList(entities,
        entity -> new UserDTO(entity.getId(), entity.getName()));
```

`list` acepta cualquier tipo de elemento; `listResponse` requiere elementos `GenericResponse<?>`. Ambas devuelven 200 con la lista, o 204 sin cuerpo si es vacía o `null`. No copian la lista. `mappedList` también devuelve 200/204, requiere un mapper no nulo y propaga las excepciones del mapeo al llamador. **Ni `mappedList` ni `list` abren transacciones**: llamar a `mappedList` desde el controlador después del cierre de la sesión JPA no hace seguras las relaciones lazy. Prefiere separar el servicio de HTTP y proyectar explícitamente mientras la transacción sigue activa:

```java
// En el servicio:
@Transactional(readOnly = true)
public List<UserDTO> listUsers() {
    return userRepository.findAll().stream()
            .map(user -> new UserDTO(user.getId(), user.getName())) // Acceder aquí a las relaciones necesarias.
            .toList();
}

// En el controlador, una vez que el servicio ya devolvió DTOs:
return BaseResponseUtils.list(userService.listUsers());
```

Si invocas `mappedList` **dentro** del servicio transaccional, el mapeo se ejecuta en el hilo llamador, pero el resultado incluye `ResponseEntity` y acopla el servicio a HTTP.

`asyncList(() -> futuroDeLista)` recibe un `Supplier<CompletableFuture<List<T>>>` donde `T` implementa `GenericResponse<?>`. Produce 200 con elementos, 204 si la lista está vacía, 404 para `ResourceNotFoundException`, 409 para `ConflictException` y 500 ante otros fallos del proveedor o del futuro. Una lista `null` provoca un fallo que se convierte en 500. Se aplican las mismas reglas de mensajes públicos que en `responseCore`; el diagnóstico de fallos inesperados se registra en el servidor. No gestiona ejecutores, tiempos de espera, cancelación ni límites de concurrencia.

`listMapped(entities, dtoClass)` está **deprecada**, pero conserva su firma y comportamiento para consumidores existentes: convierte mediante `MapperObject` en una tarea asíncrona sin ejecutor explícito. Evita usarla con entidades JPA administradas o relaciones lazy; cambiar solo el ejecutor no recupera una sesión JPA cerrada. Ni `list` ni `listResponse` programan una tarea adicional; sus continuaciones no asíncronas pueden ejecutarse inmediatamente en el hilo llamador. Evita modificar las listas concurrentemente. La carga lazy real debe comprobarse en pruebas de integración de la aplicación consumidora.

## Respuestas GraphQL

`GraphQLResponseDTO<T>` tiene `isSuccess`, `message`, `errors` y `data`. A diferencia del DTO REST, convierte los errores `null` en una lista vacía.

```java
GraphQLResponseDTO.success(data);
GraphQLResponseDTO.error(EMessage.BAD_REQUEST, "Entrada inválida");
GraphQLResponseDTO.error(EMessage.INTERNAL_SERVER_ERROR, errors);

GraphQLResponseUtils.responseCore(() -> service.findById(id));
GraphQLResponseUtils.responseCore(() -> { service.delete(id); });
```

En la variante `Supplier`, un resultado `null` se convierte en `RESOURCE_NOT_FOUND`; `ResourceNotFoundException` tiene el mismo resultado en ambas variantes. Otras excepciones producen `INTERNAL_SERVER_ERROR` con el texto público `"An error has occurred"`. La variante `Runnable` correcta devuelve datos `null`. Son mensajes del DTO, **no** códigos de estado HTTP. `GraphQLResponseUtils` registra las excepciones inesperadas con su traza en el servidor; las fábricas `GraphQLResponseDTO.error` no registran el DTO ni el mensaje suministrado. Si se pasa un error `null` a la variante `String`, se usa `EMessage.ERROR_GENERIC`.

## Paginación

```java
PageRequestDTO request = new PageRequestDTO(0, 10, "name", EDirection.ASC);
Pageable pageable = request.toPageable();

PageResponseDTO.of(page); // Convierte Page<T>; null genera una respuesta vacía.
PageResponseDTO.empty();
PageResponseDTO.of(content, pageNumber, size, totalElements, totalPages);
```

`PageRequestDTO` usa página 0 si la página es nula o negativa. Un tamaño nulo, menor o igual a 0, o superior a 100 se reemplaza por **10** (no se reduce a 100). `sortBy` nulo o vacío desactiva la ordenación; `direction` nula usa `ASC` (también existe `DESC`). Valida los campos de ordenación permitidos en tu aplicación.

Para entradas no confiables, usa la variante optativa que valida la ordenación y el desplazamiento **antes** de consultar el repositorio:

```java
Pageable pageable = request.toPageable(Set.of("name", "createdAt"), 10_000L);
```

El límite de desplazamiento (`long`) es inclusivo y lo define la aplicación; no puede ser negativo. Se calcula como `página efectiva × tamaño efectivo`, con los mismos valores predeterminados del método original. Un `sortBy` no vacío debe coincidir **exactamente** con un campo permitido (`" name "` no equivale a `"name"`); una lista vacía de campos permite solicitudes sin ordenación. La nueva variante lanza `IllegalArgumentException` si se supera el límite o se solicita un campo no permitido y requiere un conjunto no nulo. El método `toPageable()` sin argumentos permanece sin restricciones de ordenación y desplazamiento por compatibilidad. El consumidor debe proporcionar propiedades válidas para su consulta; para recorrer volúmenes grandes puede convenir paginar por cursor en vez de incrementar el desplazamiento.

`PageResponseDTO` contiene `content`, `page`, `size`, `totalElements` y `totalPages`; si `content` es `null`, lo reemplaza por una lista vacía. Pagina la consulta antes de construir la respuesta: el límite de `PageRequestDTO` no limita listas ya cargadas.

### Uso de `PageResponseDTO` y `PageRequestDTO` en controladores REST

Con el código `0.3.3`, el controlador puede envolver la página mediante `execute`. Importa `PageRequestDTO` y `PageResponseDTO` desde `com.issora.core.infrastructure.graphql.dto`. Este ejemplo usa el DTO, el servicio y el repositorio de usuarios de la aplicación consumidora.

```java
@GetMapping("/users")
ResponseEntity<RestResponse<PageResponseDTO<UserResponseDTO>>> list(PageRequestDTO request) {
    return RestResponses.execute(HttpStatus.OK, () -> userService.list(request));
}
```

En el servicio, aplica los límites antes de consultar la base de datos. El máximo de `10_000` y los campos de ordenación pertenecen al contrato de este endpoint.

```java
public PageResponseDTO<UserResponseDTO> list(PageRequestDTO request) {
    Pageable pageable;
    try {
        pageable = request.toPageable(Set.of("name", "createdAt"), 10_000L);
    } catch (IllegalArgumentException invalidPage) {
        throw PublicRestException.of(
                HttpStatus.BAD_REQUEST,
                "Paginación inválida",
                List.of("Ordena por name o createdAt y usa un desplazamiento máximo de 10000."),
                "INVALID_PAGINATION");
    }
    return PageResponseDTO.of(userRepository.findAll(pageable)
            .map(user -> new UserResponseDTO(user.getId(), user.getName())));
}
```

`GET /users?page=0&size=10&sortBy=name&direction=ASC` devuelve la página completa en `data`. Si no hay resultados, `content` es `[]` y `PageResponseDTO.of(page)` conserva los metadatos de la consulta. El límite se aplica mediante `toPageable(Set, long)`. Si tu aplicación necesita rechazar un tamaño fuera de rango, añade esa regla al contrato de entrada. [Controlador de ejemplo](consumer-smoke/src/test/java/com/issora/core/test/CatalogExampleController.java) · [Pruebas de paginación](consumer-smoke/src/test/java/com/issora/core/test/CatalogContractSmokeTest.java)

## Migración y resultados

Migra un endpoint a la vez. Elige `get`, `create`, `getAll` o `execute` según el estado y el cuerpo que espera el cliente. Conserva las decisiones de autenticación, caché, filtros y persistencia en la aplicación. Al cambiar un listado de `BaseResponseUtils.list` a `getAll`, comprueba que el cliente acepte el cambio de `204` sin cuerpo a `200` con `data: []`.

En el estudio previo se ejecutaron 24 casos de Spring MVC con controladores reales y servicios simulados, cuatro por aplicación antes y cuatro después de usar entonces `0.3.3-SNAPSHOT`; esa evidencia corresponde al artefacto de desarrollo, no demuestra la publicación de `0.3.3`.

| Aplicación | Resultado observado |
| --- | --- |
| Serenazgo, `IncidentCategoriesController` | Conservó `201` en el alta, `400` para una solicitud inválida y `200` para una página vacía. El fallo inesperado del listado pasó de `404` con detalle técnico a `500` genérico. |
| Delivery, `ProductController` | Conservó los estados y campos verificados para altas, errores de validación, páginas vacías y fallos de consulta. |
| Andiva, `PassengerController` | Conservó los resultados verificados para guardado, validación, sugerencias vacías y páginas vacías. |

La comparación cubrió estados y cuerpos HTTP de los endpoints seleccionados. Los filtros de seguridad, la persistencia real y los clientes desplegados requieren verificaciones en el consumidor. [Plan de verificación](docs/plan-verificacion-validacion.md)

## Mapeo de objetos

```java
Map<String, Object> map = MapperObject.toMap(entity, "campoExcluido");
MyDTO dto = MapperObject.toEntity(map, MyDTO.class);
String json = MapperObject.toJson(entity);
MyEntity restored = MapperObject.fromJson(json, MyEntity.class);
```

`MapperObject` utiliza internamente un `ObjectMapper` compartido, con soporte de fechas Java, acceso a campos privados e ignorando propiedades desconocidas al deserializar. `toMap` requiere un origen no nulo; `toEntity` requiere mapa y clase no nulos. `getInstance()` devuelve una **copia independiente**: configurar esa copia ya no cambia las conversiones estáticas ni otras copias. Este cambio de comportamiento puede afectar a consumidores que antes configuraban el mapper global mediante ese método.

Las exclusiones de `toMap` eliminan únicamente claves del primer nivel **después de convertir todo el objeto**; repetir el nombre de una exclusión no produce un error, pero un nombre `null` sí. No evitan procesar campos sensibles, no excluyen datos anidados y no afectan a `toJson`. No son un control de privacidad. Define un DTO de salida específico por aplicación y construye sus campos de forma explícita (por ejemplo, para una vista pública genérica de usuario, solo `id` y `enabled`). `UserResponsePortDTO` incluye DNI, teléfono, domicilio, fecha de nacimiento y correo: no es automáticamente una respuesta pública segura. `UserPort.toString()` solo incluye `id` y `enabled`; no uses la serialización directa del modelo para decidir qué datos registrar o publicar. El mapper tampoco garantiza conversiones seguras de proxies, relaciones cíclicas ni grafos JPA/Hibernate arbitrarios.

## Interfaces y validación

`GenericEntity` define `collectionName()` con el nombre simple de la clase por defecto. `GenericRequest<T extends GenericEntity>` extiende `GenericEntity` y exige `toEntity(Object id)`. `GenericResponse<T extends GenericEntity>` ofrece `listAttributes()`, que devuelve los nombres de los campos declarados en la clase de respuesta.

Los grupos `OnCreate` y `OnUpdate` permiten activar restricciones según la operación:

```java
public record UserRequest(
        @NotBlank(groups = OnCreate.class) String name,
        @NotBlank(groups = OnUpdate.class) String code
) {}

// En un controlador Spring MVC:
@PostMapping
public ResponseEntity<?> create(@Validated(OnCreate.class) @RequestBody UserRequest request,
                                BindingResult bindingResult) {
    return BaseResponseUtils.responseCore(bindingResult, () -> service.create(request));
}
```

## Utilidades de campos, geografía y tiempo

```java
FieldParserUtils.parse("name,email");
FieldParserUtils.parse("name,email", "email"); // ["name"]

CoordinateDTO point = new CoordinateDTO(-13.65, -73.36);
GeoUtils.isPointInside(point, polygon);
GeoUtils.isPointInsideAndahuaylas(point);
GeoUtils.isPointInsideSanJeronimo(point);
double km = GeoUtils.haversineKm(point, anotherPoint);
double score = GeoUtils.distanceScore(km, maxDistanceKm);

LocalDateTime now = ConfigUtils.nowLocal();
ZonedDateTime zoned = ConfigUtils.nowZoned();
Clock clock = ConfigUtils.getPeruClock();
```

`FieldParserUtils.parse` separa por comas, recorta espacios y elimina elementos vacíos, incluso los finales (`"name,,email,"` produce `["name", "email"]`). Conserva los nombres repetidos. La variante con exclusiones además elimina los nombres indicados (coincidencia exacta después de recortar). Lanza `IllegalArgumentException` si la entrada es nula o no queda ningún campo permitido. Valida los nombres permitidos antes de usarlos en consultas.

`CoordinateDTO` acepta pares de latitud/longitud como `double` o `BigDecimal` y sigue siendo mutable. `GeoUtils.isPointInside` comprueba un punto respecto al polígono proporcionado: incluye aristas y vértices exactos, sin margen de tolerancia para puntos cercanos. Las listas públicas `CityPolygon.ANDAHUAYLAS_ZONE` y `SAN_JERONIMO_ZONE` están deprecadas: sus vértices todavía pueden modificarse, pero las funciones `isPointInsideAndahuaylas` e `isPointInsideSanJeronimo` usan copias internas inmutables y **no cambian** cuando alguien modifica esas listas. Pasar las listas públicas directamente a `isPointInside` sigue usando sus valores actuales. Las dos zonas pueden solaparse: ambas funciones pueden devolver `true`; la aplicación decide si necesita una sola jurisdicción.

`haversineKm` calcula distancia aproximada en kilómetros. `distanceScore` devuelve un valor entre 0 y 1 para entradas finitas, o 0,5 si el máximo finito es menor o igual a cero; rechaza `NaN` e infinitos con `IllegalArgumentException`. Estos cambios de comportamiento en bordes, listas modificadas y valores no finitos deben revisarse en los consumidores. `ConfigUtils` usa la zona horaria de Perú.

## Modelos de integración

`application.model` contiene `UserPort` y `ApplicationPort` (modelos de usuario y aplicación/rol), `EOsType` (`ANDROID`, `IOS`, `WEB`) y DTO de solicitud/respuesta para usuarios, dispositivos, notificaciones y billeteras.

Entre los contratos de billetera se incluyen:

| DTO | Campos |
| --- | --- |
| `WalletAdjustmentRequestPortDTO` | `userId` (`UUID`), `amount` (`BigDecimal`), `message`, `idempotencyKey` |
| `TransferRequestPortDTO` | `userSenderId` y `userReceiverId` (`UUID`), `amount` (`BigDecimal`), `description` |
| `WalletResponsePortDTO` | `id`, saldos (`balance`, `availableBalance`, `blockedBalance`), `currency`, `version`, `status` y fechas de creación/actualización |
| `WalletTransactionResponsePortDTO` | `id`, `amount`, saldos anterior/posterior, `idempotencyKey`, `description`, `externalReference`, `paymentMethod`, `type`, `status` y fecha de creación |

### Validación de solicitudes compartidas

Al validar estos DTO con Jakarta Validation (`@Valid` en el consumidor), se aplican las siguientes reglas:

| DTO | Reglas |
| --- | --- |
| `TransferRequestPortDTO` | Ambos usuarios obligatorios y distintos; importe obligatorio y positivo. |
| `WalletAdjustmentRequestPortDTO` | Usuario obligatorio; importe distinto de cero (se admiten positivos y negativos); clave de idempotencia no vacía ni formada solo por espacios. |
| `NotificationAnyRequestPortDTO` | Lista de tokens no vacía, sin tokens nulos o en blanco; título y cuerpo no blancos. |
| `UserCreateRequestPortDTO` | Nombre no blanco; correo obligatorio y con formato de correo. |
| `DeviceRequestPortDTO` | Identificador no blanco y sistema operativo obligatorio; modelo y token FCM opcionales para todos los sistemas. |

Las descripciones, los demás datos de usuario y los campos indicados como opcionales no se validan aquí. Añadir estas restricciones cambia el resultado de `@Valid` frente a versiones anteriores: revisa los clientes que enviaban campos vacíos o importes cero. La clave de idempotencia se exige, pero su unicidad y el procesamiento de las operaciones siguen siendo responsabilidad de la aplicación.

### Proyección parcial de usuarios

`UserPort.toUserResponseProjection()` genera un `UserResponsePortDTO` **sin** `applications` ni roles. `UserResponsePortDTO.toPartialUserPort()` reconstruye solo los campos transportados y deja `applications` en `null` (dato no disponible), incluso si el usuario original tenía una lista vacía. No uses esa conversión para reconstruir un usuario completo o tomar decisiones de autorización. Los métodos anteriores `toUserResponsePort()` y `toPort()` siguen disponibles como delegados deprecados para facilitar la migración. El DTO conserva datos personales: cada aplicación debe decidir qué campos puede publicar; los roles nunca se incluyen por defecto.

Son contratos de datos compartidos; esta librería no implementa servicios de usuarios o billeteras, persistencia, transferencias, control de idempotencia, envío de notificaciones ni clientes de otros microservicios. Consulta las clases en `src/main/java/com/issora/core/application/model/` para sus campos y tipos exactos.

## Compatibilidad y seguridad

Antes de subir de versión, compara los estados y el JSON que consumen tus clientes. En REST, la ausencia se expresa con `Optional.empty()` en `RestResponses.get` o con `null` en la sobrecarga de consulta de `BaseResponseUtils.responseCore`. Trata los detalles públicos como parte del contrato del endpoint. En GraphQL, los estados de error pertenecen al DTO y `ConflictException` se clasifica como error interno. La aplicación define su persistencia, sus transacciones y su configuración de despliegue.

## Desarrollo

Para ejecutar las pruebas de regresión:

```bash
./mvnw test
./mvnw clean verify
```

Para comprobar además que un proyecto Maven independiente resuelve y consume el JAR instalado y satisface los mínimos de dependencias, iguala la versión de `consumer-smoke/pom.xml` a `pom.xml` y ejecuta `bash consumer-smoke/verify.sh` (requiere `mvn`, Java 21 y Python 3). **Antes de publicar**, exige que pasen ambas verificaciones y comprueba el artefacto remoto por separado. Las pruebas existentes no son un benchmark ni verifican el rendimiento en una aplicación MVC con Hibernate y una base SQL real.
