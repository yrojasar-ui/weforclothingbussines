package cr.wefor.tienda.catalogo.domain;

import java.util.Locale;

public enum Estilo {
    VINTAGE("vintage", "Vintage"),
    BASICOS("basicos", "Básicos"),
    TENDENCIAS("tendencias", "Tendencias");

    private final String clave;
    private final String etiqueta;

    Estilo(String clave, String etiqueta) {
        this.clave = clave;
        this.etiqueta = etiqueta;
    }

    public String clave() {
        return clave;
    }

    public String etiqueta() {
        return etiqueta;
    }

    public static Estilo desdeClave(String valor) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("El estilo no puede estar vacío.");
        }
        String normalizado = valor.trim().toLowerCase(Locale.ROOT);
        for (Estilo estilo : values()) {
            if (estilo.clave.equals(normalizado)) {
                return estilo;
            }
        }
        throw new IllegalArgumentException("Estilo no válido: " + valor);
    }
}
