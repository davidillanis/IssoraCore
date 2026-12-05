# Propósito, alcance y diseño de IssoraCore

## Propósito

Evitar que cada proyecto REST de Issora implemente por su cuenta las mismas tareas y que solicitudes o fallos equivalentes reciban un tratamiento distinto según la aplicación. Por ejemplo, cuando Andiva y Delivery detectan que falta un campo obligatorio, ambas pueden presentar el error con la misma estructura.

## Misión

Proporcionar a los proyectos REST de Issora que usan Spring Boot utilidades Java reutilizables. El trabajo inicial se concentra en construir respuestas HTTP, presentar errores de validación y paginar resultados. Las demás utilidades se incorporan según necesidades observadas en los proyectos.

## Visión

Que un proyecto REST nuevo pueda aplicar desde sus primeros endpoints las mismas convenciones que ya usan las demás aplicaciones. Que cada equipo pueda actualizar IssoraCore a su ritmo, con documentación que le permita saber qué comportamiento conserva y qué cambios requieren adaptar el código o los clientes de su API.

## Valores

| Valor | Cómo se aplica |
|---|---|
| Claridad | Documentar qué recibe cada operación, qué devuelve y cómo trata los casos fuera de lo habitual. |
| Reutilización | Comprobar que una utilidad sirve con recursos distintos sin incorporar sus reglas de negocio. |
| Compatibilidad | Revisar los cambios que observa el consumidor, documentarlos y facilitar la adopción gradual. |
| Simplicidad | Hacer que el caso habitual requiera una sola llamada con los parámetros imprescindibles. Incorporar opciones cuando un caso real las justifique. |

## Alcance

La responsabilidad principal de IssoraCore son las **utilidades para APIs REST**. La librería construye respuestas, interpreta los parámetros comunes de paginación y presenta el resultado de una validación. Cada aplicación decide qué consultar, qué permisos aplicar, qué reglas de negocio ejecutar y qué detalles propios puede exponer al cliente.

IssoraCore y los proyectos disponibles son fuentes para entender problemas reales y probar soluciones. Hoy se pueden consultar Andiva, Delivery, Serenazgo e Issora Users. Si esos proyectos dejan de estar disponibles o aparecen otros casos más representativos, se usan los proyectos que estén al alcance en ese momento. Cualquier proyecto REST compatible puede adoptar las utilidades e incorporar sus propios errores.

La librería actual también incluye utilidades generales, contratos de integración, geografía y soporte GraphQL. El foco principal en REST orienta las nuevas incorporaciones. Para revisar cambios en los componentes actuales, se toma como referencia el contrato público y las pruebas de IssoraCore. [Alcance actual del JAR](README.md) · [Modelos de integración](src/main/java/com/issora/core/application/model)

### Criterio recomendado para incorporar una utilidad

1. Partir de un uso real y describir la operación antes de definir la clase o la firma.
2. Identificar qué recibe, qué devuelve y qué casos debe distinguir.
3. Probar el contrato con dos usos distintos. Pueden ser dos operaciones de un mismo proyecto, casos de proyectos diferentes o ejemplos autocontenidos. Se eligen según su disponibilidad y lo que permitan comprobar.
4. Comparar los casos para comprobar qué parámetros son comunes y qué decisiones corresponden a cada aplicación.
5. Publicar el contrato cuando se pueda explicar y verificar su comportamiento con ejemplos representativos.

Los dos usos son una guía de diseño. Una incorporación anterior puede justificarse si el contrato ya está claro y tiene casos verificables.

## Viabilidad y estado actual

El repositorio de IssoraCore contiene las implementaciones de respuesta, validación y paginación, junto con sus pruebas. Estos elementos proporcionan la base para evaluar el alcance y comprobar cada cambio.

La revisión de IssoraCore `0.3.1` compiló con Java 21 y pasó sus 66 pruebas. También pasó la prueba del consumidor Maven independiente y la comprobación de sus dependencias. Esa prueba verifica el mapeo JSON del JAR instalado. Ampliar la verificación del contrato HTTP con un consumidor disponible o con un proyecto de prueba sigue siendo parte del trabajo propuesto. [POM de IssoraCore](pom.xml) · [Consumidor Maven independiente](consumer-smoke/)

## Diseño de respuestas REST

La [arquitectura recomendada](docs/arquitectura.md) describe los paquetes, la API propuesta y el orden de adopción.

### Contratos específicos para cada operación

El método `responseCore` actual reúne varias operaciones bajo un mismo nombre. La evolución propuesta es ofrecer operaciones explícitas para casos como **consultar un recurso individual**, **listar recursos** y **procesar una solicitud validada**. Así, cada utilidad puede definir los parámetros y los resultados que le corresponden. [Implementación actual](src/main/java/com/issora/core/infrastructure/util/BaseResponseUtils.java)

- Una consulta individual distingue entre recurso encontrado, recurso inexistente y fallo inesperado.
- Un listado define qué devolver cuando la consulta es válida y la colección está vacía. El contrato para ese caso se acuerda antes de publicar cualquier cambio.
- Una operación validada reúne los errores de la solicitud y ejecuta la acción de la aplicación cuando corresponde.

Los controladores pueden usar una operación con reglas predefinidas o construir una respuesta con el formato común cuando ya conocen el resultado y necesitan elegir su propio estado HTTP.

En una consulta habitual, el controlador entrega únicamente la consulta. IssoraCore construye la respuesta y usa sus estados y mensajes predeterminados. La aplicación aporta un estado, detalle o código propio solo cuando su caso lo requiere. IssoraCore conserva pruebas de regresión de su contrato. Los proyectos disponibles pueden aportar casos y servir para verificar la integración. El criterio de aceptación es que usar la utilidad requiera menos trabajo que construir la respuesta a mano.

### Formato, clasificación y detalle público

| Elemento | Responsabilidad |
|---|---|
| Estado HTTP | IssoraCore lo selecciona para las operaciones con un contrato predefinido. En un error propio, la aplicación puede indicarlo de forma explícita. |
| `message` | Resume el tipo de error. Por ejemplo, `Resource not found`. |
| `errors` | Conserva una lista de mensajes públicos. Puede contener un detalle específico de la aplicación o varios errores de validación. |
| `code` | Campo opcional propuesto para que el cliente reconozca el motivo principal sin depender del texto. Cada aplicación define los códigos de sus propios errores. |

Hay dos formas de expresar fallos esperados. IssoraCore ofrece errores comunes con un comportamiento predeterminado. Además, cada aplicación consumidora debe poder definir **sus propios errores públicos** con estado HTTP, mensaje general, detalles y, si les sirve, un código. Pueden hacerlo sin modificar la librería. Los fallos inesperados conservan una respuesta genérica y dejan el diagnóstico técnico en el registro del servidor.

| Situación | Respuesta esperada |
|---|---|
| Delivery consulta un pedido que no existe | `404` y mensaje general de recurso inexistente. Delivery puede indicar «Pedido no encontrado» en `errors`. El Core puede proporcionar el detalle predeterminado cuando Delivery lo omite. |
| Delivery intenta cancelar un pedido ya entregado | Delivery puede definir un conflicto propio con un detalle como «El pedido ya fue entregado y no se puede cancelar» y el código opcional `ORDER_ALREADY_DELIVERED`. |
| Andiva intenta cancelar un viaje ya iniciado | Andiva puede definir su propio conflicto, con el mismo formato y un mensaje adecuado para el pasajero. |
| Falta el correo y la contraseña es demasiado corta | La respuesta puede contener un código principal de validación y dos mensajes en `errors`. La aplicación cliente puede mostrar ambos. |
| La consulta falla inesperadamente | `500` con un mensaje público genérico. El diagnóstico de la excepción queda en el registro del servidor. |

En la versión actual, el caso de recurso inexistente ya admite un detalle público mediante `ResourceNotFoundException.withPublicMessage(...)`. El mecanismo general para errores propios y el campo `code` forman parte del diseño acordado. [Excepción de recurso inexistente](src/main/java/com/issora/core/domain/exception/ResourceNotFoundException.java) · [DTO de respuesta actual](src/main/java/com/issora/core/infrastructure/dto/response/ResponseStatusDTO.java)

### Decisión sobre los códigos de error

Se consideraron tres opciones: enviar solo texto, añadir un código por respuesta o estructurar cada detalle con su propio código. Se eligió **un código opcional por respuesta y una lista de mensajes en `errors`**. Una app móvil puede usar el código para decidir qué hacer, aunque cambie o se traduzca el texto. Si solamente debe mostrar el mensaje, puede usar los detalles que ya recibe. Los códigos por detalle se pueden evaluar si aparece un caso que requiera reaccionar a cada error por separado.

Ejemplo de respuesta propuesta para un formulario con dos detalles de validación.

```json
{
  "isSuccess": false,
  "message": "Validation failed",
  "code": "VALIDATION_FAILED",
  "errors": [
    "email: Ingresa tu correo",
    "password: La contraseña es demasiado corta"
  ],
  "data": null
}
```

Antes de publicar el campo opcional, se debe comprobar que los clientes actuales acepten el campo adicional. La presencia de un código principal sigue permitiendo enviar y mostrar varios detalles.

## Objetivos, estrategia y adopción

1. **Definir casos representativos.** Revisar el código de IssoraCore y los proyectos disponibles para identificar casos de respuestas HTTP, validación y paginación. Documentar los casos de forma que puedan entenderse y reproducirse aunque cambien los proyectos disponibles.
2. **Acordar el comportamiento observable.** Fijar para cada operación sus entradas, salidas, valores predeterminados y errores. Reutilizar las pruebas que ya cubren lo acordado.
3. **Validar la extensión con dos casos representativos.** Usar controladores o consumidores de los proyectos disponibles, o ejemplos propios cuando sea útil. Comprobar que pueden definir errores distintos, devolverlos con el mismo formato, usar u omitir el código y conservar varios mensajes de validación. Verificar también que una excepción inesperada siga produciendo una respuesta pública genérica.
4. **Adoptar por etapas.** Empezar por un controlador representativo. Comparar el estado HTTP y el cuerpo de la respuesta con lo que espera el cliente. Incorporar después las demás operaciones y aplicaciones a su ritmo.
5. **Documentar las correcciones antes de extenderlas.** Si un comportamiento actual necesita corregirse, describir la diferencia y ofrecer una ruta de adopción. Durante la transición, las aplicaciones que todavía usan `responseCore` pueden seguir usando su contrato existente mientras prueban el nuevo.

Conviene empezar por respuestas y errores, porque los observan directamente los consumidores de las APIs. Un caso de migración concreto es la sobrecarga antigua de `customResponse`. Una prueba de IssoraCore puede invocar esa sobrecarga con un `401` como estado de fallo y una acción que lance una excepción genérica. La implementación actual clasifica la excepción e ignora el estado de fallo proporcionado, por lo que devuelve `500`. Este caso se puede reproducir dentro de IssoraCore con una acción de prueba.

La paginación sigue como capacidad inicial con sus propias reglas. Hoy, una solicitud sin página ni tamaño usa la página `0` y un tamaño de `10`. Un tamaño por encima de `100` también vuelve al valor predeterminado. El contrato debe indicar si conserva ese comportamiento o si una operación debe rechazar esa entrada. La variante con límites permite que la aplicación indique los campos de ordenación admitidos y el desplazamiento máximo. [Solicitud de paginación](src/main/java/com/issora/core/infrastructure/graphql/dto/PageRequestDTO.java)

## Responsabilidades y forma de trabajo

| Responsable | Qué decide o verifica |
|---|---|
| Mantenimiento de IssoraCore | Las convenciones comunes, los contratos públicos, las pruebas de regresión y la documentación de cada cambio. |
| Mantenimiento de cada aplicación | Las reglas de negocio y acceso, los errores públicos propios y el comportamiento que observan sus clientes después de actualizar. |

Cada cambio comienza con una operación real y un resultado esperado. Luego se identifica quién depende de ese resultado, se verifica con pruebas y se decide qué clases conservar, ajustar o incorporar. El contrato y su impacto guían el diseño de las clases.
