package cr.wefor.tienda.catalogo.domain;

public record PrecioCrc(int monto) {

    public static final String MONEDA = "CRC";

    public PrecioCrc {
        if (monto <= 0) {
            throw new IllegalArgumentException("El precio en CRC debe ser un entero positivo.");
        }
    }

    public static PrecioCrc de(int monto) {
        return new PrecioCrc(monto);
    }

    public String moneda() {
        return MONEDA;
    }
}
