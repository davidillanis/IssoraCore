# Problemas detectados en IssoraCore

Auditoría del 29 de noviembre de 2026 sobre IssoraCore 0.2.8, revisión `63e1853` de `main`.

## Alcance y verificación

Se revisaron las 36 clases de producción, las cinco clases de pruebas, el POM, el README y las guías de publicación y despliegue. La compilación se ejecutó con Java 21 y `./mvnw -o -B package` en una copia temporal. Se generó el JAR y pasaron las 23 pruebas, con cero fallos y cero errores. También se ejecutaron comprobaciones aisladas con datos sintéticos y se inspeccionó la resolución de dependencias de un consumidor Maven mínimo con Spring Boot 4.1.0.

Los resultados se limitan a IssoraCore y al consumidor de prueba. El alcance no incluyó aplicaciones reales, endpoints desplegados, una base de datos ni una auditoría de CVE. Las prioridades reflejan el impacto potencial en los consumidores de la librería.

| Prioridad | Hallazgo | Evidencia |
| --- | --- | --- |
| Alta | [01. Clasificación y exposición de errores](#01-clasificación-y-exposición-de-errores) | Pruebas existentes y comprobación aislada |
| Alta | [02. Versiones efectivas en consumidores](#02-versiones-efectivas-en-consumidores) | Compilación de la librería y resolución Maven de un consumidor mínimo |
| Alta | [03. Validación incompleta de solicitudes](#03-validación-incompleta-de-solicitudes) | Comprobado con Hibernate Validator |
| Alta | [04. Mapeo global y exposición de datos personales](#04-mapeo-global-y-exposición-de-datos-personales) | Revisión del código. El impacto depende del uso |
| Alta | [05. Manejo del token en la guía de Docker](#05-manejo-del-token-en-la-guía-de-docker) | Revisión de la guía y documentación de Docker |
| Media | [06. Pérdida de aplicaciones y roles al convertir usuarios](#06-pérdida-de-aplicaciones-y-roles-al-convertir-usuarios) | Reproducido |
| Media | [07. Errores de validación globales omitidos](#07-errores-de-validación-globales-omitidos) | Reproducido |
| Media | [08. Mapeo asíncrono de entidades JPA](#08-mapeo-asíncrono-de-entidades-jpa) | El cambio de hilo se desprende del código. El fallo con JPA es condicional |
| Media | [09. Geocercas mutables y criterios de borde](#09-geocercas-mutables-y-criterios-de-borde) | Reproducido |
| Media | [10. Ordenación y desplazamiento sin límites adecuados](#10-ordenación-y-desplazamiento-sin-límites-adecuados) | Comprobado hasta la construcción de `Pageable` |
| Media | [11. Cobertura del contrato público](#11-cobertura-del-contrato-público) | Inventario de las pruebas del repositorio |

## 01. Clasificación y exposición de errores

Las variantes de consulta y borrado de `BaseResponseUtils.responseCore` sin `BindingResult` atrapan cualquier excepción y devuelven `404 Not Found`. Las variantes con validación devuelven `500` frente a cualquier excepción de la acción. La librería define `ResourceNotFoundException`, pero estos manejadores no la distinguen de un fallo inesperado. En GraphQL, devolver `null` produce `RESOURCE_NOT_FOUND` en el DTO y lanzar una excepción produce `INTERNAL_SERVER_ERROR` en el DTO.

Con una excepción interna simulada, REST devolvió `404` y conservó el mensaje de diagnóstico en `errors`. GraphQL también puso ese mensaje en `errors` y lo registró como parte de la respuesta. El mismo patrón de usar el mensaje original aparece en las respuestas REST personalizadas y asíncronas. Así, un incidente de servicio puede quedar registrado como un recurso inexistente y los clientes pueden recibir detalles internos si el mensaje los contiene.

La prueba `legacySuccessAndFailureContractsRemainStable` exige el `404` y el mensaje literal para una excepción genérica. El cambio requiere tratar ese comportamiento como parte de una API compartida. La corrección propuesta es clasificar explícitamente los errores de recurso inexistente, las entradas inválidas y los fallos del servidor. Para fallos inesperados, conviene devolver un mensaje público estable y registrar el diagnóstico en el servidor. Las pruebas deberían cubrir cada caso y verificar que el mensaje interno quede fuera del cuerpo público.

[Respuestas REST](src/main/java/com/issora/core/infrastructure/util/BaseResponseUtils.java#L104) · [Creación de errores REST](src/main/java/com/issora/core/infrastructure/util/BaseResponseUtils.java#L281) · [Respuestas GraphQL](src/main/java/com/issora/core/infrastructure/graphql/utils/GraphQLResponseUtils.java#L15) · [Registro GraphQL](src/main/java/com/issora/core/infrastructure/graphql/dto/GraphQLResponseDTO.java#L36) · [Prueba del contrato existente](src/test/java/com/issora/core/infrastructure/util/BaseResponseUtilsTest.java#L15)

## 02. Versiones efectivas en consumidores

El POM fija versiones con el propósito documentado de incorporar correcciones de seguridad. Al usar la librería como dependencia, la gestión de dependencias del consumidor puede establecer versiones distintas. La diferencia se observó con un consumidor mínimo que declara IssoraCore y usa el padre estándar de Spring Boot 4.1.0.

| Dependencia | Compilación de IssoraCore | Consumidor mínimo |
| --- | --- | --- |
| Spring Framework, mediante `spring-core` | 7.0.9 | 7.0.8 |
| Jackson 2, mediante `jackson-databind` | 2.21.8 | 2.21.4 |
| Logback, mediante `logback-classic` | 1.6.5 | 1.5.34 |

La discrepancia confirma que compilar IssoraCore con las versiones fijadas es insuficiente para verificar qué versiones ejecuta una aplicación. Tampoco determina por sí sola el estado de seguridad de un consumidor. Además, `MapperObject` usa Databind directamente, aunque la dependencia llega de forma transitiva a través de `jackson-datatype-jsr310`. Un cambio en esa dependencia intermedia puede romper el mapeador.

La corrección propuesta es declarar las dependencias usadas directamente y verificar el árbol efectivo desde una aplicación de prueba que solo consuma el JAR. Esa prueba debe medir la compatibilidad del consumidor y comprobar las versiones mínimas que se decida respaldar.

[POM y dependencias](pom.xml#L17) · [Imports del mapeador](src/main/java/com/issora/core/infrastructure/mapper/MapperObject.java#L3) · [Maven sobre gestión de dependencias transitivas](https://maven.apache.org/guides/introduction/introduction-to-dependency-mechanism.html)

## 03. Validación incompleta de solicitudes

Hibernate Validator devolvió cero infracciones para una transferencia con ambos identificadores nulos y un importe negativo. Los DTO de transferencia y de ajuste de billetera carecen de restricciones de Bean Validation. Los DTO de notificación masiva por token comprueban que la lista contenga elementos, pero una lista con un único token nulo pasó la validación. Los DTO de creación de usuarios y de registro de dispositivos tampoco declaran restricciones.

La validación de Bean Validation solo cubre las reglas que se hayan definido. Por ello, una aplicación que use estos tipos con `@Valid` todavía necesita validar las reglas de cada operación. En particular, el resultado observado se refiere al contrato de datos. IssoraCore carece de lógica de ejecución de transferencias, ajustes y envíos.

La corrección propuesta es definir primero el contrato de cada operación. Para transferencias, cubrir los identificadores obligatorios y el importe mayor que cero. Para ajustes, determinar si el signo y la obligatoriedad de la clave de idempotencia dependen del tipo de operación. Para notificaciones, validar el contenido de cada token y acordar qué campos del mensaje son obligatorios. Las pruebas deben usar el validador real sobre esos DTO.

[Transferencias](src/main/java/com/issora/core/application/model/dto/request/TransferRequestPortDTO.java#L6) · [Ajustes](src/main/java/com/issora/core/application/model/dto/request/WalletAdjustmentRequestPortDTO.java#L6) · [Notificaciones](src/main/java/com/issora/core/application/model/dto/request/NotificationAnyRequestPortDTO.java#L7) · [Creación de usuarios](src/main/java/com/issora/core/application/model/dto/request/UserCreateRequestPortDTO.java#L5) · [Dispositivos](src/main/java/com/issora/core/application/model/dto/request/DeviceRequestPortDTO.java#L5)

## 04. Mapeo global y exposición de datos personales

`MapperObject` configura la visibilidad de campos privados como `ANY` y su método `getInstance()` entrega la misma instancia mutable del mapeador. Una modificación a través de ese método puede afectar conversiones de otras partes de la aplicación. `toMap` convierte primero todo el objeto y luego elimina claves del primer nivel. Las exclusiones no alcanzan campos anidados y tampoco evitan recorrerlos durante la conversión. La deserialización también ignora propiedades desconocidas, por lo que un cambio de nombre puede pasar inadvertido.

Por separado, `UserPort.toString()` incluye DNI, correo, teléfono, domicilio y fecha de nacimiento. El impacto depende de si la aplicación serializa objetos de dominio directamente o los imprime en registros.

La corrección propuesta es usar DTO de salida con campos explícitos para datos públicos, evitar devolver una referencia mutable al mapeador global y reducir `toString()` a la información operativa necesaria. Las pruebas deben verificar qué campos aparecen tanto en valores anidados como en el texto destinado a registros.

[Configuración del mapeador y exclusiones](src/main/java/com/issora/core/infrastructure/mapper/MapperObject.java#L18) · [Datos incluidos en `toString()`](src/main/java/com/issora/core/application/model/UserPort.java#L148)

## 05. Manejo del token en la guía de Docker

La guía de Docker y Koyeb pasa el token de GitHub mediante `ARG` y lo exporta con `ENV` durante la etapa de compilación. Docker documenta que estas vías pueden conservar datos sensibles en el historial, los metadatos o las atestaciones de procedencia, según el proceso de construcción. El ejemplo usa varias etapas, así que el hallazgo se refiere al manejo del secreto durante la compilación. La revisión no examinó imágenes ni credenciales reales.

La corrección propuesta es mostrar un montaje de secretos de BuildKit disponible únicamente durante el paso de Maven. La guía debería distinguir una credencial de descarga de una credencial de publicación para que cada operación pueda usar permisos mínimos.

[Guía de Docker y Koyeb](deploy-proyect-koyeb.md#L3) · [Secretos de compilación en Docker](https://docs.docker.com/build/building/secrets/) · [Argumentos y variables de compilación en Docker](https://docs.docker.com/build/building/variables/)

## 06. Pérdida de aplicaciones y roles al convertir usuarios

`UserPort` contiene una lista de `ApplicationPort`. Cada elemento incluye un identificador y un rol. `toUserResponsePort()` convierte hacia un DTO cuya estructura omite esa lista y, al volver, `UserResponsePortDTO.toPort()` asigna `null` a `applications`. La comprobación aislada partió de un usuario con una aplicación y confirmó que ambas conversiones pierden la lista.

Si el DTO representa deliberadamente una proyección parcial, la API de conversión debería hacer explícita esa semántica. Si se necesita reconstruir el usuario completo, el contrato debe transportar las aplicaciones y los roles. Una prueba debe comprobar el recorrido de ida y vuelta con varias aplicaciones y con una lista vacía.

[Conversión desde `UserPort`](src/main/java/com/issora/core/application/model/UserPort.java#L167) · [Conversión desde el DTO](src/main/java/com/issora/core/application/model/dto/response/UserResponsePortDTO.java#L9) · [Modelo de aplicación y rol](src/main/java/com/issora/core/application/model/ApplicationPort.java#L3)

## 07. Errores de validación globales omitidos

`BaseResponseUtils` detecta errores con `BindingResult.hasErrors()` y devuelve `400`, pero `ResponseStatusDTO.fromBindingResult()` solo copia lo que devuelve `getFieldErrors()`. Una comprobación que registró un error sobre el objeto completo produjo `errors: []`. El cliente pierde la explicación cuando falla una restricción que compara dos o más campos.

La corrección propuesta es incluir los errores globales en el cuerpo y mantener el formato vigente de los errores de campo. Deben probarse los casos con errores globales solamente y con una mezcla de errores globales y de campo.

[Construcción del error HTTP](src/main/java/com/issora/core/infrastructure/util/BaseResponseUtils.java#L273) · [Extracción de errores](src/main/java/com/issora/core/infrastructure/dto/response/ResponseStatusDTO.java#L17)

## 08. Mapeo asíncrono de entidades JPA

`listMapped` usa `CompletableFuture.supplyAsync` sin un ejecutor explícito y convierte cada entidad en un mapa antes de llevarla al DTO. Con entidades JPA, el trabajo puede acceder a relaciones de carga diferida fuera del hilo vinculado a la sesión original. La falla depende de las entidades y de la sesión del consumidor. El README ya advierte sobre esta restricción.

La librería dispone de `mappedList`, que acepta una función de conversión y se ejecuta en el hilo llamador. La corrección propuesta es dirigir los flujos nuevos hacia el mapeo explícito durante la transacción y decidir cómo marcar la variante heredada según la compatibilidad que se deba mantener.

[Implementaciones de los dos métodos](src/main/java/com/issora/core/infrastructure/util/BaseResponseUtils.java#L186) · [Sección sobre listas y mapeo](README.md#listas-y-mapeo-de-dto)

## 09. Geocercas mutables y criterios de borde

Las listas públicas de `CityPolygon` son estructuralmente inmutables, pero sus elementos son `CoordinateDTO` con setters. Se confirmó que cambiar un vértice modifica el polígono que reciben las consultas posteriores dentro del mismo proceso. Con un cuadrado de prueba, `isPointInside` incluyó un punto sobre un borde y excluyó el punto simétrico en el borde opuesto. También se confirmó que existe un punto incluido tanto en la zona de Andahuaylas como en la de San Jerónimo.

El solapamiento puede representar una decisión de cobertura. Si las zonas se emplean para asignar una sola jurisdicción, el contrato requiere un criterio para decidir cuál prevalece. Además, `distanceScore` puede devolver `NaN` para una distancia no finita, pese a que la documentación promete un intervalo de 0 a 1.

La corrección propuesta es proteger las coordenadas con valores inmutables o copias defensivas, definir si los bordes cuentan como interiores y decidir cómo tratar solapamientos y valores no finitos. Las pruebas deben incluir vértices, aristas opuestas, puntos exteriores y puntos en ambas zonas.

[Polígonos compartidos](src/main/java/com/issora/core/infrastructure/util/CityPolygon.java#L7) · [Coordenadas mutables](src/main/java/com/issora/core/infrastructure/dto/CoordinateDTO.java#L19) · [Algoritmo de geografía y distancia](src/main/java/com/issora/core/infrastructure/util/GeoUtils.java#L12)

## 10. Ordenación y desplazamiento sin límites adecuados

`PageRequestDTO.toPageable()` limita el tamaño de la página, pero cualquier número de página no negativo es válido. Una llamada aislada generó un desplazamiento de `214_748_364_700`. El método también pasa el campo de ordenación directamente a `Sort.by`, sin comprobar si corresponde a una propiedad admitida. Según el repositorio, un desplazamiento elevado puede resultar costoso y una propiedad no reconocida puede producir un error. La prueba solo construyó el objeto `Pageable`.

El README delega la validación del campo de ordenación en cada aplicación. Para conservar la flexibilidad del DTO, la corrección propuesta es ofrecer una validación que reciba los campos admitidos y permita configurar un desplazamiento máximo. En listados que necesitan recorrer volúmenes grandes, puede corresponder paginar por cursor.

[Implementación de la paginación](src/main/java/com/issora/core/infrastructure/graphql/dto/PageRequestDTO.java#L14) · [Contrato documentado](README.md#paginación)

## 11. Cobertura del contrato público

Las 23 pruebas actuales cubren respuestas REST y GraphQL, el mapeador y la paginación básica. Quedan sin pruebas automatizadas los DTO de billetera y notificaciones, la ida y vuelta del modelo de usuario, las reglas de geocercas y el consumo del JAR desde una aplicación Spring. La suite también fija comportamientos que forman parte de esta auditoría, como devolver `404` con el mensaje literal de una excepción interna.

Dos casos menores reproducidos que conviene incluir son el parser de campos, que conserva elementos vacíos en la variante simple, y las exclusiones de `toMap`, que lanzan `IllegalArgumentException` si se repite el nombre de un campo. En ambos casos, primero debe definirse si la API normaliza la entrada o la rechaza.

[Pruebas existentes](src/test/java/com/issora/core/infrastructure) · [Parser de campos](src/main/java/com/issora/core/infrastructure/util/FieldParserUtils.java#L10) · [Exclusiones del mapeador](src/main/java/com/issora/core/infrastructure/mapper/MapperObject.java#L42)

## Orden propuesto para abordar los problemas

1. Definir el comportamiento público de los errores REST y GraphQL, separar el mensaje público del diagnóstico y planificar el cambio de contrato para los consumidores existentes.
2. Verificar las dependencias desde un consumidor automatizado y corregir en paralelo el ejemplo de Docker para entregar el token como secreto de compilación.
3. Cerrar las reglas de validación de billetera y notificaciones, añadir los errores globales al DTO REST y decidir qué deben conservar las conversiones de usuario.
4. Revisar los límites del mapeador, la paginación y las geocercas. Incorporar a la suite las comprobaciones aisladas de la auditoría que correspondan al contrato acordado.
