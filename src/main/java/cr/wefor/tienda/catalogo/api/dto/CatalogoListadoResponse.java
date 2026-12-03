package cr.wefor.tienda.catalogo.api.dto;

import java.util.List;

public record CatalogoListadoResponse(List<PrendaResumenResponse> items) {

    public CatalogoListadoResponse {
        items = List.copyOf(items);
    }
}
