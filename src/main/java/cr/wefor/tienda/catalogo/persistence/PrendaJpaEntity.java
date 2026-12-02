package cr.wefor.tienda.catalogo.persistence;

import cr.wefor.tienda.catalogo.domain.EstadoPublicacion;
import cr.wefor.tienda.catalogo.domain.Estilo;
import cr.wefor.tienda.catalogo.domain.TipoPrenda;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "catalogo_prendas")
class PrendaJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "slug", nullable = false, length = 80, unique = true)
    private String slug;

    @Column(name = "nombre", nullable = false, length = 120)
    private String nombre;

    @Enumerated(EnumType.STRING)
    @Column(name = "estilo", nullable = false, length = 20)
    private Estilo estilo;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 20)
    private TipoPrenda tipo;

    @Column(name = "color", nullable = false, length = 60)
    private String color;

    @Column(name = "precio_crc", nullable = false)
    private Integer precioCrc;

    @Column(name = "imagen_url", nullable = false, length = 255)
    private String imagenUrl;

    @Column(name = "descripcion", nullable = false, columnDefinition = "text")
    private String descripcion;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_publicacion", nullable = false, length = 20)
    private EstadoPublicacion estadoPublicacion;

    @Column(name = "es_muestra", nullable = false)
    private boolean esMuestra;

    @Column(name = "orden_destacado", nullable = false)
    private int ordenDestacado;

    @Column(name = "publicada_en")
    private Instant publicadaEn;

    @Column(name = "creada_en", nullable = false)
    private Instant creadaEn;

    @Column(name = "actualizada_en", nullable = false)
    private Instant actualizadaEn;

    protected PrendaJpaEntity() {
        // Requerido por JPA
    }

    UUID getId() {
        return id;
    }

    String getSlug() {
        return slug;
    }

    String getNombre() {
        return nombre;
    }

    Estilo getEstilo() {
        return estilo;
    }

    TipoPrenda getTipo() {
        return tipo;
    }

    String getColor() {
        return color;
    }

    Integer getPrecioCrc() {
        return precioCrc;
    }

    String getImagenUrl() {
        return imagenUrl;
    }

    String getDescripcion() {
        return descripcion;
    }

    EstadoPublicacion getEstadoPublicacion() {
        return estadoPublicacion;
    }

    boolean isEsMuestra() {
        return esMuestra;
    }

    int getOrdenDestacado() {
        return ordenDestacado;
    }

    Instant getPublicadaEn() {
        return publicadaEn;
    }

    Instant getCreadaEn() {
        return creadaEn;
    }

    Instant getActualizadaEn() {
        return actualizadaEn;
    }
}
