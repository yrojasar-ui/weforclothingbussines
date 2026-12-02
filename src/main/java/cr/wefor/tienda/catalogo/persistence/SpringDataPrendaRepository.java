package cr.wefor.tienda.catalogo.persistence;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.Repository;

interface SpringDataPrendaRepository
        extends Repository<PrendaJpaEntity, UUID>, JpaSpecificationExecutor<PrendaJpaEntity> {
}
