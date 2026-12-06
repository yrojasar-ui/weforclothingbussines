# Wefor — Base Backend (Spring Boot + PostgreSQL)

Base del monolito modular para el piloto de Wefor (Costa Rica), con Java 21, Spring Boot `4.1.3`, Maven Wrapper (`mvnw` / `mvnw.cmd`), Spring MVC, Spring Data JPA, Flyway y PostgreSQL `17.12-alpine`. El frontend piloto original se sirve sin cambios desde `src/main/resources/static/`.

## Requisitos previos
- **Java 21** (verificado con Eclipse Adoptium Temurin `21.0.12.1-LTS`).
- **Docker** con soporte para `docker compose` (para PostgreSQL local).

## Variables de entorno (`.env`)
El archivo `.env` en la raíz del proyecto está ignorado por Git y usa sintaxis `CLAVE=valor`. **Tanto Docker Compose como Spring Boot (perfil `local`) leen este mismo archivo** (`application-local.properties` importa `optional:file:./.env[.properties]`).

| Variable | Obligatoria | Descripción | Ejemplo |
| --- | --- | --- | --- |
| `DB_NAME` | Sí | Nombre de la base de datos PostgreSQL | `wefor` |
| `DB_USER` | Sí | Usuario de PostgreSQL | `wefor_app` |
| `DB_PASSWORD` | Sí | Contraseña local de PostgreSQL (nunca commitear) | *(definir en `.env`)* |
| `DB_PORT` | Sí | Puerto local publicado para PostgreSQL | `5432` |
| `SERVER_PORT` | No (default `8080`) | Puerto HTTP de Spring Boot | `8080` *(o `8081` si `8080` está ocupado)* |

> En el perfil `local`, el arranque valida `DB_NAME`, `DB_USER`, `DB_PASSWORD` y `DB_PORT` sin imprimir sus valores en consola ni logs.

## Arranque local (ruta única desde la raíz)

Ejecutar todos los comandos desde la raíz del repositorio (`wefor-piloto/`):

### 1. Crear `.env` a partir de la plantilla
```powershell
Copy-Item .env.example .env
```
Editar `.env` y completar `DB_PASSWORD` (y ajustar `DB_PORT` o `SERVER_PORT` si algún puerto está ocupado).

### 2. Comprobar que el Maven Wrapper usa Java 21
```powershell
.\mvnw.cmd -v
```
*(En Linux/macOS: `./mvnw -v`)*

### 3. Levantar PostgreSQL 17 y verificar conexiones
```powershell
docker compose up -d --wait
docker compose ps
docker compose exec -T postgres sh -c 'pg_isready -U "$POSTGRES_USER" -d "$POSTGRES_DB"'
```

### 4. Arrancar Spring Boot activando explícitamente el perfil `local`
```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```
*(En Linux/macOS: `./mvnw spring-boot:run -Dspring-boot.run.profiles=local`)*

### 5. Verificar portada y asset original (`200 OK`)
Reemplazar `8081` por el valor de `SERVER_PORT` configurado en tu `.env` (`8080` por defecto):
```powershell
$homeRes = Invoke-WebRequest -Uri "http://localhost:8081/" -UseBasicParsing
Write-Output "GET / -> $($homeRes.StatusCode) ($($homeRes.Headers['Content-Type']), $($homeRes.RawContentLength) bytes)"

$imgRes = Invoke-WebRequest -Uri "http://localhost:8081/assets/washed-tee.webp" -UseBasicParsing
Write-Output "GET /assets/washed-tee.webp -> $($imgRes.StatusCode) ($($imgRes.Headers['Content-Type']), $($imgRes.RawContentLength) bytes)"
```

## Contrato HTTP del catálogo (v1)
La API pública de solo lectura expone dos endpoints con filtros simples y respuestas de error en `application/problem+json` (RFC 9457):
- `GET /api/v1/catalogo/prendas` (filtros opcionales `estilo=vintage|basicos|tendencias` y `tipo=camiseta|pantalon|sudadera`, combinados con `AND`; orden fijo `orden_destacado`, `nombre`, `id` ascendentes).
- `GET /api/v1/catalogo/prendas/{slug}` (detalle de prenda publicada; `slug` máximo 80 caracteres en minúsculas, dígitos y guiones simples).

Ver el contrato completo, campos DTO y códigos de error en [docs/api-catalogo-v1.md](docs/api-catalogo-v1.md). Paginación, orden configurable y metadatos de filtros se incorporarán en una etapa posterior cuando haya un caso que los requiera.

## Pruebas automatizadas (sin `.env`)
Las pruebas suministran su propia configuración y no dependen de `.env` ni de datos previos:
- **Solo pruebas unitarias de dominio, servicio, MVC y configuración (sin Docker)**:
  ```powershell
  .\mvnw.cmd -B test
  ```
- **Ciclo completo con pruebas de integración contra PostgreSQL 17 real vía Testcontainers**:
  ```powershell
  .\mvnw.cmd clean verify
  ```
*(En Linux/macOS: `./mvnw -B test` y `./mvnw clean verify` — `mvnw` está versionado con modo `100755` y fin de línea `LF`.)*

## Entorno y compatibilidad verificada por plataforma
- **Java verificado**: Eclipse Adoptium OpenJDK `21.0.12.1-LTS` (Windows 11, x64) mediante Maven Wrapper (`Apache Maven 3.9.16`).
- **Windows PowerShell (verificado)**: `.\mvnw.cmd -v`, `.\mvnw.cmd clean verify`, `docker compose up -d --wait`, `.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"`, `docker compose down -v`.
- **Linux / macOS**: `./mvnw` está configurado con bit ejecutable (`100755`) y `LF` en `.gitattributes`; la ejecución en un host Linux con Java 21 queda lista para validación en CI/revisor Linux.

## Verificación aislada con base desechable (QA)
Para levantar una base temporal sin tocar volúmenes existentes, usar un nombre de proyecto Compose dedicado (`-p`) y puertos libres en `.env`:
```powershell
docker compose -p wefor-qa-tmp up -d --wait
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
# Al finalizar, detener Spring Boot (Ctrl+C) y eliminar el contenedor y volumen desechable:
docker compose -p wefor-qa-tmp down -v
```

## Detener los servicios
- **Spring Boot**: presionar `Ctrl+C` en la terminal donde corre `spring-boot:run`.
- **PostgreSQL (conservando datos)**:
  ```powershell
  docker compose down
  ```
- **PostgreSQL (eliminando el volumen de datos)**:
  ```powershell
  docker compose down -v
  ```
