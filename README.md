# IssoraCore

Librería Java para aplicaciones Spring Boot que reúne respuestas REST y GraphQL, paginación, validación, mapeo de objetos y utilidades comunes. Se distribuye como JAR; no inicia un servidor ni proporciona controladores o esquemas GraphQL.

**Coordenadas Maven:** `com.issora.core:issora-core:0.3.1` · **Java:** 21 · **Spring Boot (padre del proyecto):** 4.1.0

## Inicio rápido

1. Necesitas Java 21 y Maven (o el wrapper `./mvnw`). Instala el JAR localmente con `./mvnw clean install` o configúralo desde GitHub Packages como se indica más abajo.
2. Añade `com.issora.core:issora-core:0.3.1` al `pom.xml` de tu aplicación y una dependencia web de Spring MVC: `spring-web` tiene alcance `provided` en IssoraCore y debe aportarlo el consumidor.
3. Utiliza sus clases en tu propia aplicación. Por ejemplo, en un controlador Spring MVC:

```java
import com.issora.core.infrastructure.dto.response.ResponseStatusDTO;
import com.issora.core.infrastructure.util.BaseResponseUtils;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
class HelloController {
    @GetMapping("/hello/{name}")
    ResponseEntity<ResponseStatusDTO<String>> hello(@PathVariable String name) {
        return BaseResponseUtils.responseCore(() -> "Hola, " + name);
    }
}
```

`GET /hello/Ana` devuelve 200. Si serializas su `ResponseStatusDTO` con `MapperObject.toJson` (Jackson 2), el resultado es:

```json
{"isSuccess":true,"message":"Successful operation","errors":null,"data":"Hola, Ana"}
```

IssoraCore **no arranca una aplicación** ni registra este controlador: el ejemplo pertenece al proyecto consumidor. El JSON servido por Spring MVC depende del serializador configurado por esa aplicación; comprueba en ella el formato de `EMessage` (en particular si usa Jackson 3).

### Contenido

- [Instalación y dependencias](#instalación)
- [Estructura](#estructura)
- [Respuestas REST y listas](#respuestas-rest)
- [Respuestas GraphQL](#respuestas-graphql)
- [Paginación](#paginación)
- [Mapeo de objetos](#mapeo-de-objetos)
- [Interfaces y validación](#interfaces-y-validación)
- [Utilidades de campos, geografía y tiempo](#utilidades-de-campos-geografía-y-tiempo)
- [Modelos de integración](#modelos-de-integración)
- [Compatibilidad y seguridad](#compatibilidad-y-seguridad)
- [Desarrollo](#desarrollo)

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
    <version>0.3.1</version>
</dependency>
```

Si consumes la librería desde GitHub Packages, configura el repositorio y las credenciales de Maven según la [guía de publicación e instalación](deploy.md). Los ejemplos de versión de esa guía son antiguos: utiliza `0.3.1` o la versión que hayas publicado. Para compilaciones de aplicaciones consumidoras en Docker/Koyeb, consulta la [guía de despliegue](deploy-proyect-koyeb.md).

La aplicación consumidora debe aportar `spring-web` (declarado con alcance `provided` en esta librería), por ejemplo mediante su dependencia web habitual. Los módulos de GraphQL incluidos son DTO y utilidades: no instalan un servidor GraphQL. `MapperObject` usa Jackson **2** directamente (`com.fasterxml.jackson.*`); no comparte automáticamente la configuración de Jackson de la aplicación.

### Dependencias principales

| Dependencia | Uso |
| --- | --- |
| `spring-boot-starter` | Componentes básicos de Spring Boot |
| `spring-data-commons` | `Page`, `Pageable` y ordenación |
| `spring-boot-starter-validation` | Validación de solicitudes |
| `spring-web` (`provided`) | `ResponseEntity` y códigos HTTP |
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

Para verificar el JAR desde un consumidor Maven independiente, ejecuta `bash consumer-smoke/verify.sh` desde cualquier directorio (requiere Maven, Java 21 y Python 3). El script instala la librería, ejecuta las pruebas de mapeo y las pruebas HTTP con Spring MVC, y guarda el árbol resuelto en `consumer-smoke/target/dependency-tree.json`. Comprueba los mínimos indicados arriba y Jackson 3.1.8 en el consumidor de ejemplo. Ejecuta también este comando en CI al cambiar dependencias o publicar una versión. Al cambiar la versión del JAR, actualiza `consumer-smoke/pom.xml`.

## Estructura

```text
com.issora.core
├── application
│   ├── model                 # UserPort, ApplicationPort, DTO de usuarios/notificaciones/billeteras y EOsType
│   └── validation            # OnCreate, OnUpdate, NonZero y DifferentTransferUsers
├── domain/exception          # ResourceNotFoundException, ConflictException
└── infrastructure
    ├── dto                   # CoordinateDTO, GenericRequest, GenericResponse, ResponseStatusDTO
    ├── entity                # GenericEntity
    ├── graphql               # GraphQLResponseDTO, PageRequestDTO, PageResponseDTO, GraphQLResponseUtils
    ├── mapper                # MapperObject
    └── util                  # Respuestas, campos, geografía, fecha/hora y enumeraciones
```

## Respuestas REST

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

Ejemplo ilustrativo: `UserResponseDTO`, `userService` y `userRepository` son tipos de la aplicación consumidora, no clases provistas por IssoraCore. Proyecta únicamente los campos que quieras exponer.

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
    return PageResponseDTO.of(users.map(user ->
            new UserResponseDTO(user.getId(), user.getName()))); // DTO público propio de la aplicación.
}
```

`@Valid` por sí solo no impone límites a `PageRequestDTO`: `toPageable()` aplica los valores predeterminados descritos arriba. La variante con campos admitidos y desplazamiento máximo debe invocarse explícitamente; si necesitas rechazar página o tamaño inválidos en vez de sustituirlos, añade validación en la aplicación consumidora.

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

En REST, `ResourceNotFoundException` (y el resultado nulo de las consultas) produce 404, `ConflictException` produce 409 y una excepción inesperada produce 500 sin incluir su diagnóstico en `errors`. Los mensajes públicos explícitos de las dos primeras excepciones **sí** aparecen en la respuesta: trátalos como parte de la API. Las variantes con validación responden 201 por defecto si la operación tiene éxito. En GraphQL los errores se expresan en el DTO, no como códigos HTTP; `ConflictException` no tiene tratamiento especial allí y se clasifica como error interno. Define una política de errores propia si tu aplicación necesita reglas adicionales. IssoraCore no impone base de datos, driver SQL, pool de conexiones, transacciones ni configuración de despliegue.

## Desarrollo

Para ejecutar las pruebas de regresión:

```bash
./mvnw test
```

Para comprobar además que un proyecto Maven independiente resuelve y consume el JAR instalado y satisface los mínimos de dependencias, ejecuta `bash consumer-smoke/verify.sh` (requiere `mvn`, Java 21 y Python 3). Las pruebas existentes no son un benchmark ni verifican el rendimiento en una aplicación MVC con Hibernate y una base SQL real.
