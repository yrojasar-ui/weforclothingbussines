package cr.wefor.tienda.catalogo.domain;

import java.util.Locale;

public enum TipoPrenda {
    CAMISETA("camiseta", "Camisetas"),
    PANTALON("pantalon", "Pantalones"),
    SUDADERA("sudadera", "Sudaderas");

    private final String clave;
    private final String etiqueta;

    TipoPrenda(String clave, String etiqueta) {
        this.clave = clave;
        this.etiqueta = etiqueta;
    }

    public String clave() {
        return clave;
    }

    public String etiqueta() {
        return etiqueta;
    }

    public static TipoPrenda desdeClave(String valor) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("El tipo de prenda no puede estar vacío.");
        }
        String normalizado = valor.trim().toLowerCase(Locale.ROOT);
        for (TipoPrenda tipo : values()) {
            if (tipo.clave.equals(normalizado)) {
                return tipo;
            }
        }
        throw new IllegalArgumentException("Tipo de prenda no válido: " + valor);
    }
}
