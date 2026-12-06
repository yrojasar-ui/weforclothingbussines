package cr.wefor.tienda.catalogo.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

public final class Prenda {

    public static final int MAX_SLUG_LENGTH = 80;
    public static final int MAX_NOMBRE_LENGTH = 120;
    public static final int MAX_COLOR_LENGTH = 60;
    public static final int MAX_IMAGEN_URL_LENGTH = 255;
    public static final int MAX_DESCRIPCION_LENGTH = 1000;

    private static final Pattern SLUG_PATTERN = Pattern.compile("^[a-z0-9]+(-[a-z0-9]+)*$");

    private final UUID id;
    private final String slug;
    private final String nombre;
    private final Estilo estilo;
    private final TipoPrenda tipo;
    private final String color;
    private final PrecioCrc precio;
    private final String imagenUrl;
    private final String descripcion;
    private final EstadoPublicacion estadoPublicacion;
    private final boolean esMuestra;
    private final int ordenDestacado;
    private final Instant publicadaEn;
    private final Instant creadaEn;
    private final Instant actualizadaEn;

    private Prenda(
            UUID id,
            String slug,
            String nombre,
            Estilo estilo,
            TipoPrenda tipo,
            String color,
            PrecioCrc precio,
            String imagenUrl,
            String descripcion,
            EstadoPublicacion estadoPublicacion,
            boolean esMuestra,
            int ordenDestacado,
            Instant publicadaEn,
            Instant creadaEn,
            Instant actualizadaEn
    ) {
        this.id = Objects.requireNonNull(id, "El id de la prenda es obligatorio.");
        this.slug = validarSlug(slug);
        this.nombre = validarTextoObligatorio(nombre, "nombre", MAX_NOMBRE_LENGTH);
        this.estilo = Objects.requireNonNull(estilo, "El estilo de la prenda es obligatorio.");
        this.tipo = Objects.requireNonNull(tipo, "El tipo de la prenda es obligatorio.");
        this.color = validarTextoObligatorio(color, "color", MAX_COLOR_LENGTH);
        this.precio = Objects.requireNonNull(precio, "El precio en CRC es obligatorio.");
        this.imagenUrl = validarTextoObligatorio(imagenUrl, "imagenUrl", MAX_IMAGEN_URL_LENGTH);
        this.descripcion = validarTextoObligatorio(descripcion, "descripcion", MAX_DESCRIPCION_LENGTH);
        this.estadoPublicacion = Objects.requireNonNull(
                estadoPublicacion,
                "El estado de publicación es obligatorio."
        );
        if (ordenDestacado < 0) {
            throw new IllegalArgumentException("El orden destacado no puede ser negativo.");
        }
        this.esMuestra = esMuestra;
        this.ordenDestacado = ordenDestacado;
        this.creadaEn = Objects.requireNonNull(creadaEn, "La fecha de creación es obligatoria.");
        this.actualizadaEn = Objects.requireNonNull(actualizadaEn, "La fecha de actualización es obligatoria.");
        if (this.actualizadaEn.isBefore(this.creadaEn)) {
            throw new IllegalArgumentException("actualizadaEn no puede ser anterior a creadaEn.");
        }
        if (this.estadoPublicacion == EstadoPublicacion.PUBLICADA && publicadaEn == null) {
            throw new IllegalArgumentException("Una prenda publicada requiere publicadaEn.");
        }
        this.publicadaEn = publicadaEn;
    }

    public static Prenda crearBorrador(
            UUID id,
            String slug,
            String nombre,
            Estilo estilo,
            TipoPrenda tipo,
            String color,
            PrecioCrc precio,
            String imagenUrl,
            String descripcion,
            boolean esMuestra,
            int ordenDestacado,
            Instant creadaEn
    ) {
        return new Prenda(
                id,
                slug,
                nombre,
                estilo,
                tipo,
                color,
                precio,
                imagenUrl,
                descripcion,
                EstadoPublicacion.BORRADOR,
                esMuestra,
                ordenDestacado,
                null,
                creadaEn,
                creadaEn
        );
    }

    public static Prenda crearPublicada(
            UUID id,
            String slug,
            String nombre,
            Estilo estilo,
            TipoPrenda tipo,
            String color,
            PrecioCrc precio,
            String imagenUrl,
            String descripcion,
            boolean esMuestra,
            int ordenDestacado,
            Instant publicadaEn,
            Instant creadaEn
    ) {
        return new Prenda(
                id,
                slug,
                nombre,
                estilo,
                tipo,
                color,
                precio,
                imagenUrl,
                descripcion,
                EstadoPublicacion.PUBLICADA,
                esMuestra,
                ordenDestacado,
                publicadaEn,
                creadaEn,
                creadaEn
        );
    }

    public static Prenda reconstituir(
            UUID id,
            String slug,
            String nombre,
            Estilo estilo,
            TipoPrenda tipo,
            String color,
            PrecioCrc precio,
            String imagenUrl,
            String descripcion,
            EstadoPublicacion estadoPublicacion,
            boolean esMuestra,
            int ordenDestacado,
            Instant publicadaEn,
            Instant creadaEn,
            Instant actualizadaEn
    ) {
        return new Prenda(
                id,
                slug,
                nombre,
                estilo,
                tipo,
                color,
                precio,
                imagenUrl,
                descripcion,
                estadoPublicacion,
                esMuestra,
                ordenDestacado,
                publicadaEn,
                creadaEn,
                actualizadaEn
        );
    }

    public boolean esVisibleEnCatalogoPublico() {
        return estadoPublicacion == EstadoPublicacion.PUBLICADA && publicadaEn != null;
    }

    public Prenda publicar(Instant momento) {
        Objects.requireNonNull(momento, "El instante de publicación es obligatorio.");
        if (estadoPublicacion == EstadoPublicacion.PUBLICADA) {
            throw new IllegalStateException("La prenda ya se encuentra publicada.");
        }
        if (estadoPublicacion == EstadoPublicacion.ARCHIVADA) {
            throw new IllegalStateException("No se puede publicar una prenda archivada.");
        }
        Instant nuevaActualizacion = momento.isBefore(actualizadaEn) ? actualizadaEn : momento;
        return new Prenda(
                id,
                slug,
                nombre,
                estilo,
                tipo,
                color,
                precio,
                imagenUrl,
                descripcion,
                EstadoPublicacion.PUBLICADA,
                esMuestra,
                ordenDestacado,
                momento,
                creadaEn,
                nuevaActualizacion
        );
    }

    public Prenda archivar(Instant momento) {
        Objects.requireNonNull(momento, "El instante de archivado es obligatorio.");
        if (estadoPublicacion == EstadoPublicacion.ARCHIVADA) {
            throw new IllegalStateException("La prenda ya se encuentra archivada.");
        }
        Instant nuevaActualizacion = momento.isBefore(actualizadaEn) ? actualizadaEn : momento;
        return new Prenda(
                id,
                slug,
                nombre,
                estilo,
                tipo,
                color,
                precio,
                imagenUrl,
                descripcion,
                EstadoPublicacion.ARCHIVADA,
                esMuestra,
                ordenDestacado,
                publicadaEn,
                creadaEn,
                nuevaActualizacion
        );
    }

    private static String validarSlug(String valor) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("El slug es obligatorio.");
        }
        String limpio = valor.trim();
        if (limpio.length() > MAX_SLUG_LENGTH) {
            throw new IllegalArgumentException("El slug excede el largo máximo de " + MAX_SLUG_LENGTH + " caracteres.");
        }
        if (!SLUG_PATTERN.matcher(limpio).matches()) {
            throw new IllegalArgumentException(
                    "El slug debe usar solo minúsculas, dígitos y guiones simples: " + valor
            );
        }
        return limpio;
    }

    private static String validarTextoObligatorio(String valor, String campo, int maxLength) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("El campo " + campo + " es obligatorio.");
        }
        String limpio = valor.trim();
        if (limpio.length() > maxLength) {
            throw new IllegalArgumentException(
                    "El campo " + campo + " excede el largo máximo de " + maxLength + " caracteres."
            );
        }
        return limpio;
    }

    public UUID id() {
        return id;
    }

    public String slug() {
        return slug;
    }

    public String nombre() {
        return nombre;
    }

    public Estilo estilo() {
        return estilo;
    }

    public TipoPrenda tipo() {
        return tipo;
    }

    public String color() {
        return color;
    }

    public PrecioCrc precio() {
        return precio;
    }

    public String imagenUrl() {
        return imagenUrl;
    }

    public String descripcion() {
        return descripcion;
    }

    public EstadoPublicacion estadoPublicacion() {
        return estadoPublicacion;
    }

    public boolean esMuestra() {
        return esMuestra;
    }

    public int ordenDestacado() {
        return ordenDestacado;
    }

    public Instant publicadaEn() {
        return publicadaEn;
    }

    public Instant creadaEn() {
        return creadaEn;
    }

    public Instant actualizadaEn() {
        return actualizadaEn;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Prenda other)) {
            return false;
        }
        return id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
