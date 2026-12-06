package cr.wefor.tienda.catalogo.persistence;

import cr.wefor.tienda.catalogo.domain.PrecioCrc;
import cr.wefor.tienda.catalogo.domain.Prenda;

final class PrendaPersistenceMapper {

    private PrendaPersistenceMapper() {
    }

    static Prenda toDomain(PrendaJpaEntity entity) {
        return Prenda.reconstituir(
                entity.getId(),
                entity.getSlug(),
                entity.getNombre(),
                entity.getEstilo(),
                entity.getTipo(),
                entity.getColor(),
                PrecioCrc.de(entity.getPrecioCrc()),
                entity.getImagenUrl(),
                entity.getDescripcion(),
                entity.getEstadoPublicacion(),
                entity.isEsMuestra(),
                entity.getOrdenDestacado(),
                entity.getPublicadaEn(),
                entity.getCreadaEn(),
                entity.getActualizadaEn()
        );
    }
}
