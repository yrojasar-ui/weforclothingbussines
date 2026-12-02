CREATE TABLE catalogo_prendas (
    id                 UUID PRIMARY KEY,
    slug               VARCHAR(80)  NOT NULL,
    nombre             VARCHAR(120) NOT NULL,
    estilo             VARCHAR(20)  NOT NULL,
    tipo               VARCHAR(20)  NOT NULL,
    color              VARCHAR(60)  NOT NULL,
    precio_crc         INTEGER      NOT NULL,
    imagen_url         VARCHAR(255) NOT NULL,
    descripcion        TEXT         NOT NULL,
    estado_publicacion VARCHAR(20)  NOT NULL,
    es_muestra         BOOLEAN      NOT NULL DEFAULT TRUE,
    orden_destacado    INTEGER      NOT NULL DEFAULT 100,
    publicada_en       TIMESTAMPTZ,
    creada_en          TIMESTAMPTZ  NOT NULL,
    actualizada_en     TIMESTAMPTZ  NOT NULL,

    CONSTRAINT uq_catalogo_prendas_slug UNIQUE (slug),
    CONSTRAINT chk_catalogo_prendas_slug_formato CHECK (slug ~ '^[a-z0-9]+(-[a-z0-9]+)*$'),
    CONSTRAINT chk_catalogo_prendas_nombre_no_vacio CHECK (btrim(nombre) <> ''),
    CONSTRAINT chk_catalogo_prendas_color_no_vacio CHECK (btrim(color) <> ''),
    CONSTRAINT chk_catalogo_prendas_imagen_no_vacia CHECK (btrim(imagen_url) <> ''),
    CONSTRAINT chk_catalogo_prendas_descripcion_no_vacia CHECK (btrim(descripcion) <> ''),
    CONSTRAINT chk_catalogo_prendas_estilo CHECK (estilo IN ('VINTAGE', 'BASICOS', 'TENDENCIAS')),
    CONSTRAINT chk_catalogo_prendas_tipo CHECK (tipo IN ('CAMISETA', 'PANTALON', 'SUDADERA')),
    CONSTRAINT chk_catalogo_prendas_precio_positivo CHECK (precio_crc > 0),
    CONSTRAINT chk_catalogo_prendas_estado CHECK (estado_publicacion IN ('BORRADOR', 'PUBLICADA', 'ARCHIVADA')),
    CONSTRAINT chk_catalogo_prendas_orden_no_negativo CHECK (orden_destacado >= 0),
    CONSTRAINT chk_catalogo_prendas_publicada_en_requerida CHECK (
        estado_publicacion <> 'PUBLICADA' OR publicada_en IS NOT NULL
    ),
    CONSTRAINT chk_catalogo_prendas_fechas_coherentes CHECK (actualizada_en >= creada_en)
);

CREATE INDEX idx_catalogo_prendas_publicadas
    ON catalogo_prendas (estilo, tipo, orden_destacado, nombre, id)
    WHERE estado_publicacion = 'PUBLICADA' AND publicada_en IS NOT NULL;
