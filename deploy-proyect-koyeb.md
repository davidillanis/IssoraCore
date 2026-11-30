# Configuración de GitHub Packages con Docker y Koyeb

Esta guía corresponde a una **aplicación consumidora** que descarga IssoraCore de GitHub Packages al construir su imagen. Para publicar la librería, consulta [la guía de publicación](deploy.md): son operaciones distintas y deben usar credenciales separadas.

## Dockerfile (BuildKit)

En el proyecto de la aplicación consumidora, utiliza un Dockerfile como este (adapta el nombre del JAR de salida):

```dockerfile
# syntax=docker/dockerfile:1
FROM maven:3.9.9-eclipse-temurin-21 AS build

WORKDIR /app
COPY . .

# settings.xml solo existe mientras se ejecuta este RUN; no se copia a ninguna capa.
RUN --mount=type=secret,id=maven_settings,target=/root/.m2/settings.xml,required=true \
    mvn -s /root/.m2/settings.xml clean package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /app/target/issora-vision-0.0.1-SNAPSHOT.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
```

No utilices `ARG`, `ENV` ni `COPY` para entregar el token. El montaje de BuildKit se limita al paso Maven; evita imprimir el secreto en los logs o copiarlo a `target/` u otros archivos de salida.

## Credencial de lectura fuera del contexto Docker

Guarda un archivo privado **fuera del proyecto y del contexto de construcción** (por ejemplo, `/ruta/privada/settings-read.xml`) con este contenido:

```xml
<settings>
    <servers>
        <server>
            <id>github</id>
            <username>TU_USUARIO_GITHUB</username>
            <password>TOKEN_DE_LECTURA</password>
        </server>
    </servers>
</settings>
```

Protege el archivo con permisos restrictivos y no lo subas al repositorio. El `<id>` debe coincidir con el del `<repository>` de GitHub Packages en el POM de la aplicación. Usa una credencial autorizada para **descargar** el paquete (por ejemplo, `read:packages` cuando corresponda); no concedas `write:packages` para una compilación consumidora. Si el paquete es privado, revisa además los permisos de acceso al repositorio y las políticas de la organización.

Desde el directorio de la aplicación:

```bash
DOCKER_BUILDKIT=1 docker build \
  --secret id=maven_settings,src=/ruta/privada/settings-read.xml \
  -t issora-vision:local .
```

## `.dockerignore`

En la raíz del **proyecto consumidor**, añade al menos:

```dockerignore
.git
.env
.env.*
.mvn/settings.xml
settings.xml
.m2/
target/
```

Así, `COPY . .` no introduce accidentalmente esas credenciales en la etapa de compilación. Revisa otros archivos sensibles de tu proyecto y exclúyelos también; `.dockerignore` no sustituye al montaje secreto. El archivo pasado a `--secret` debe permanecer fuera del contexto Docker.

## Despliegue en Koyeb

No supongas que las variables de entorno configuradas para **runtime** en Koyeb están disponibles como secretos de BuildKit durante `docker build`. Comprueba si el método de construcción que utilizas permite entregar el archivo secreto al build de forma segura. Si no lo permite, construye la imagen externamente con BuildKit y `--secret`, súbela a un registro de imágenes y despliega **esa imagen ya construida** en Koyeb. No sustituyas el secreto por `--build-arg` ni añadas el token a las variables de entorno de la imagen.

La credencial de **publicación** de IssoraCore no debe reutilizarse para descargar la dependencia desde esta aplicación.
