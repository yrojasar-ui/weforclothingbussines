package cr.wefor.tienda.catalogo.application;

import cr.wefor.tienda.catalogo.domain.Estilo;
import cr.wefor.tienda.catalogo.domain.Prenda;
import cr.wefor.tienda.catalogo.domain.PrendaNoEncontradaException;
import cr.wefor.tienda.catalogo.domain.PrendaRepository;
import cr.wefor.tienda.catalogo.domain.TipoPrenda;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ConsultarCatalogoService {

    private final PrendaRepository prendaRepository;

    public ConsultarCatalogoService(PrendaRepository prendaRepository) {
        this.prendaRepository = prendaRepository;
    }

    public List<Prenda> listarPublicadas(Estilo estilo, TipoPrenda tipo) {
        return prendaRepository.buscarPublicadas(estilo, tipo)
                .stream()
                .filter(Prenda::esVisibleEnCatalogoPublico)
                .toList();
    }

    public Prenda obtenerPublicadaPorSlug(String slug) {
        return prendaRepository.buscarPublicadaPorSlug(slug)
                .filter(Prenda::esVisibleEnCatalogoPublico)
                .orElseThrow(() -> new PrendaNoEncontradaException(slug));
    }
}
