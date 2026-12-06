package cr.wefor.tienda.catalogo.persistence;

import cr.wefor.tienda.catalogo.domain.EstadoPublicacion;
import cr.wefor.tienda.catalogo.domain.Estilo;
import cr.wefor.tienda.catalogo.domain.TipoPrenda;
import org.springframework.data.jpa.domain.Specification;

final class PrendaSpecifications {

    private PrendaSpecifications() {
    }

    static Specification<PrendaJpaEntity> estaPublicada() {
        return (root, query, cb) -> cb.and(
                cb.equal(root.get("estadoPublicacion"), EstadoPublicacion.PUBLICADA),
                cb.isNotNull(root.get("publicadaEn"))
        );
    }

    static Specification<PrendaJpaEntity> conEstilo(Estilo estilo) {
        if (estilo == null) {
            return null;
        }
        return (root, query, cb) -> cb.equal(root.get("estilo"), estilo);
    }

    static Specification<PrendaJpaEntity> conTipo(TipoPrenda tipo) {
        if (tipo == null) {
            return null;
        }
        return (root, query, cb) -> cb.equal(root.get("tipo"), tipo);
    }

    static Specification<PrendaJpaEntity> conSlug(String slug) {
        return (root, query, cb) -> cb.equal(root.get("slug"), slug);
    }
}
