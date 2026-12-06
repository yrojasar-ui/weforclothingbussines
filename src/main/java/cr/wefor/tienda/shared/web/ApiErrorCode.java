package cr.wefor.tienda.shared.web;

public enum ApiErrorCode {
    FILTRO_CATALOGO_INVALIDO("https://wefor.cr/errores/filtro-catalogo-invalido", "Filtro de catálogo inválido"),
    SLUG_INVALIDO("https://wefor.cr/errores/slug-invalido", "Identificador de prenda inválido"),
    SOLICITUD_INVALIDA("https://wefor.cr/errores/solicitud-invalida", "Solicitud inválida"),
    PRENDA_NO_ENCONTRADA("https://wefor.cr/errores/prenda-no-encontrada", "Prenda no encontrada"),
    ERROR_INTERNO("https://wefor.cr/errores/error-interno", "Error interno del servidor");

    private final String typeUri;
    private final String title;

    ApiErrorCode(String typeUri, String title) {
        this.typeUri = typeUri;
        this.title = title;
    }

    public String typeUri() {
        return typeUri;
    }

    public String title() {
        return title;
    }
}
