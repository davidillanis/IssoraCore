# Plan de implementación de IssoraCore

## Resultado esperado

La primera entrega termina cuando una versión de IssoraCore está **publicada en GitHub Packages y adoptada en un controlador piloto**. Ese controlador consulta un recurso con una sola llamada a la librería. Los estados y mensajes habituales salen del Core. Si la aplicación necesita un error público propio, puede proporcionar el estado HTTP, el detalle y un código opcional.

El proyecto se entrega por capacidades utilizables. La consulta individual es la primera. Después se incorporan la validación de solicitudes, los listados y la paginación. Se mantiene un solo JAR y las aplicaciones pueden migrar controlador por controlador. [Arquitectura recomendada](arquitectura.md) · [Propósito y alcance](../DISENO-ISSORACORE.md)

## Orden de trabajo

| Fase | Entregable | Depende de |
|---|---|---|
| 0. Línea base y contrato | Comportamiento de la consulta individual acordado y verificable | Pruebas y API actuales |
| 1. Nueva utilidad REST | `RestResponses.get`, su respuesta y la extensión para errores públicos | Fase 0 |
| 2. Verificación del JAR | Consumo de la nueva API desde un proyecto Maven y comprobación HTTP | Fase 1 |
| 3. Publicación | Versión disponible y resoluble desde GitHub Packages | Fase 2 |
| 4. Adopción piloto | Un controlador usa la versión publicada, con evidencia de que simplifica su implementación | Fase 3 |
| 5. Solicitudes y listados | Operaciones explícitas para entradas validadas y colecciones | Aprendizajes de la fase 4 |
| 6. Paginación y ampliación | Ejemplo de listado paginado y compatibilidad comprobada | Fase 5 |

**El primer hito abarca las fases 0 a 4.** Las fases 5 y 6 son entregas posteriores y pueden publicarse por separado.

El [plan de verificación y validación](plan-verificacion-validacion.md) define los casos de prueba, la evidencia y el criterio de aceptación del piloto.

## Cómo ejecutar el plan

- [x] **0.** Guardar la referencia revisada, el resultado de las pruebas y la matriz del contrato. [Línea base de la Fase 0](fase-0-linea-base.md)
- [x] **1.** Implementar la consulta individual y verificarla mediante pruebas de la librería.
- [x] **2.** Consumir el JAR local desde otro proyecto Maven y verificar su respuesta HTTP.
- [ ] **3.** Publicar el artefacto y descargarlo desde un repositorio Maven local vacío.
- [ ] **4.** Migrar un controlador piloto y registrar la comparación.
- [x] **5.** Entregar las operaciones de validación y listado conforme a sus propios contratos.
- [x] **6.** Verificar el contrato de paginación y extender el uso.

Al cerrar cada fase, registrar en el cambio correspondiente **qué se entregó, cómo se comprobó y qué quedó pendiente**. La primera comprobación se hace sobre IssoraCore. Para contrastarla se eligen los casos útiles que estén disponibles y se documenta qué aportó cada uno.

## Fase 0 · Establecer la línea base y el contrato

1. Ejecutar las pruebas existentes con `./mvnw test` y registrar el resultado junto con la versión revisada.
2. Revisar `BaseResponseUtils`, `ResponseStatusDTO` y las pruebas actuales. Identificar qué comportamientos debe conservar la API existente al agregar la nueva.
3. Buscar dos consultas representativas en los proyectos que estén al alcance. Pueden pertenecer al mismo proyecto. Si falta un caso, crear un ejemplo pequeño que reproduzca la situación. Guardar en IssoraCore las expectativas relevantes para poder repetir la verificación.
4. Escribir cómo debe verse la llamada desde un controlador. La firma propuesta recibe un `Supplier<Optional<T>>`. Si el servicio devuelve valores anulables, comprobar en el ejemplo cuánto cuesta adaptarlo con `Optional.ofNullable`.
5. Dejar acordada la siguiente matriz antes de desarrollar.

| Caso | Resultado esperado en la API nueva |
|---|---|
| La consulta devuelve un recurso | `200` con el recurso en `data`. |
| La consulta devuelve `Optional.empty()` | `404` con el detalle predeterminado. |
| Se lanza `ResourceNotFoundException` | `404` con el detalle público cuando se ha indicado. |
| Se lanza `ConflictException` | `409` con el mensaje público de la excepción. |
| La aplicación declara un error público propio | El estado `4xx` elegido, los detalles públicos y el código opcional. |
| La consulta falla de forma inesperada o el proveedor devuelve `null` en lugar de un `Optional` | `500` con un mensaje genérico. El diagnóstico técnico queda en el registro del servidor. |

### Qué revisar en la línea base

| Referencia | Qué registrar |
|---|---|
| [Pruebas actuales de respuestas REST](../src/test/java/com/issora/core/infrastructure/util/BaseResponseUtilsTest.java) | Estados, errores públicos y genéricos, tratamiento de fallos inesperados y el contrato actual de listados. |
| [DTO actual de respuesta](../src/main/java/com/issora/core/infrastructure/dto/response/ResponseStatusDTO.java) | Qué campos ya viajan en el JSON y cuál es la estructura de `errors`. |
| Dos consultas representativas | Cómo recibe el recurso cada controlador, si el servicio devuelve `Optional` o un valor anulable, cómo representa la ausencia y qué responsabilidades conserva la aplicación. |
| Resultado de Maven | Referencia revisada, versión de Java, comando ejecutado y resultado. Si falla una prueba anterior al cambio, registrar y resolver la causa antes de usarla como referencia de compatibilidad. |

**Cierre.** La línea base queda registrada y se puede explicar la diferencia entre una consulta que confirma la ausencia del recurso y una consulta que falla.

## Fase 1 · Implementar la consulta individual

1. Agregar `RestResponses.get` en `com.issora.core.rest`. La operación ejecuta la consulta una sola vez y devuelve un `ResponseEntity`.
2. Agregar `RestResponse<T>` para la API nueva. El cuerpo conserva `isSuccess`, `message`, `errors` y `data`. Cuando se proporciona un `code`, identifica el error principal. El JSON omite ese campo cuando no se proporciona y conserva `errors` como lista de mensajes.
3. Agregar `PublicRestException` para que cada aplicación declare un estado `4xx`, un mensaje general, una lista de detalles públicos y un código opcional. Definir y probar qué entradas se rechazan al construirla, incluido un estado fuera de la familia `4xx`.
4. Reconocer las excepciones públicas existentes y reutilizar su clasificación cuando sea aplicable. Registrar los fallos inesperados y emitir un mensaje público genérico.
5. Cubrir la matriz de la fase 0 con pruebas. Incluir un error propio con código, otro sin código, varios detalles en una misma respuesta y una excepción interna con un mensaje que no debe aparecer en el cuerpo. Comprobar que la consulta se ejecute una sola vez.
6. Ejecutar las pruebas existentes junto con las nuevas. La API anterior mantiene sus firmas, su DTO y sus resultados durante la adopción.

### Secuencia recomendada de implementación

| Tarea | Qué cambia en IssoraCore | Cómo comprobarla |
|---|---|---|
| **1.1 · Cuerpo de respuesta** | Implementar `RestResponse<T>` en el paquete nuevo. Representar el éxito con datos y los fallos con una lista de detalles. Configurar la omisión de `code` cuando no tenga valor. | Comprobar en fase 2 que Spring MVC serializa `isSuccess` como se espera y que `errors` sigue siendo un arreglo. |
| **1.2 · Consulta habitual** | Implementar `RestResponses.get` con el estado de éxito y el de ausencia predeterminados. | Usar una consulta que devuelva un valor y otra que devuelva `Optional.empty()`. Contar las invocaciones en una prueba y comprobar que la consulta se llama una sola vez. |
| **1.3 · Errores conocidos y propios** | Clasificar las excepciones públicas conocidas y aceptar un error explícito de la aplicación con su estado y detalles. | Probar el estado indicado, el mensaje general, el orden de los detalles y la presencia u omisión del código. Rechazar estados como `200` y `500` al construir un error público propio. |
| **1.4 · Fallo inesperado** | Mantener el diagnóstico en el registro del servidor y construir una respuesta con un mensaje genérico. | Lanzar una excepción con un diagnóstico reconocible. Comprobar que se registra y que el cuerpo solo expone el mensaje público. |
| **1.5 · Regresión** | Mantener la entrada existente durante la adopción. | Ejecutar sus pruebas y verificar en la fase 2 que un endpoint antiguo conserva su contrato HTTP. |

### Ejemplo de uso que debe quedar disponible

```java
@GetMapping("/resources/{id}")
ResponseEntity<RestResponse<ResourceDto>> find(@PathVariable UUID id) {
    return RestResponses.get(() -> resourceService.findById(id));
}
```

La prueba del caso común usa un servicio que devuelve `Optional<ResourceDto>`. Para un servicio anulable, comparar esa llamada con `RestResponses.get(() -> Optional.ofNullable(resourceService.findById(id)))`. En ambos casos, las decisiones de negocio y la consulta siguen en el servicio. Los cambios de API se justifican con lo que se observe al usarla.

**Cierre.** El controlador puede usar la operación habitual con una sola llamada y un consumidor puede expresar un error propio sin tocar el código de IssoraCore.

La consulta individual se implementó en `com.issora.core.rest`. `./mvnw -o -B -ntp clean verify` empaquetó el JAR con 86 pruebas aprobadas, incluidas las de regresión de `responseCore`. [Pruebas de la consulta](../src/test/java/com/issora/core/rest/RestResponsesTest.java) · [Pruebas de errores propios](../src/test/java/com/issora/core/rest/PublicRestExceptionTest.java)

## Fase 2 · Verificar la integración HTTP y el JAR

1. Ampliar [consumer-smoke](../consumer-smoke/) con un controlador de ejemplo que importe la nueva API desde el JAR instalado. El proyecto consumidor declara su dependencia web de Spring, tal como requiere el POM de la librería.
2. Comprobar con Spring MVC los estados y el JSON de los casos de éxito, ausencia, error propio y fallo inesperado. Verificar la omisión de `code`, el formato de la lista `errors` y la ausencia de diagnósticos internos en el cuerpo.
3. Añadir una comprobación de un controlador que siga usando `responseCore`. Comparar su estado y su JSON con el contrato previo.
4. Ejecutar la compilación y la verificación del consumidor.

```bash
./mvnw clean verify
bash consumer-smoke/verify.sh
```

### Qué comprobar en el consumidor Maven

| Caso | Estado y comprobaciones sobre la respuesta HTTP real |
|---|---|
| Éxito | `200`, `isSuccess: true`, el recurso en `data` y el campo `code` ausente. |
| Recurso inexistente | `404`, `isSuccess: false` y el mensaje público predeterminado o el detalle que aporta la aplicación. |
| Error propio | El estado `4xx` que aporta la aplicación y el código exacto si se proporcionó. Si se omite el código, verificar que la propiedad esté ausente. |
| Varios detalles | `errors` contiene dos o más textos en el orden esperado. Un solo código principal puede acompañar varios detalles. |
| Fallo inesperado | `500` y un cuerpo genérico. Verificar también que un mensaje técnico de prueba no aparezca en la respuesta. |
| API existente | Comparar un endpoint que usa `responseCore` con el estado y el cuerpo registrados en la línea base. |

**Evidencia.** Conservar el resultado de las pruebas de Maven y el árbol de dependencias generado por `consumer-smoke/verify.sh`. El test HTTP debe importar la API desde la dependencia de Maven del consumidor.

**Cierre.** El JAR se consume desde un proyecto Maven independiente, pasan las pruebas HTTP y el chequeo de dependencias, y existe un ejemplo reproducible sin necesitar acceso a un proyecto concreto del workspace.

La compilación limpia del Core pasó con **86 pruebas**. El script del consumidor instaló `com.issora.core:issora-core:0.3.1` en un repositorio Maven local aislado y pasó con **17 pruebas**. Spring MVC verificó 10 respuestas de `RestResponses.get` y reprodujo los seis estados y cuerpos JSON de `responseCore` registrados en la Fase 0. Los reportes de Surefire y el árbol resuelto se generan en `consumer-smoke/target/`. [Controlador de ejemplo](../consumer-smoke/src/test/java/com/issora/core/test/LookupExampleController.java) · [Pruebas HTTP](../consumer-smoke/src/test/java/com/issora/core/test/RestContractSmokeTest.java)

## Fase 3 · Publicar la primera entrega

1. Elegir la versión a publicar después de comprobar los cambios respecto a la última versión disponible. La incorporación de una API que convive con la existente es un cambio aditivo mientras sus contratos previos se mantengan.
2. Actualizar las coordenadas en el POM, el POM de `consumer-smoke` y la documentación de instalación. Preparar notas con la API nueva, el ejemplo de una sola llamada, los errores propios y la migración gradual.
3. Repetir la verificación con las coordenadas de publicación. Publicar mediante la [guía del repositorio](../deploy.md) cuando estén disponibles los permisos y las credenciales de publicación.
4. Resolver el paquete desde GitHub Packages con un repositorio Maven local aislado. Ejecutar la prueba del consumidor con ese artefacto para comprobar que se está usando la versión publicada.

### Comprobación de publicación

- Antes de publicar, identificar la versión elegida y comprobar que las coordenadas se refieren a la misma entrega en ambos POM y en los ejemplos de instalación.
- Después de publicar, configurar el repositorio GitHub Packages en el perfil Maven usado para la comprobación. Usar el acceso de lectura del consumidor y un directorio Maven local nuevo.
- Ejecutar el consumidor directamente en el repositorio local vacío. Esta comprobación empieza con la descarga del artefacto. El script `consumer-smoke/verify.sh` se usa para la verificación previa a la publicación, porque instala el JAR localmente.
- Registrar las coordenadas descargadas y el resultado HTTP del consumidor. Si falla la resolución, distinguir entre acceso al repositorio, coordenadas incorrectas y un paquete que todavía no está disponible.

Desde la revisión de la versión publicada (`f051c52` para `0.3.2`), activa el perfil `github-packages` del consumidor y usa un archivo de configuración Maven con la credencial de lectura.

```bash
issora_release_repo=$(mktemp -d)
mvn -B -ntp -f consumer-smoke/pom.xml -Pgithub-packages \
    -s ~/.m2/issora-read-settings.xml -Dmaven.repo.local="$issora_release_repo" test
```

**Cierre.** Un consumidor independiente descarga la versión publicada y puede ejecutar la prueba de la nueva API. Registrar la versión y el resultado de esa comprobación.

Maven publicó `com.issora.core:issora-core:0.3.2` en GitHub Packages. Antes de publicar pasaron 86 pruebas del Core y 17 del consumidor con el JAR instalado localmente. La Fase 3 queda pendiente de V10, que usa una credencial de lectura y un repositorio Maven local vacío para ejecutar el consumidor con el JAR descargado. [Notas de la versión](../README.md#cambios-en-032) · [Matriz de verificación](plan-verificacion-validacion.md#matriz-del-primer-hito)

## Fase 4 · Adoptar la versión publicada en un proyecto piloto

1. Elegir un proyecto disponible con una consulta REST representativa, pruebas ejecutables y posibilidad de comparar el contrato HTTP. Cualquier proyecto compatible puede servir. Los proyectos actuales del workspace son candidatos según su disponibilidad.
2. Registrar el estado HTTP y el cuerpo JSON del endpoint antes del cambio para éxito, ausencia y un fallo relevante. Cuando exista un cliente que interprete la respuesta, comprobar cómo consume los campos.
3. Adoptar la versión publicada y migrar un controlador a `RestResponses.get`. Mantener las reglas de acceso y negocio en el servicio de la aplicación. Incorporar un error público propio solo si el caso lo requiere.
4. Ejecutar las pruebas del piloto. Comparar el controlador antes y después y registrar qué decisiones dejó de repetir. Verificar que los cambios de contrato, si los hay, son intencionales y que el cliente puede interpretarlos.
5. Guardar una nota de adopción con el ejemplo, el resultado y los ajustes que convenga incorporar a IssoraCore. Si el piloto descubre una incompatibilidad, revertir su cambio de llamada o dependencia, corregir la librería y validar la versión corregida antes de volver a adoptarla.

### Cómo comparar el piloto

| Aspecto | Antes | Después |
|---|---|---|
| Código del controlador | Identificar dónde decide el estado y arma la respuesta. | Mostrar la llamada a `RestResponses.get` y qué trabajo asume IssoraCore. |
| Contrato HTTP | Registrar el estado y cuerpo en éxito, ausencia y el error más relevante. | Verificar las mismas situaciones y documentar cualquier cambio intencional. |
| Error de la aplicación | Identificar qué texto o estado usa el cliente, si aplica. | Confirmar que el consumidor puede seguir proporcionando ese detalle y su código opcional. |
| Reversión | Registrar la dependencia y llamada originales. | Si el problema está en el contrato nuevo, volver a la llamada anterior. Si está en la resolución o en la compatibilidad del JAR, volver también a la dependencia anterior. Repetir las pruebas del endpoint. |

La nota del piloto incluye **la versión publicada, el endpoint seleccionado, la comparación de uso y el resultado de las pruebas**. Si se necesita desplegar el piloto como parte de la adopción, usar el entorno de prueba disponible del proyecto y comprobar el mismo endpoint allí.

**Cierre del primer hito.** La versión está publicada, un controlador piloto la usa y el caso habitual requiere una sola llamada. IssoraCore cubre el comportamiento común y la aplicación puede definir su error público cuando lo necesita.

## Fase 5 · Incorporar solicitudes validadas y listados

### Solicitudes validadas

- Elegir una operación real, como crear un recurso, y fijar su estado de éxito. Reutilizar la conversión existente de `BindingResult`.
- Devolver `400` con los errores de campo y globales. Verificar que la acción se ejecuta una sola vez cuando la entrada es válida y que permanece sin ejecutar cuando hay errores de validación.
- Comprobar que un código principal de validación puede acompañar varios mensajes y que la aplicación puede conservar sus reglas y mensajes.

### Listados

- Definir el contrato de una colección vacía antes de elegir la firma. Para la API nueva, evaluar `200` con una lista vacía cuando simplifique el consumo. La operación existente mantiene su comportamiento durante la adopción.
- Verificar lista con elementos, lista vacía, error público y fallo inesperado en los casos donde corresponda.
- Agregar la capacidad cuando mejore el controlador representativo. Publicar solicitudes y listados juntos únicamente si cada capacidad está lista para adoptarse.

### Escenarios de cierre por operación

| Operación | Escenarios mínimos |
|---|---|
| Solicitud validada | Entrada válida, error en un campo, error global, dos errores simultáneos, error público de negocio y fallo inesperado. Comprobar el estado de éxito elegido para esa operación. |
| Listado | Elementos presentes, colección vacía con el estado acordado, error público y fallo inesperado. El proyecto conserva la consulta y la selección de datos. |

**Cierre.** Cada operación tiene una llamada representativa, pruebas de contrato HTTP y un camino de adopción independiente.

`RestResponses.create` devuelve `201` después de una validación exitosa y `400` con errores de campo y globales cuando Spring registra problemas. El consumidor puede aportar un código principal. `RestResponses.getAll` devuelve `200` con una lista en `data`, incluso cuando está vacía. Los casos E01 y E02 pasan desde el JAR de desarrollo `0.3.3-SNAPSHOT`. El consumidor también verifica el `204` de la API anterior para una lista vacía. [Controlador de ejemplo](../consumer-smoke/src/test/java/com/issora/core/test/CatalogExampleController.java) · [Pruebas HTTP](../consumer-smoke/src/test/java/com/issora/core/test/CatalogContractSmokeTest.java)

## Fase 6 · Consolidar paginación y extender la adopción

1. Usar `PageRequestDTO` y `PageResponseDTO` en un listado REST de ejemplo. Comprobar los valores predeterminados existentes y documentar el tratamiento de un tamaño fuera de rango.
2. Demostrar cómo una aplicación proporciona sus campos de ordenación y su desplazamiento máximo usando la variante con límites. Verificar página sin elementos, límites y metadatos del resultado.
3. Documentar el uso que ya resuelva el caso con pocas llamadas. Agregar otra utilidad de paginación cuando el ejemplo muestre que falta una capacidad reutilizable.
4. Extender la adopción a los proyectos disponibles que obtengan un beneficio concreto. Evaluar la retirada de API antigua cuando exista evidencia de que se puede migrar y una versión apropiada para el cambio.

### Casos para comprobar la paginación

| Entrada o resultado | Qué verificar |
|---|---|
| Página y tamaño omitidos | El comportamiento actual usa página `0` y tamaño `10`. |
| Tamaño superior a `100` | El comportamiento actual usa el tamaño predeterminado. Si se propone un rechazo explícito, definirlo en una entrada nueva y comprobar su efecto en el cliente. |
| Campo de ordenación no permitido | La variante con límites rechaza el campo. El proyecto elige los campos que admite. |
| Desplazamiento en el límite o por encima | Se admite el máximo configurado y se rechaza el exceso en la variante con límites. |
| Página sin datos | Verificar contenido vacío y metadatos del contrato de página que use la aplicación. |

**Cierre.** Existe un listado paginado reproducible, se usan las convenciones acordadas y cada aplicación conserva sus decisiones de consulta y ordenación.

`GET /catalog/page` del consumidor ejecuta una consulta paginada con `RestResponses.execute` y devuelve `PageResponseDTO.of(page)`. El ejemplo admite ordenar por `id` o `name` y configurar un desplazamiento máximo inclusivo de 20. Un atributo fuera de la lista o un desplazamiento superior producen un `400` público. Las pruebas verifican página 0 y tamaño 10 por defecto, recuperación del tamaño 10 fuera de rango, orden descendente y metadatos de una página vacía. [Ejemplo paginado](../consumer-smoke/src/test/java/com/issora/core/test/CatalogExampleController.java) · [Pruebas HTTP](../consumer-smoke/src/test/java/com/issora/core/test/CatalogContractSmokeTest.java)

### Adopción probada en Andiva

En una copia local de Andiva, commit `196fbf2`, se probaron tres rutas de `PassengerController` con `0.3.3-SNAPSHOT`. Cada método devuelve un `ResponseEntity<RestResponse<…>>` con el tipo de datos que ya entrega el servicio. Las rutas, los permisos y la consulta permanecen en Andiva.

| Operación | Llamada del controlador | Contrato comprobado |
|---|---|---|
| Guardar un destino | `RestResponses.create(binding, () -> destinationSavedService.save(kind, request, principal))` | `201` para una solicitud válida y `400` con dos errores si faltan los datos requeridos. |
| Sugerir destinos | `RestResponses.getAll(() -> destinationSavedService.suggestNames(search, pageRequestDTO))` | `200` con una lista vacía cuando no hay coincidencias. |
| Listar destinos | `RestResponses.execute(HttpStatus.OK, () -> destinationSavedService.list(page, principal))` | `200` con el contenido y los metadatos de la página. Un tamaño de 101 usa el tamaño 10. |

La verificación local obtuvo 98 pruebas aprobadas en la librería y 35 en el consumidor Maven. En Andiva pasaron las mismas cuatro pruebas HTTP con la versión de origen `0.2.9` y con la copia migrada a `0.3.3-SNAPSHOT`. La adopción probada usa una versión de desarrollo instalada localmente. La integración en las ramas de las aplicaciones puede usar la siguiente versión que se publique. [Matriz E01–E03](plan-verificacion-validacion.md#entregas-posteriores)

## Qué se revisa en cada entrega

- **Simplicidad.** La llamada habitual requiere menos trabajo que construir la respuesta a mano.
- **Compatibilidad.** Las pruebas existentes siguen pasando y los cambios observables se explican en la guía de adopción.
- **Extensibilidad.** Un consumidor puede definir su error público sin modificar IssoraCore.
- **Evidencia.** El contrato se verifica en el Core y, cuando corresponde, en un consumidor disponible o de ejemplo. Cambiar de proyecto de referencia mantiene válida la verificación si el caso comprueba el mismo comportamiento.
