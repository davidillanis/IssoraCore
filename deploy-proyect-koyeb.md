# Configuración de GitHub Packages con Docker y Koyeb

## Dockerfile

```dockerfile
FROM maven:3.9.9-eclipse-temurin-21 AS build

WORKDIR /app

ARG GITHUB_USERNAME
ARG GITHUB_TOKEN

ENV GITHUB_USERNAME=$GITHUB_USERNAME
ENV GITHUB_TOKEN=$GITHUB_TOKEN

COPY .mvn/settings.xml /root/.m2/settings.xml
COPY . .

RUN mvn clean package -DskipTests

FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

COPY --from=build /app/target/issora-vision-0.0.1-SNAPSHOT.jar app.jar

ENTRYPOINT ["java", "-jar", "app.jar"]
```

## Estructura

```text
.mvn/
├── settings.xml
└── wrapper/
    └── maven-wrapper.properties
```

## `.mvn/settings.xml`

```xml
<settings>
    <servers>
        <server>
            <id>github</id>
            <username>${env.GITHUB_USERNAME}</username>
            <password>${env.GITHUB_TOKEN}</password>
        </server>
    </servers>
</settings>
```

## Variables en Koyeb

En **Koyeb → Environment Variables**:

```env
GITHUB_USERNAME=username
GITHUB_TOKEN=token
```

## GitHub Token

Permisos necesarios:

* `read:packages` → descargar paquetes de GitHub Packages.
* `write:packages` → publicar paquetes en GitHub Packages.

> **Importante:** si Maven necesita el token durante `docker build`, las variables deben estar disponibles durante el **build** como build arguments/secrets. Las variables de runtime de Koyeb por sí solas pueden no estar disponibles durante el build.

**Nunca** subir el token al repositorio ni escribirlo directamente en el `Dockerfile`.
