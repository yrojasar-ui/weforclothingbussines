package cr.wefor.tienda.catalogo.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import cr.wefor.tienda.catalogo.domain.EstadoPublicacion;
import cr.wefor.tienda.catalogo.domain.Estilo;
import cr.wefor.tienda.catalogo.domain.Prenda;
import cr.wefor.tienda.catalogo.domain.PrendaRepository;
import cr.wefor.tienda.catalogo.domain.TipoPrenda;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
class CatalogoPersistenceIT {

    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17.12-alpine");

    @DynamicPropertySource
    static void configurarDatasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private PrendaRepository prendaRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void prepararFixturesPropios() {
        jdbcTemplate.execute("DELETE FROM catalogo_prendas");

        OffsetDateTime t0 = OffsetDateTime.parse("2026-12-01T10:00:00Z");
        OffsetDateTime t1 = OffsetDateTime.parse("2026-12-01T12:00:00Z");

        insertarFixture("fx-pub-vintage-camiseta", "Camiseta Retro", "VINTAGE", "CAMISETA",
                "Grafito", 11500, "PUBLICADA", 2, t0, t0, t0);
        insertarFixture("fx-pub-tendencias-pantalon", "Pantalón Ancho", "TENDENCIAS", "PANTALON",
                "Arena", 21000, "PUBLICADA", 1, t0, t0, t0);
        insertarFixture("fx-pub-basicos-sudadera", "Sudadera Esencial", "BASICOS", "SUDADERA",
                "Hueso", 16500, "PUBLICADA", 3, t0, t0, t0);

        // No publicadas: deben quedar fuera de listado y detalle
        insertarFixture("fx-borrador-vintage", "Borrador Vintage", "VINTAGE", "CAMISETA",
                "Negro", 9900, "BORRADOR", 0, null, t0, t0);
        insertarFixture("fx-archivada-pantalon", "Archivado Cargo", "TENDENCIAS", "PANTALON",
                "Oliva", 19500, "ARCHIVADA", 0, t0, t0, t1);
    }

    @Test
    void listadoPublicoSoloRetornaPublicadasEnOrdenDeterministaYExcluyeBorradoresYArchivados() {
        List<Prenda> todas = prendaRepository.buscarPublicadas(null, null);

        assertThat(todas)
                .extracting(Prenda::slug)
                .containsExactly(
                        "fx-pub-tendencias-pantalon",
                        "fx-pub-vintage-camiseta",
                        "fx-pub-basicos-sudadera"
                );
        assertThat(todas).allMatch(Prenda::esVisibleEnCatalogoPublico);
    }

    @Test
    void listadoConFiltrosPorEstiloYTipoSigueExcluyendoBorradoresYArchivados() {
        List<Prenda> soloVintage = prendaRepository.buscarPublicadas(Estilo.VINTAGE, null);
        assertThat(soloVintage)
                .extracting(Prenda::slug)
                .containsExactly("fx-pub-vintage-camiseta");

        List<Prenda> soloPantalon = prendaRepository.buscarPublicadas(null, TipoPrenda.PANTALON);
        assertThat(soloPantalon)
                .extracting(Prenda::slug)
                .containsExactly("fx-pub-tendencias-pantalon");

        List<Prenda> combinados = prendaRepository.buscarPublicadas(Estilo.VINTAGE, TipoPrenda.CAMISETA);
        assertThat(combinados)
                .extracting(Prenda::slug)
                .containsExactly("fx-pub-vintage-camiseta");

        List<Prenda> sinCoincidencia = prendaRepository.buscarPublicadas(Estilo.BASICOS, TipoPrenda.PANTALON);
        assertThat(sinCoincidencia).isEmpty();
    }

    @Test
    void detallePublicoEncuentraSoloPublicadasYRechazaBorradoresArchivadosYConsultasMaliciosas() {
        Optional<Prenda> publicada = prendaRepository.buscarPublicadaPorSlug("fx-pub-vintage-camiseta");
        assertThat(publicada).isPresent();
        assertThat(publicada.get().nombre()).isEqualTo("Camiseta Retro");
        assertThat(publicada.get().precio().monto()).isEqualTo(11500);
        assertThat(publicada.get().estadoPublicacion()).isEqualTo(EstadoPublicacion.PUBLICADA);
        assertThat(publicada.get().publicadaEn()).isNotNull();

        assertThat(prendaRepository.buscarPublicadaPorSlug("fx-borrador-vintage")).isEmpty();
        assertThat(prendaRepository.buscarPublicadaPorSlug("fx-archivada-pantalon")).isEmpty();
        assertThat(prendaRepository.buscarPublicadaPorSlug("no-existe")).isEmpty();
        assertThat(prendaRepository.buscarPublicadaPorSlug("   ")).isEmpty();
        assertThat(prendaRepository.buscarPublicadaPorSlug("fx-pub-vintage-camiseta' OR '1'='1")).isEmpty();
    }

    private void insertarFixture(
            String slug,
            String nombre,
            String estilo,
            String tipo,
            String color,
            int precioCrc,
            String estado,
            int ordenDestacado,
            OffsetDateTime publicadaEn,
            OffsetDateTime creadaEn,
            OffsetDateTime actualizadaEn
    ) {
        jdbcTemplate.update(
                """
                INSERT INTO catalogo_prendas (
                    id, slug, nombre, estilo, tipo, color, precio_crc,
                    imagen_url, descripcion, estado_publicacion, es_muestra,
                    orden_destacado, publicada_en, creada_en, actualizada_en
                ) VALUES (?, ?, ?, ?, ?, ?, ?, 'assets/washed-tee.webp', 'Fixture de prueba.', ?, FALSE, ?, ?, ?, ?)
                """,
                UUID.randomUUID(), slug, nombre, estilo, tipo, color, precioCrc,
                estado, ordenDestacado, publicadaEn, creadaEn, actualizadaEn
        );
    }
}
