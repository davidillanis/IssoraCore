# Plan de verificación y validación de IssoraCore

## Qué se quiere demostrar

| Pregunta | Cómo se responde |
|---|---|
| **Verificación. ¿IssoraCore cumple el contrato acordado?** | Probar la API Java, el estado HTTP y el JSON. Comprobar el comportamiento existente y verificar que el JAR publicado se puede descargar y consumir. |
| **Validación. ¿IssoraCore simplifica el trabajo de quien lo usa?** | Adoptar la versión publicada en un controlador piloto y comparar la implementación antes y después. Usar sus pruebas de integración para comprobar que el endpoint sigue sirviendo a su cliente. |

El primer hito se cierra con la versión publicada en GitHub Packages y un piloto validado en **pruebas de integración locales o en CI**. La entrega cubre la consulta individual y los errores públicos propios. Validación de solicitudes, listados y paginación se incorporan con las fases posteriores del [plan de implementación](plan-implementacion.md). [Arquitectura recomendada](arquitectura.md)

## Punto de partida y entornos

- **Librería.** La suite actual cubre respuestas REST, validación, paginación y otros contratos existentes. Ejecutarla antes del primer cambio y repetirla durante la implementación. [Pruebas REST actuales](../src/test/java/com/issora/core/infrastructure/util/BaseResponseUtilsTest.java) · [Pruebas de paginación actuales](../src/test/java/com/issora/core/infrastructure/graphql/dto/PageRequestDTOTest.java)
- **Consumidor de prueba.** El proyecto Maven independiente ya verifica el consumo del JAR instalado mediante un caso de mapeo JSON y comprueba las dependencias resueltas. Cuando comience la implementación, se incorporará un controlador con Spring MVC para verificar el estado y el cuerpo HTTP de la API propuesta. [Prueba actual del consumidor](../consumer-smoke/src/test/java/com/issora/core/test/ConsumerSmokeTest.java)
- **Paquete publicado.** Ejecutar la prueba del consumidor con un repositorio Maven local vacío y el acceso de lectura a GitHub Packages. Registrar las coordenadas efectivamente resueltas.
- **Piloto.** Seleccionar un proyecto disponible con una consulta individual y pruebas de integración ejecutables. Registrar la versión de la librería, la configuración de serialización y el resultado del endpoint antes de migrarlo. Los proyectos disponibles aportan casos. Se puede cambiar de proyecto si otro permite comprobar mejor el contrato.
- **Datos.** Preparar un recurso existente, un identificador ausente, un error público definido por el consumidor y una excepción inesperada con un texto técnico ficticio que se pueda buscar en la respuesta. Para casos posteriores, preparar formularios con errores simultáneos y resultados de listado y paginación conocidos.

## Matriz del primer hito

V01 a V08 se comprueban en la librería. La columna **Spring MVC** marca los casos que también se ejecutan en el consumidor para comprobar el estado y el cuerpo que recibe el cliente.

| ID | Caso | Resultado verificable | Spring MVC |
|---|---|---|---|
| V01 | La consulta devuelve un recurso | `200`, `isSuccess: true`, recurso en `data` y `code` ausente del JSON. | Sí |
| V02 | La consulta devuelve `Optional.empty()` | `404` y detalle público predeterminado. | Sí |
| V03 | Se lanza una excepción pública conocida | `ResourceNotFoundException` produce `404`. `ConflictException` produce `409`. El detalle explícitamente público llega a `errors`. | Sí |
| V04 | El consumidor declara su propio error público | Se conserva el estado `4xx`, el mensaje general y los detalles públicos. Un código suministrado llega exactamente como se declaró. Al omitirlo, la propiedad queda ausente. | Sí |
| V05 | El error tiene dos detalles y un código principal | El JSON conserva un solo `code` y ambos textos de `errors` en el orden esperado. | Sí |
| V06 | Se intenta crear un error público con un estado fuera de `4xx` | Se rechaza la entrada. Verificar los casos `200` y `500`. | — |
| V07 | La consulta lanza una excepción inesperada o devuelve `null` en lugar de un `Optional` | Ambos casos producen `500` con mensaje público genérico. El diagnóstico queda en el registro del servidor y fuera del cuerpo HTTP. | Sí |
| V08 | Se cuenta el número de invocaciones | IssoraCore ejecuta la consulta una sola vez por llamada. | — |
| V09 | Un controlador sigue usando `responseCore` | Compila con el JAR nuevo. Los estados y el JSON de los casos seleccionados coinciden con la [línea base de la Fase 0](fase-0-linea-base.md#contrato-vigente-de-responsecore). | Sí |
| V10 | El consumidor usa el paquete publicado | Maven resuelve la versión publicada desde GitHub Packages en un repositorio local vacío y la suite del consumidor pasa con ese artefacto. | Sí |

Para comparar JSON, comprobar nombres, valores, tipos y presencia de campos. Comparar el orden en `errors`, que es un arreglo. En el piloto, incluir cualquier estado, encabezado o campo adicional del que dependa el cliente de ese endpoint.

### Validación con el piloto

| ID | Qué se valida | Evidencia para darlo por aprobado |
|---|---|---|
| P01 | El controlador usa la versión publicada | Versión de IssoraCore comprobada en las dependencias resueltas del piloto y un controlador que llama a la API nueva. |
| P02 | La consulta habitual requiere menos trabajo | La comparación muestra una llamada al Core y qué ramas o trabajo manual reemplaza. Las reglas de negocio y acceso siguen en el proyecto. |
| P03 | El cliente conserva el comportamiento que necesita | Pruebas de integración del endpoint, localmente o en CI, con éxito, ausencia y un fallo relevante. Se comparan con la línea base y se registran las diferencias intencionales. |
| P04 | El consumidor puede extender el contrato | Se verifica un error público propio. Si el endpoint piloto carece de un caso natural, la prueba HTTP del consumidor de ejemplo demuestra la extensión con el mismo JAR publicado. |
| P05 | La adopción es reversible | Quedan identificadas la llamada y la versión anteriores. Si se aplica una reversión por un fallo, se repiten las pruebas de integración del endpoint. |

**Regla de decisión.** El piloto se aprueba cuando sus pruebas de integración pasan, usa la versión publicada y la comparación muestra que la llamada nueva reduce el trabajo del controlador. Un cambio en el contrato HTTP que afecte al cliente se resuelve o se acuerda con quien mantiene el consumidor antes de cerrar el hito.

## Cuándo ejecutar las comprobaciones

| Momento | Acción | Evidencia |
|---|---|---|
| Fase 0 · Antes de modificar el Core | Ejecutar `./mvnw test`. Registrar las respuestas seleccionadas de la API existente para V09 y guardar las expectativas del piloto cuando ya se conozca. | Referencia Git, Java, comando, conteos de pruebas y contratos de referencia. |
| Fase 1 · Al implementar la API | Ejecutar las pruebas unitarias nuevas y las de regresión. | Resultado de V01–V08 en la librería y reporte de la suite existente. |
| Fase 2 · Antes de publicar | Ejecutar `./mvnw clean verify` y `bash consumer-smoke/verify.sh`. | Pruebas con Spring MVC de la matriz y árbol de dependencias del consumidor. |
| Fase 3 · Después de publicar | Ejecutar el consumidor Maven directamente con un repositorio local vacío y el perfil remoto activo. El script `verify.sh` queda para la fase previa porque instala el JAR localmente. | Coordenadas resueltas desde GitHub Packages y resultado de V10. |
| Fase 4 · Al migrar el piloto | Ejecutar las pruebas de integración del endpoint con el JAR publicado. Comparar código, respuesta y facilidad de adopción. | Resultado P01–P05, registro de diferencias y referencia al cambio del piloto. |

Ejecutar con Java 21 y las dependencias declaradas por ambos POM. Registrar las versiones de Java, Maven, Spring Boot y el serializador del piloto cuando afecten al resultado. El [procedimiento de resolución remota](plan-implementacion.md#fase-3--publicar-la-primera-entrega) indica cómo separar la descarga del repositorio publicado de una instalación local.

## Entregas posteriores

| ID | Capacidad | Verificación | Validación |
|---|---|---|---|
| E01 | Solicitud validada | Probar una solicitud válida, errores de campo y globales, varios mensajes con un código principal, un error público y un fallo inesperado. Un error de entrada produce `400` y la acción permanece sin ejecutar. | Un controlador real o representativo puede delegar la formación de errores a IssoraCore y conservar sus reglas de entrada. |
| E02 | Listado | Probar lista con datos, lista vacía con el estado acordado, error público y fallo inesperado. Verificar el comportamiento previo en la API anterior. | El cliente interpreta la colección vacía y el controlador requiere menos lógica para construir la respuesta. |
| E03 | Paginación | Verificar página y tamaño predeterminados, límite de tamaño, ordenación permitida y rechazada, desplazamiento en el límite y por encima, y metadatos de una página vacía. | Un proyecto puede usar el listado paginado y configurar sus campos y límites sin duplicar la lógica de paginación. |

## Cómo registrar los resultados y decidir el cierre

Usar una fila por comprobación ejecutada o por diferencia relevante. Registrar el resultado en la revisión del cambio del Core o en la nota de adopción del piloto.

| Campo | Contenido |
|---|---|
| Caso y entorno | ID de la matriz, versión o referencia Git y entorno donde se ejecutó. |
| Método | Comando de prueba o nombre del caso de integración. |
| Resultado | Aprobado, fallido, bloqueado o no aplicable con justificación. |
| Evidencia | Enlace al resultado de CI, reporte Maven o comparación del estado y el cuerpo. |
| Seguimiento | Qué componente se corregirá y qué casos se repetirán. |

Una discrepancia de contrato, una regresión en la API existente, la exposición de diagnósticos técnicos o un JAR que no se puede resolver bloquean el cierre de la fase correspondiente. Tras corregir el problema, repetir el caso fallido y las comprobaciones relacionadas. Una diferencia en el piloto que contradiga el objetivo de simplificar el controlador requiere revisar su uso antes de extender la adopción.

**Cierre del primer hito.** V01–V10 y los casos aplicables P01–P05 quedan respaldados por evidencia. IssoraCore está publicado, el piloto usa la versión publicada y las pruebas de integración demuestran que la consulta habitual se resuelve con una sola llamada.
