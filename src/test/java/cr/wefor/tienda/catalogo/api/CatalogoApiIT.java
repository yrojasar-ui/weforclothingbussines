package cr.wefor.tienda.catalogo.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestClient;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CatalogoApiIT {

    private static final UUID ID_ALFA_UNO = UUID.fromString("00000000-0000-4000-8000-000000000001");
    private static final UUID ID_ALFA_DOS = UUID.fromString("00000000-0000-4000-8000-000000000002");
    private static final UUID ID_BETA_UNO = UUID.fromString("00000000-0000-4000-8000-000000000003");
    private static final UUID ID_ORDEN_DOS = UUID.fromString("00000000-0000-4000-8000-000000000004");

    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17.12-alpine");

    @DynamicPropertySource
    static void configurarDatasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private RestClient client;

    @BeforeEach
    void prepararFixturesHttp() {
        client = RestClient.builder()
                .baseUrl("http://localhost:" + port)
                .defaultStatusHandler(status -> true, (req, res) -> {})
                .build();

        jdbcTemplate.execute("DELETE FROM catalogo_prendas");

        OffsetDateTime t0 = OffsetDateTime.parse("2026-12-01T00:00:00Z");
        OffsetDateTime t1 = OffsetDateTime.parse("2026-12-01T02:00:00Z");

        // Desempate por id cuando orden_destacado y nombre coinciden
        insertar(ID_ALFA_DOS, "alfa-dos", "Alfa", "VINTAGE", "CAMISETA", "Negro", 11000,
                "PUBLICADA", 1, t0, t0, t0);
        insertar(ID_ALFA_UNO, "alfa-uno", "Alfa", "VINTAGE", "CAMISETA", "Carbón", 10500,
                "PUBLICADA", 1, t0, t0, t0);
        // Desempate por nombre con mismo orden_destacado=1
        insertar(ID_BETA_UNO, "beta-uno", "Beta", "TENDENCIAS", "PANTALON", "Oliva", 18500,
                "PUBLICADA", 1, t0, t0, t0);
        // Orden superior (orden_destacado=2) aunque nombre empiece con A
        insertar(ID_ORDEN_DOS, "orden-dos", "Aaa Sudadera", "BASICOS", "SUDADERA", "Crema", 15900,
                "PUBLICADA", 2, t0, t0, t0);

        // No visibles públicamente
        insertar(UUID.randomUUID(), "borrador-vintage", "Borrador Vintage", "VINTAGE", "CAMISETA", "Gris", 9900,
                "BORRADOR", 0, null, t0, t0);
        insertar(UUID.randomUUID(), "archivada-tendencias", "Archivada Cargo", "TENDENCIAS", "PANTALON", "Verde", 17500,
                "ARCHIVADA", 0, t0, t0, t1);
    }

    @Test
    @SuppressWarnings("unchecked")
    void listadoRespetaOrdenFijoYExcluyeBorradoresYArchivados() {
        ResponseEntity<Map> res = client.get()
                .uri("/api/v1/catalogo/prendas")
                .retrieve()
                .toEntity(Map.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(res.getHeaders().getContentType()).isNotNull();
        assertThat(res.getHeaders().getContentType().isCompatibleWith(MediaType.APPLICATION_JSON)).isTrue();

        List<Map<String, Object>> items = (List<Map<String, Object>>) res.getBody().get("items");
        assertThat(items)
                .extracting(item -> item.get("slug"))
                .containsExactly("alfa-uno", "alfa-dos", "beta-uno", "orden-dos");
    }

    @Test
    @SuppressWarnings("unchecked")
    void filtrosCombinadosConAndYResultadoVacioFuncionanContraPostgres() {
        ResponseEntity<Map> combinados = client.get()
                .uri("/api/v1/catalogo/prendas?estilo=vintage&tipo=camiseta")
                .retrieve()
                .toEntity(Map.class);

        assertThat(combinados.getStatusCode()).isEqualTo(HttpStatus.OK);
        List<Map<String, Object>> items = (List<Map<String, Object>>) combinados.getBody().get("items");
        assertThat(items)
                .extracting(item -> item.get("slug"))
                .containsExactly("alfa-uno", "alfa-dos");

        ResponseEntity<Map> vacio = client.get()
                .uri("/api/v1/catalogo/prendas?estilo=basicos&tipo=pantalon")
                .retrieve()
                .toEntity(Map.class);

        assertThat(vacio.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat((List<Object>) vacio.getBody().get("items")).isEmpty();
    }

    @Test
    @SuppressWarnings("unchecked")
    void detallePublicadoDevuelve200YExcluyeBorradorArchivadaEInexistenteConMismo404() {
        ResponseEntity<Map> detalle = client.get()
                .uri("/api/v1/catalogo/prendas/alfa-uno")
                .retrieve()
                .toEntity(Map.class);

        assertThat(detalle.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<String, Object> body = detalle.getBody();
        assertThat(body.get("slug")).isEqualTo("alfa-uno");
        assertThat(body.get("nombre")).isEqualTo("Alfa");
        assertThat(body.get("estilo")).isEqualTo("vintage");
        assertThat(body.get("estiloEtiqueta")).isEqualTo("Vintage");
        assertThat(body.get("tipo")).isEqualTo("camiseta");
        assertThat(body.get("tipoEtiqueta")).isEqualTo("Camisetas");
        assertThat(body.get("color")).isEqualTo("Carbón");
        assertThat(body.get("precioCrc")).isEqualTo(10500);
        assertThat(body.get("moneda")).isEqualTo("CRC");
        assertThat(body.get("imagenUrl")).isEqualTo("assets/washed-tee.webp");
        assertThat(body.get("esMuestra")).isEqualTo(true);
        assertThat(body.get("descripcion")).isEqualTo("Descripción fixture HTTP.");
        assertThat(body.get("publicadaEn")).isEqualTo("2026-12-01T00:00:00Z");

        ResponseEntity<Map> noExiste = client.get()
                .uri("/api/v1/catalogo/prendas/no-existe")
                .retrieve()
                .toEntity(Map.class);
        ResponseEntity<Map> borrador = client.get()
                .uri("/api/v1/catalogo/prendas/borrador-vintage")
                .retrieve()
                .toEntity(Map.class);
        ResponseEntity<Map> archivada = client.get()
                .uri("/api/v1/catalogo/prendas/archivada-tendencias")
                .retrieve()
                .toEntity(Map.class);

        for (ResponseEntity<Map> res404 : List.of(noExiste, borrador, archivada)) {
            assertThat(res404.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
            assertThat(res404.getHeaders().getContentType()).isNotNull();
            assertThat(res404.getHeaders().getContentType()
                    .isCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)).isTrue();
            assertThat(res404.getBody().get("status")).isEqualTo(404);
            assertThat(res404.getBody().get("code")).isEqualTo("PRENDA_NO_ENCONTRADA");
            assertThat(res404.getBody().get("title")).isEqualTo("Prenda no encontrada");
            assertThat(res404.getBody().get("detail"))
                    .isEqualTo("No existe una prenda publicada con el identificador solicitado.");
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void filtrosYSlugsInvalidosDevuelven400ProblemJsonEnHttpReal() {
        ResponseEntity<Map> estiloTodos = client.get()
                .uri("/api/v1/catalogo/prendas?estilo=todos")
                .retrieve()
                .toEntity(Map.class);
        assertThat(estiloTodos.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(estiloTodos.getHeaders().getContentType()
                .isCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)).isTrue();
        assertThat(estiloTodos.getBody().get("code")).isEqualTo("FILTRO_CATALOGO_INVALIDO");

        ResponseEntity<Map> tipoVacio = client.get()
                .uri("/api/v1/catalogo/prendas?tipo=")
                .retrieve()
                .toEntity(Map.class);
        assertThat(tipoVacio.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(tipoVacio.getHeaders().getContentType()
                .isCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)).isTrue();
        assertThat(tipoVacio.getBody().get("code")).isEqualTo("FILTRO_CATALOGO_INVALIDO");

        ResponseEntity<Map> slugMalformado = client.get()
                .uri("/api/v1/catalogo/prendas/Slug_Invalido")
                .retrieve()
                .toEntity(Map.class);
        assertThat(slugMalformado.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(slugMalformado.getHeaders().getContentType()
                .isCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)).isTrue();
        assertThat(slugMalformado.getBody().get("code")).isEqualTo("SLUG_INVALIDO");

        ResponseEntity<Map> slugLargo = client.get()
                .uri("/api/v1/catalogo/prendas/" + "a".repeat(81))
                .retrieve()
                .toEntity(Map.class);
        assertThat(slugLargo.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(slugLargo.getHeaders().getContentType()
                .isCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)).isTrue();
        assertThat(slugLargo.getBody().get("code")).isEqualTo("SLUG_INVALIDO");
    }

    private void insertar(
            UUID id,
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
                ) VALUES (?, ?, ?, ?, ?, ?, ?, 'assets/washed-tee.webp', 'Descripción fixture HTTP.', ?, TRUE, ?, ?, ?, ?)
                """,
                id, slug, nombre, estilo, tipo, color, precioCrc,
                estado, ordenDestacado, publicadaEn, creadaEn, actualizadaEn
        );
    }
}
