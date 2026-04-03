# 📦 IssoraCore

Librería backend en Java diseñada para estandarizar respuestas, utilidades y mapeo en proyectos Spring.

---

## 🚀 Publicación en GitHub Packages

### 🔐 1. Configurar autenticación

Crear un **Personal Access Token (PAT)** en GitHub con permisos:

* `write:packages`
* `read:packages`
* `repo`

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
            <password>TU_TOKEN</password>
        </server>
    </servers>
</settings>
```

> ⚠️ El `<id>` debe coincidir con el definido en el `pom.xml`.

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
