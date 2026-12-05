# Guía de trabajo para IssoraCore

## Propósito y alcance

IssoraCore es un JAR Maven de Java 21 para aplicaciones Spring Boot. Su responsabilidad principal es simplificar el trabajo repetido de las APIs REST, especialmente las respuestas HTTP, los errores de validación y la paginación. El controlador debería poder resolver el caso habitual con una sola llamada. La aplicación conserva su lógica de negocio, sus consultas, sus permisos y sus decisiones sobre qué información exponer.

Esta guía aplica al repositorio completo. Los proyectos disponibles, como Andiva, Delivery, Serenazgo e Issora Users, pueden aportar casos reales, información y pruebas de integración. Elegir los que permitan comprobar la tarea de ese momento. Los contratos y las verificaciones de IssoraCore deben seguir siendo comprensibles cuando cambien los proyectos disponibles.

## Distinguir estudio e implementación

- La propuesta de `RestResponses` está **en etapa de estudio**. Una solicitud de estudiar, comparar, proponer, documentar o diagramar se atiende mediante análisis y los artefactos solicitados. El código de producción, las pruebas y las dependencias se modifican cuando el usuario solicita implementar ese cambio.
- Identificar el comportamiento actual a partir del código y las pruebas. Señalar qué decisiones están acordadas y qué alternativas siguen en evaluación, en especial cuando afectan el estado HTTP, el JSON o las firmas públicas. Los ejemplos y diagramas de diseño describen contratos candidatos hasta que el usuario autorice su implementación.
- En una tarea de implementación, reutilizar la lógica existente y empezar por la capacidad solicitada. Mantener el caso habitual fácil de usar y añadir opciones cuando haya un caso que las justifique.

## Convenciones de la librería

- Mantener la estructura de un JAR Maven y trabajar dentro de las capacidades existentes. Consultar el POM para las versiones y el alcance de las dependencias. `spring-web` tiene alcance `provided` y lo aporta el consumidor.
- Preservar las firmas y el comportamiento observable de las APIs existentes durante la adopción gradual. Antes de cambiar un contrato, revisar el estado HTTP, el JSON, los valores predeterminados y el tratamiento de los errores.
- Mantener las decisiones de negocio en el consumidor. La propuesta de REST permite que cada aplicación aporte errores públicos propios, con varios detalles y un código principal opcional. Los fallos inesperados se presentan con un mensaje genérico y se diagnostican en el servidor.
- Usar los nombres acordados para la API en estudio: `get`, `create`, `getAll`, `execute` y `delete`. Consultar su contrato antes de ampliar el diseño. La consulta individual es la primera capacidad del plan.

## Verificación y entrega

| Cuándo | Comprobación |
|---|---|
| Cambio documental | Revisar los enlaces, los ejemplos y la coherencia con el estado del código. |
| Cambio Java | Ejecutar las pruebas pertinentes. Usar `./mvnw test` para la suite y `./mvnw clean verify` para verificar la compilación y el empaquetado. |
| Cambio de contrato público o dependencias | Ejecutar `bash consumer-smoke/verify.sh` para instalar y consumir el JAR desde un proyecto Maven independiente y comprobar las dependencias resueltas. Usar el plan de verificación para decidir la cobertura HTTP de la capacidad. |
| Publicación y piloto | Seguir el plan de implementación cuando forme parte de la tarea autorizada. Verificar el artefacto remoto por separado y comprobar el piloto con pruebas de integración locales o en CI. |

Al cerrar una tarea, indicar qué se comprobó, qué evidencia quedó y qué sigue pendiente. Conservar los cambios del usuario e incluir únicamente los archivos necesarios para el alcance solicitado.

## Referencias del proyecto

- [Propósito, alcance y decisiones](DISENO-ISSORACORE.md)
- [Arquitectura recomendada](docs/arquitectura.md)
- [Propuesta de la API `RestResponses`](docs/propuesta-rest-responses.md)
- [Plan de implementación](docs/plan-implementacion.md)
- [Plan de verificación y validación](docs/plan-verificacion-validacion.md)
