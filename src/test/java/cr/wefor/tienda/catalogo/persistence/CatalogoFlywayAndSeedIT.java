package cr.wefor.tienda.catalogo.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cr.wefor.tienda.WeforApplication;
import cr.wefor.tienda.catalogo.domain.Estilo;
import cr.wefor.tienda.catalogo.domain.Prenda;
import cr.wefor.tienda.catalogo.domain.PrendaRepository;
import cr.wefor.tienda.catalogo.domain.TipoPrenda;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
class CatalogoFlywayAndSeedIT {

    private static final String DB_SIN_LOCAL = "wefor_sin_local";
    private static final String DB_CON_LOCAL = "wefor_con_local";
    private static final String DB_RESTRICCIONES = "wefor_restricciones";

    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17.12-alpine")
            .withDatabaseName("postgres")
            .withUsername("wefor_it")
            .withPassword("wefor_it_secret");

    @BeforeAll
    static void crearBasesSeparadas() throws Exception {
        try (Connection conn = DriverManager.getConnection(
                postgres.getJdbcUrl(),
                postgres.getUsername(),
                postgres.getPassword());
             Statement st = conn.createStatement()) {
            st.execute("CREATE DATABASE " + DB_SIN_LOCAL);
            st.execute("CREATE DATABASE " + DB_CON_LOCAL);
            st.execute("CREATE DATABASE " + DB_RESTRICCIONES);
        }
    }

    @Test
    void sinPerfilLocalFlywayMigraBaseVaciaSinPrendasDeMuestraYHibernateValida() {
        try (ConfigurableApplicationContext ctx = iniciarContexto(DB_SIN_LOCAL, false)) {
            JdbcTemplate jdbc = ctx.getBean(JdbcTemplate.class);
            PrendaRepository repo = ctx.getBean(PrendaRepository.class);

            Integer migracionesAplicadas = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM flyway_schema_history WHERE success = true",
                    Integer.class
            );
            Integer totalFilas = jdbc.queryForObject("SELECT COUNT(*) FROM catalogo_prendas", Integer.class);

            assertThat(migracionesAplicadas).isEqualTo(1);
            assertThat(totalFilas).isZero();
            assertThat(repo.buscarPublicadas(null, null)).isEmpty();
        }
    }

    @Test
    void perfilLocalCargaTresPrendasExactasDeFormaIdempotenteInclusoTrasReiniciar() {
        // Primer arranque con perfil local sobre base vacía
        try (ConfigurableApplicationContext primerArranque = iniciarContexto(DB_CON_LOCAL, true)) {
            PrendaRepository repo = primerArranque.getBean(PrendaRepository.class);
            verificarTresPrendasPiloto(repo.buscarPublicadas(null, null));
        }

        // Segundo arranque (reinicio) contra la misma base
        try (ConfigurableApplicationContext reinicio = iniciarContexto(DB_CON_LOCAL, true)) {
            JdbcTemplate jdbc = reinicio.getBean(JdbcTemplate.class);
            PrendaRepository repo = reinicio.getBean(PrendaRepository.class);

            Integer totalFilas = jdbc.queryForObject("SELECT COUNT(*) FROM catalogo_prendas", Integer.class);
            assertThat(totalFilas).isEqualTo(3);
            verificarTresPrendasPiloto(repo.buscarPublicadas(null, null));
        }
    }

    @Test
    void datosInvalidosIncumplenLasRestriccionesEnPostgresql() {
        try (ConfigurableApplicationContext ctx = iniciarContexto(DB_RESTRICCIONES, false)) {
            JdbcTemplate jdbc = ctx.getBean(JdbcTemplate.class);
            OffsetDateTime ahora = OffsetDateTime.parse("2026-12-01T12:00:00Z");

            // Fila válida base
            insertarFila(
                    jdbc,
                    UUID.randomUUID(),
                    "prenda-base",
                    "Prenda Base",
                    "VINTAGE",
                    "CAMISETA",
                    "Carbón",
                    10500,
                    "assets/washed-tee.webp",
                    "Descripción base",
                    "PUBLICADA",
                    ahora,
                    ahora,
                    ahora
            );

            // 1. Slug duplicado
            assertThatThrownBy(() -> insertarFila(
                    jdbc, UUID.randomUUID(), "prenda-base", "Otra", "VINTAGE", "CAMISETA",
                    "Negro", 9000, "assets/washed-tee.webp", "Desc", "PUBLICADA", ahora, ahora, ahora
            )).isInstanceOf(DataIntegrityViolationException.class);

            // 2. Formato de slug inválido
            assertThatThrownBy(() -> insertarFila(
                    jdbc, UUID.randomUUID(), "Slug Invalido", "Otra", "VINTAGE", "CAMISETA",
                    "Negro", 9000, "assets/washed-tee.webp", "Desc", "BORRADOR", null, ahora, ahora
            )).isInstanceOf(DataIntegrityViolationException.class);

            // 3. Precio <= 0
            assertThatThrownBy(() -> insertarFila(
                    jdbc, UUID.randomUUID(), "precio-cero", "Otra", "VINTAGE", "CAMISETA",
                    "Negro", 0, "assets/washed-tee.webp", "Desc", "BORRADOR", null, ahora, ahora
            )).isInstanceOf(DataIntegrityViolationException.class);

            assertThatThrownBy(() -> insertarFila(
                    jdbc, UUID.randomUUID(), "precio-negativo", "Otra", "VINTAGE", "CAMISETA",
                    "Negro", -500, "assets/washed-tee.webp", "Desc", "BORRADOR", null, ahora, ahora
            )).isInstanceOf(DataIntegrityViolationException.class);

            // 4. PUBLICADA sin publicada_en
            assertThatThrownBy(() -> insertarFila(
                    jdbc, UUID.randomUUID(), "sin-fecha-pub", "Otra", "VINTAGE", "CAMISETA",
                    "Negro", 9000, "assets/washed-tee.webp", "Desc", "PUBLICADA", null, ahora, ahora
            )).isInstanceOf(DataIntegrityViolationException.class);

            // 5. Estilo fuera de catálogo
            assertThatThrownBy(() -> insertarFila(
                    jdbc, UUID.randomUUID(), "estilo-malo", "Otra", "URBANO", "CAMISETA",
                    "Negro", 9000, "assets/washed-tee.webp", "Desc", "BORRADOR", null, ahora, ahora
            )).isInstanceOf(DataIntegrityViolationException.class);

            // 6. Tipo fuera de catálogo
            assertThatThrownBy(() -> insertarFila(
                    jdbc, UUID.randomUUID(), "tipo-malo", "Otra", "VINTAGE", "GORRA",
                    "Negro", 9000, "assets/washed-tee.webp", "Desc", "BORRADOR", null, ahora, ahora
            )).isInstanceOf(DataIntegrityViolationException.class);

            // 7. Estado inválido
            assertThatThrownBy(() -> insertarFila(
                    jdbc, UUID.randomUUID(), "estado-malo", "Otra", "VINTAGE", "CAMISETA",
                    "Negro", 9000, "assets/washed-tee.webp", "Desc", "ELIMINADA", null, ahora, ahora
            )).isInstanceOf(DataIntegrityViolationException.class);

            // 8. Nombre en blanco
            assertThatThrownBy(() -> insertarFila(
                    jdbc, UUID.randomUUID(), "nombre-vacio", "   ", "VINTAGE", "CAMISETA",
                    "Negro", 9000, "assets/washed-tee.webp", "Desc", "BORRADOR", null, ahora, ahora
            )).isInstanceOf(DataIntegrityViolationException.class);

            // 9. actualizada_en anterior a creada_en
            assertThatThrownBy(() -> insertarFila(
                    jdbc, UUID.randomUUID(), "fechas-malas", "Otra", "VINTAGE", "CAMISETA",
                    "Negro", 9000, "assets/washed-tee.webp", "Desc", "BORRADOR", null, ahora, ahora.minusHours(1)
            )).isInstanceOf(DataIntegrityViolationException.class);
        }
    }

    private static ConfigurableApplicationContext iniciarContexto(String dbName, boolean activarLocal) {
        String jdbcUrl = "jdbc:postgresql://" + postgres.getHost() + ":" + postgres.getFirstMappedPort() + "/" + dbName;
        SpringApplicationBuilder builder = new SpringApplicationBuilder(WeforApplication.class)
                .web(WebApplicationType.NONE);
        if (activarLocal) {
            builder.profiles("local");
        }
        return builder.run(
                "--DB_NAME=" + dbName,
                "--DB_USER=" + postgres.getUsername(),
                "--DB_PASSWORD=" + postgres.getPassword(),
                "--DB_PORT=" + postgres.getFirstMappedPort(),
                "--spring.datasource.url=" + jdbcUrl,
                "--spring.datasource.username=" + postgres.getUsername(),
                "--spring.datasource.password=" + postgres.getPassword()
        );
    }

    private static void verificarTresPrendasPiloto(List<Prenda> prendas) {
        assertThat(prendas).hasSize(3);

        Prenda washed = prendas.get(0);
        assertThat(washed.slug()).isEqualTo("washed-tee");
        assertThat(washed.nombre()).isEqualTo("Camiseta Washed");
        assertThat(washed.estilo()).isEqualTo(Estilo.VINTAGE);
        assertThat(washed.tipo()).isEqualTo(TipoPrenda.CAMISETA);
        assertThat(washed.color()).isEqualTo("Carbón");
        assertThat(washed.precio().monto()).isEqualTo(10500);
        assertThat(washed.imagenUrl()).isEqualTo("assets/washed-tee.webp");
        assertThat(washed.descripcion())
                .isEqualTo("Camiseta de corte holgado con un acabado desgastado en tono carbón.");

        Prenda cargo = prendas.get(1);
        assertThat(cargo.slug()).isEqualTo("cargo-utility");
        assertThat(cargo.nombre()).isEqualTo("Cargo Utility");
        assertThat(cargo.estilo()).isEqualTo(Estilo.TENDENCIAS);
        assertThat(cargo.tipo()).isEqualTo(TipoPrenda.PANTALON);
        assertThat(cargo.color()).isEqualTo("Oliva");
        assertThat(cargo.precio().monto()).isEqualTo(18500);
        assertThat(cargo.imagenUrl()).isEqualTo("assets/cargo-utility.webp");
        assertThat(cargo.descripcion())
                .isEqualTo("Pantalón cargo verde oliva de pierna recta, con bolsillos laterales amplios.");

        Prenda hoodie = prendas.get(2);
        assertThat(hoodie.slug()).isEqualTo("hoodie-relax");
        assertThat(hoodie.nombre()).isEqualTo("Hoodie Relax");
        assertThat(hoodie.estilo()).isEqualTo(Estilo.BASICOS);
        assertThat(hoodie.tipo()).isEqualTo(TipoPrenda.SUDADERA);
        assertThat(hoodie.color()).isEqualTo("Crema");
        assertThat(hoodie.precio().monto()).isEqualTo(15900);
        assertThat(hoodie.imagenUrl()).isEqualTo("assets/hoodie-relax.webp");
        assertThat(hoodie.descripcion())
                .isEqualTo("Sudadera en tono crema, con capucha y bolsillo frontal.");
    }

    private static void insertarFila(
            JdbcTemplate jdbc,
            UUID id,
            String slug,
            String nombre,
            String estilo,
            String tipo,
            String color,
            int precioCrc,
            String imagenUrl,
            String descripcion,
            String estado,
            OffsetDateTime publicadaEn,
            OffsetDateTime creadaEn,
            OffsetDateTime actualizadaEn
    ) {
        jdbc.update(
                """
                INSERT INTO catalogo_prendas (
                    id, slug, nombre, estilo, tipo, color, precio_crc,
                    imagen_url, descripcion, estado_publicacion, es_muestra,
                    orden_destacado, publicada_en, creada_en, actualizada_en
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, TRUE, 10, ?, ?, ?)
                """,
                id, slug, nombre, estilo, tipo, color, precioCrc,
                imagenUrl, descripcion, estado, publicadaEn, creadaEn, actualizadaEn
        );
    }
}
