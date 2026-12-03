# Contrato HTTP — API de Catálogo v1

Versión actual del módulo `catalogo` (solo lectura pública). Esta versión expone únicamente dos endpoints y filtros simples; paginación, orden configurable y metadatos de filtros se incorporarán en iteraciones posteriores cuando exista un caso de uso que los requiera.

## 1. Listar prendas publicadas

`GET /api/v1/catalogo/prendas`

### Parámetros de consulta (opcionales)
| Parámetro | Valores aceptados | Comportamiento si se omite | Valores inválidos (`400`) |
| --- | --- | --- | --- |
| `estilo` | `vintage`, `basicos`, `tendencias` | No filtra por estilo | Vacío (`?estilo=`), `"todos"`, mayúsculas o valor desconocido |
| `tipo` | `camiseta`, `pantalon`, `sudadera` | No filtra por tipo | Vacío (`?tipo=`), `"todos"`, mayúsculas o valor desconocido |

- Si ambos parámetros están presentes se combinan con **AND**.
- **Visibilidad**: solo se devuelven prendas con `estadoPublicacion = PUBLICADA` y `publicadaEn` definida. Los borradores y archivados nunca aparecen.
- **Orden fijo**: `orden_destacado ASC`, `nombre ASC`, `id ASC`.
- Una consulta válida sin coincidencias responde **`200 OK`** con `{"items": []}`.

### Respuesta `200 OK` (`application/json`)
```json
{
  "items": [
    {
      "slug": "washed-tee",
      "nombre": "Camiseta Washed",
      "estilo": "vintage",
      "estiloEtiqueta": "Vintage",
      "tipo": "camiseta",
      "tipoEtiqueta": "Camisetas",
      "color": "Carbón",
      "precioCrc": 10500,
      "moneda": "CRC",
      "imagenUrl": "assets/washed-tee.webp",
      "esMuestra": true
    }
  ]
}
```

## 2. Obtener detalle de una prenda publicada

`GET /api/v1/catalogo/prendas/{slug}`

### Validación de `slug`
- Longitud máxima: **80 caracteres**.
- Formato: segmentos alfanuméricos en minúscula separados por guiones simples (`^[a-z0-9]+(-[a-z0-9]+)*$`).
- Si el `slug` incumple la longitud o el formato, responde **`400 Bad Request`**.
- Si el `slug` es válido pero no existe, está en `BORRADOR` o está `ARCHIVADA`, responde exactamente el mismo **`404 Not Found`**.

### Respuesta `200 OK` (`application/json`)
Incluye todos los campos del resumen más `descripcion` y `publicadaEn` en formato ISO 8601 (UTC):
```json
{
  "slug": "washed-tee",
  "nombre": "Camiseta Washed",
  "estilo": "vintage",
  "estiloEtiqueta": "Vintage",
  "tipo": "camiseta",
  "tipoEtiqueta": "Camisetas",
  "color": "Carbón",
  "precioCrc": 10500,
  "moneda": "CRC",
  "imagenUrl": "assets/washed-tee.webp",
  "esMuestra": true,
  "descripcion": "Camiseta de corte holgado con un acabado desgastado en tono carbón.",
  "publicadaEn": "2026-12-01T00:00:00Z"
}
```

## 3. Formato de errores (`application/problem+json` — RFC 9457)

Todas las respuestas `400`, `404` y `500` devuelven `Content-Type: application/problem+json` con un código estable en `code`, sin exponer trazas de pila, sentencias SQL ni credenciales.

| HTTP | `code` | `type` | Cuándo ocurre |
| :---: | --- | --- | --- |
| `400` | `FILTRO_CATALOGO_INVALIDO` | `https://wefor.cr/errores/filtro-catalogo-invalido` | `estilo` o `tipo` vacío, `"todos"` o fuera de los valores permitidos |
| `400` | `SLUG_INVALIDO` | `https://wefor.cr/errores/slug-invalido` | `slug` vacío, mayor a 80 caracteres o con caracteres/formato no válidos |
| `404` | `PRENDA_NO_ENCONTRADA` | `https://wefor.cr/errores/prenda-no-encontrada` | `slug` válido inexistente, en `BORRADOR` o `ARCHIVADA` |
| `500` | `ERROR_INTERNO` | `https://wefor.cr/errores/error-interno` | Error inesperado (registrado una vez en el servidor; mensaje genérico al cliente) |

### Ejemplo `400 Bad Request`
```json
{
  "type": "https://wefor.cr/errores/filtro-catalogo-invalido",
  "title": "Filtro de catálogo inválido",
  "status": 400,
  "detail": "Uno o más filtros del catálogo no son válidos.",
  "instance": "/api/v1/catalogo/prendas",
  "code": "FILTRO_CATALOGO_INVALIDO",
  "errors": [
    {
      "campo": "estilo",
      "motivo": "Debe omitirse o ser uno de: vintage, basicos, tendencias."
    }
  ]
}
```

### Ejemplo `404 Not Found`
```json
{
  "type": "https://wefor.cr/errores/prenda-no-encontrada",
  "title": "Prenda no encontrada",
  "status": 404,
  "detail": "No existe una prenda publicada con el identificador solicitado.",
  "instance": "/api/v1/catalogo/prendas/no-existe",
  "code": "PRENDA_NO_ENCONTRADA"
}
```

## 4. Evolución futura (fuera de esta versión)
- Paginación (cursor/límite), orden configurable y endpoint de metadatos de filtros se agregarán cuando un caso de uso concreto lo requiera.
- Escrituras administrativas, inventario por talla, carrito y pagos pertenecen a fases posteriores.
