package cr.wefor.tienda.catalogo.domain;

public class PrendaNoEncontradaException extends RuntimeException {

    public PrendaNoEncontradaException(String slug) {
        super("No existe una prenda publicada para el identificador solicitado: " + slug);
    }
}
