package cr.wefor.tienda.catalogo.domain;

import java.util.List;
import java.util.Optional;

public interface PrendaRepository {

    List<Prenda> buscarPublicadas(Estilo estilo, TipoPrenda tipo);

    Optional<Prenda> buscarPublicadaPorSlug(String slug);
}
