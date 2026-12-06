package cr.wefor.tienda.catalogo.persistence;

import cr.wefor.tienda.catalogo.domain.Estilo;
import cr.wefor.tienda.catalogo.domain.Prenda;
import cr.wefor.tienda.catalogo.domain.PrendaRepository;
import cr.wefor.tienda.catalogo.domain.TipoPrenda;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional(readOnly = true)
class JpaPrendaRepositoryAdapter implements PrendaRepository {

    private static final Sort ORDEN_PUBLICO_DETERMINISTA = Sort.by(
            Sort.Order.asc("ordenDestacado"),
            Sort.Order.asc("nombre"),
            Sort.Order.asc("id")
    );

    private final SpringDataPrendaRepository springDataRepository;

    JpaPrendaRepositoryAdapter(SpringDataPrendaRepository springDataRepository) {
        this.springDataRepository = springDataRepository;
    }

    @Override
    public List<Prenda> buscarPublicadas(Estilo estilo, TipoPrenda tipo) {
        Specification<PrendaJpaEntity> spec = PrendaSpecifications.estaPublicada();
        Specification<PrendaJpaEntity> porEstilo = PrendaSpecifications.conEstilo(estilo);
        if (porEstilo != null) {
            spec = spec.and(porEstilo);
        }
        Specification<PrendaJpaEntity> porTipo = PrendaSpecifications.conTipo(tipo);
        if (porTipo != null) {
            spec = spec.and(porTipo);
        }
        return springDataRepository.findAll(spec, ORDEN_PUBLICO_DETERMINISTA)
                .stream()
                .map(PrendaPersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public Optional<Prenda> buscarPublicadaPorSlug(String slug) {
        if (slug == null || slug.isBlank()) {
            return Optional.empty();
        }
        Specification<PrendaJpaEntity> spec = PrendaSpecifications.estaPublicada()
                .and(PrendaSpecifications.conSlug(slug.trim()));
        return springDataRepository.findOne(spec)
                .map(PrendaPersistenceMapper::toDomain);
    }
}
