package cr.wefor.tienda.catalogo.api.dto;

import cr.wefor.tienda.catalogo.domain.Prenda;

public record PrendaResumenResponse(
        String slug,
        String nombre,
        String estilo,
        String estiloEtiqueta,
        String tipo,
        String tipoEtiqueta,
        String color,
        int precioCrc,
        String moneda,
        String imagenUrl,
        boolean esMuestra
) {

    public static PrendaResumenResponse desde(Prenda prenda) {
        return new PrendaResumenResponse(
                prenda.slug(),
                prenda.nombre(),
                prenda.estilo().clave(),
                prenda.estilo().etiqueta(),
                prenda.tipo().clave(),
                prenda.tipo().etiqueta(),
                prenda.color(),
                prenda.precio().monto(),
                prenda.precio().moneda(),
                prenda.imagenUrl(),
                prenda.esMuestra()
        );
    }
}
