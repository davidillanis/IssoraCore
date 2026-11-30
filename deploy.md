# 📦 IssoraCore

Librería backend en Java diseñada para estandarizar respuestas, utilidades y mapeo en proyectos Spring.

---

## 🚀 Publicación en GitHub Packages

### 🔐 1. Configurar autenticación

Para **publicar IssoraCore**, usa una credencial exclusiva de publicación con los permisos necesarios para subir el paquete (por ejemplo, `write:packages` con un PAT cuando corresponda). Añade `read:packages` solo si también necesitas resolver paquetes privados al publicar, y acceso al repositorio (`repo`, cuando proceda) solo si GitHub o la política de la organización lo requieren. No reutilices esta credencial en builds de aplicaciones consumidoras.

Para **descargar IssoraCore** desde otra aplicación, usa otra credencial de solo lectura (por ejemplo, `read:packages`, con acceso al repositorio si es privado). Si compilas esa aplicación con Docker, consulta la [guía de secretos BuildKit y Koyeb](deploy-proyect-koyeb.md): no entregues ninguna de las credenciales mediante `ARG` o `ENV`.

---

### ⚙️ 2. Configurar Maven

Editar el archivo:

```
~/.m2/settings.xml
```

Agregar:

```xml
<settings>
    <servers>
        <server>
            <id>github</id>
            <username>TU_USUARIO_GITHUB</username>
            <password>TU_TOKEN_DE_PUBLICACION</password>
        </server>
    </servers>
</settings>
```

> ⚠️ El `<id>` debe coincidir con el definido en el `distributionManagement` del `pom.xml`. Este `settings.xml` es para publicar desde tu entorno de confianza; no lo incluyas en una imagen Docker ni en el repositorio.

---

### 📦 3. Configuración en `pom.xml`

```xml
<distributionManagement>
    <repository>
        <id>github</id>
        <name>GitHub Packages</name>
        <url>https://maven.pkg.github.com/davidillanis/IssoraCore</url>
    </repository>
</distributionManagement>
```

---

### 🔼 4. Versionado

Cada versión debe ser única.

Ejemplo:

```xml
<version>0.0.2</version>
```

> ❌ No se puede reutilizar una versión ya publicada (error 409 Conflict)

---

### 🚀 5. Deploy

Ejecutar:

```bash
mvn clean deploy
```

---

## 📥 Uso en otros proyectos

Agregar repositorio:

```xml
<repository>
    <id>github</id>
    <url>https://maven.pkg.github.com/davidillanis/IssoraCore</url>
</repository>
```

Para resolver dependencias privadas, configura en el entorno consumidor un `settings.xml` independiente con la credencial de **lectura** y un servidor con `<id>github</id>`, igual al del repositorio anterior. No copies el archivo de publicación al consumidor.

Agregar dependencia:

```xml
<dependency>
    <groupId>com.issora.core</groupId>
    <artifactId>issora-core</artifactId>
    <version>0.0.2</version>
</dependency>
```

---

## ⚠️ Notas importantes

* Esta librería usa dependencias con `provided`, por lo que el proyecto consumidor debe definir:

    * Jackson
    * Spring (si aplica)

---

## 🧠 Buenas prácticas

* Usar versionado semántico:

    * `0.0.1` → inicial
    * `0.0.2` → fixes
    * `0.1.0` → nuevas features
    * `1.0.0` → estable

---

## 🛠️ Build

```bash
mvn clean install
```

---

## 📄 Licencia

MIT (o la que prefieras)

---
