# IssoraCore

Librería Java para aplicaciones Spring Boot que reúne respuestas REST y GraphQL, paginación, validación, mapeo de objetos y utilidades comunes. Se distribuye como JAR; no inicia un servidor ni proporciona controladores o esquemas GraphQL.

**Coordenadas Maven:** `com.issora.core:issora-core:0.2.8` · **Java:** 21 · **Spring Boot:** 4.1.0

## Instalación

Para instalar la versión del código fuente en el repositorio Maven local:

```bash
./mvnw clean install
```

En el `pom.xml` de la aplicación consumidora:

```xml
<dependency>
    <groupId>com.issora.core</groupId>
    <artifactId>issora-core</artifactId>
    <version>0.2.8</version>
</dependency>
```

Si consumes la librería desde GitHub Packages, configura el repositorio y las credenciales de Maven según la [guía de publicación e instalación](deploy.md). Los ejemplos de versión de esa guía son antiguos: utiliza la versión indicada en este README o la versión publicada que necesites. Para compilaciones de aplicaciones consumidoras en Docker/Koyeb, consulta la [guía de despliegue](deploy-proyect-koyeb.md).

La aplicación consumidora debe aportar `spring-web` (declarado con alcance `provided` en esta librería), por ejemplo mediante su dependencia web habitual. Los módulos de GraphQL incluidos son DTO y utilidades: no instalan un servidor GraphQL.

### Dependencias principales

| Dependencia | Uso |
| --- | --- |
| `spring-boot-starter` | Componentes básicos de Spring Boot |
| `spring-data-commons` | `Page`, `Pageable` y ordenación |
| `spring-boot-starter-validation` | Validación de solicitudes |
| `spring-web` (`provided`) | `ResponseEntity` y códigos HTTP |
| Jackson (anotaciones y JSR-310) | JSON y tipos de fecha |

## Estructura

```text
com.issora.core
├── application
│   ├── model                 # UserPort, ApplicationPort, DTO de usuarios/notificaciones/billeteras y EOsType
│   └── validation            # OnCreate, OnUpdate
├── domain/exception          # ResourceNotFoundException
└── infrastructure
    ├── dto                   # CoordinateDTO, GenericRequest, GenericResponse, ResponseStatusDTO
    ├── entity                # GenericEntity
    ├── graphql               # GraphQLResponseDTO, PageRequestDTO, PageResponseDTO, GraphQLResponseUtils
    ├── mapper                # MapperObject
    └── util                  # Respuestas, campos, geografía, fecha/hora y enumeraciones
```

## Respuestas REST

`ResponseStatusDTO<T>` contiene `isSuccess`, `message`, `errors` y `data`. Los mensajes de `EMessage` se serializan como texto. La fábrica `of` conserva el valor recibido en `errors`, incluso si es `null`; las respuestas REST correctas creadas por `BaseResponseUtils` usan `errors = null`.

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
return BaseResponseUtils.responseCore(() -> { service.delete(id); });

// Estado de éxito personalizado (con o sin BindingResult).
return BaseResponseUtils.responseCore(bindingResult, HttpStatus.OK,
        () -> service.update(dto));
return BaseResponseUtils.responseCore(HttpStatus.CREATED,
        () -> service.create(dto));
```

| Variante de `responseCore` | Éxito | Error de validación | Recurso ausente | Excepción inesperada |
| --- | --- | --- | --- | --- |
| `(binding, action)` | 201 | 400 | 404 ante `ResourceNotFoundException` | 500 |
| `(binding, status, action)` | `status` o 201 si es `null` | 400 | 404 ante `ResourceNotFoundException` | 500 |
| `(supplier)` | 200 | — | 404 ante `null` o `ResourceNotFoundException` | 500 |
| `(runnable)` | 200 | — | 404 ante `ResourceNotFoundException` | 500 |
| `(status, supplier)` | `status` o 201 si es `null` | — | 404 ante `null` o `ResourceNotFoundException` | 500 |
| `(status, runnable)` | `status` o 201 si es `null` | — | 404 ante `ResourceNotFoundException` | 500 |

Las variantes con `BindingResult` aceptan un resultado `null` del `Supplier` como éxito. Solo los errores de `BindingResult` se clasifican como entrada inválida (400); no se convierte automáticamente cualquier excepción de argumento en 400. El cuerpo de un 404 usa el error público `"Resource not found"` y el de un 500, `"An error has occurred"`: ninguno publica el mensaje de la excepción. Los fallos inesperados se registran en el servidor con su traza.

Para personalizar el estado y mensaje de **éxito**, usa `customResponse`:

```java
return BaseResponseUtils.customResponse(
        HttpStatus.OK, EMessage.SUCCESSFUL,
        () -> service.update(dto));
```

También hay una variante `Runnable` para operaciones sin datos. Las firmas antiguas con `statusFail` y `messageFail` siguen disponibles, pero están obsoletas: esos parámetros ya no alteran la clasificación de errores. `customResponse` devuelve 404 para `ResourceNotFoundException` y 500 para fallos inesperados; no valida automáticamente ni considera error un resultado `null`. Esta clasificación y la eliminación de mensajes de excepción en `errors` cambian el contrato anterior de respuestas.

### Listas y mapeo de DTO

```java
// Ambas devuelven CompletableFuture<ResponseEntity<?>> ya completado.
BaseResponseUtils.list(dtos);
BaseResponseUtils.listResponse(genericResponses);

// Mapeo explícito, síncrono, en el hilo llamador.
BaseResponseUtils.mappedList(entities,
        entity -> new UserDTO(entity.getId(), entity.getName()));
```

`list` acepta cualquier tipo de elemento; `listResponse` requiere elementos `GenericResponse<?>`. Ambas devuelven 200 con la lista, o 204 sin cuerpo si es vacía o `null`. No copian la lista. `mappedList` también devuelve 200/204, requiere un mapper no nulo y propaga las excepciones del mapeo al llamador. Para entidades JPA/Hibernate con relaciones lazy, realiza el mapeo dentro del servicio transaccional mientras estén disponibles las relaciones; este método no abre transacciones. Si quieres separar el servicio de HTTP, convierte allí a DTO y llama a `list(dtos)` desde el controlador.

`asyncList(() -> futuroDeLista)` recibe un `Supplier<CompletableFuture<List<T>>>` donde `T` implementa `GenericResponse<?>`. Produce 200 con elementos, 204 si la lista está vacía, 404 para `ResourceNotFoundException` y 500 ante otros fallos del proveedor o del futuro. Una lista `null` provoca un fallo que se convierte en 500. Las respuestas no incluyen mensajes de excepción; el diagnóstico se registra en el servidor. No gestiona ejecutores, tiempos de espera, cancelación ni límites de concurrencia.

`listMapped(entities, dtoClass)` es la variante heredada para `GenericEntity` y `GenericResponse<?>`: convierte mediante `MapperObject` en el *common pool*. Evita usarla con entidades JPA administradas o relaciones lazy. Ni `list` ni `listResponse` programan una tarea adicional; sus continuaciones no asíncronas pueden ejecutarse inmediatamente en el hilo llamador. Evita modificar las listas concurrentemente.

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

`PageResponseDTO` contiene `content`, `page`, `size`, `totalElements` y `totalPages`; si `content` es `null`, lo reemplaza por una lista vacía. Pagina la consulta antes de construir la respuesta: el límite de `PageRequestDTO` no limita listas ya cargadas.

### Uso de `PageResponseDTO` y `PageRequestDTO` en controladores REST

```java
// Controlador REST con paginación.
@GetMapping("/list")
public ResponseEntity<ResponseStatusDTO<PageResponseDTO<UserResponseDTO>>> list(@Valid PageRequestDTO pageRequestDTO) {
    return BaseResponseUtils.responseCore(() -> userService.list(pageRequestDTO));
}
```

```java
// Servicio
@Transactional(readOnly = true)
public PageResponseDTO<UserResponseDTO> list(PageRequestDTO pageRequestDTO) {
    var pageable = pageRequestDTO.toPageable();
    var users = userRepository.findAll(pageable);
    return PageResponseDTO.of(users.map(UserResponseDTO::toDTO));
}
```

`@Valid` por sí solo no impone límites a `PageRequestDTO`: `toPageable()` aplica los valores predeterminados descritos arriba. Si necesitas rechazar entradas inválidas en lugar de sustituirlas, añade validación en la aplicación consumidora.

## Mapeo de objetos

```java
Map<String, Object> map = MapperObject.toMap(entity, "campoExcluido");
MyDTO dto = MapperObject.toEntity(map, MyDTO.class);
String json = MapperObject.toJson(entity);
MyEntity restored = MapperObject.fromJson(json, MyEntity.class);
```

`MapperObject` utiliza un `ObjectMapper` compartido, con soporte de fechas Java, acceso a campos privados e ignorando propiedades desconocidas al deserializar. `toMap` requiere un origen no nulo; `toEntity` requiere mapa y clase no nulos. `getInstance()` expone el mapper compartido: si lo configuras de nuevo, afectas a todos sus usos. No garantiza una conversión segura de proxies, relaciones cíclicas o grafos JPA/Hibernate arbitrarios; elige explícitamente los datos públicos que quieras exponer.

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

`FieldParserUtils.parse` separa por comas y recorta espacios; la variante con exclusiones elimina campos vacíos y los nombres indicados (coincidencia exacta). Lanza `IllegalArgumentException` si la entrada es nula o vacía, o si no queda ningún campo permitido tras las exclusiones. La variante sin exclusiones no filtra elementos vacíos individuales; valida los nombres permitidos antes de usarlos en consultas.

`CoordinateDTO` acepta pares de latitud/longitud como `double` o `BigDecimal`. `GeoUtils.isPointInside` comprueba un punto respecto a un polígono proporcionado; `CityPolygon` incluye `ANDAHUAYLAS_ZONE` y `SAN_JERONIMO_ZONE` para las dos funciones específicas. `haversineKm` calcula distancia aproximada en kilómetros; `distanceScore` devuelve un valor entre 0 y 1, o 0,5 cuando el máximo es menor o igual a cero. `ConfigUtils` usa la zona horaria de Perú.

## Modelos de integración

`application.model` contiene `UserPort` y `ApplicationPort` (modelos de usuario y aplicación/rol), `EOsType` (`ANDROID`, `IOS`, `WEB`) y DTO de solicitud/respuesta para usuarios, dispositivos, notificaciones y billeteras.

Entre los contratos de billetera se incluyen:

| DTO | Campos |
| --- | --- |
| `WalletAdjustmentRequestPortDTO` | `userId` (`UUID`), `amount` (`BigDecimal`), `message`, `idempotencyKey` |
| `TransferRequestPortDTO` | `userSenderId` y `userReceiverId` (`UUID`), `amount` (`BigDecimal`), `description` |
| `WalletResponsePortDTO` | `id`, saldos (`balance`, `availableBalance`, `blockedBalance`), `currency`, `version`, `status` y fechas de creación/actualización |
| `WalletTransactionResponsePortDTO` | `id`, `amount`, saldos anterior/posterior, `idempotencyKey`, `description`, `externalReference`, `paymentMethod`, `type`, `status` y fecha de creación |

Son contratos de datos compartidos; esta librería no implementa servicios de usuarios o billeteras, persistencia, transferencias, control de idempotencia, envío de notificaciones ni clientes de otros microservicios. Consulta las clases en `src/main/java/com/issora/core/application/model/` para sus campos y tipos exactos.

## Compatibilidad y seguridad

Los códigos HTTP anteriores describen el comportamiento existente para mantener la compatibilidad: las consultas y acciones sin validación pueden responder 404 ante **cualquier** excepción, y las variantes con validación responden 201 por defecto. Las excepciones pueden incluir su mensaje en la respuesta REST o GraphQL; si es `null`, se utiliza `EMessage.ERROR_GENERIC`. No expongas información sensible en esos mensajes y define una política de errores propia si tu aplicación necesita respuestas públicas seguras. IssoraCore no impone base de datos, driver SQL, pool de conexiones, transacciones ni configuración de despliegue.

## Desarrollo

Para ejecutar las pruebas de regresión:

```bash
./mvnw test
```

Las pruebas existentes no son un benchmark ni verifican el rendimiento en una aplicación MVC con Hibernate y una base SQL real.
