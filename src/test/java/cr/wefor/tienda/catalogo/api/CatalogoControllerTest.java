package cr.wefor.tienda.catalogo.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cr.wefor.tienda.catalogo.application.ConsultarCatalogoService;
import cr.wefor.tienda.catalogo.domain.Estilo;
import cr.wefor.tienda.catalogo.domain.PrecioCrc;
import cr.wefor.tienda.catalogo.domain.Prenda;
import cr.wefor.tienda.catalogo.domain.PrendaNoEncontradaException;
import cr.wefor.tienda.catalogo.domain.TipoPrenda;
import cr.wefor.tienda.shared.web.GlobalExceptionHandler;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@WebMvcTest(CatalogoController.class)
@Import(GlobalExceptionHandler.class)
@ExtendWith(OutputCaptureExtension.class)
class CatalogoControllerTest {

    private static final Instant PUBLICADA_EN = Instant.parse("2026-12-01T00:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ConsultarCatalogoService consultarCatalogoService;

    @Test
    void listadoSinFiltrosSerializaDtoResumenExactoYDelegaConNulos() throws Exception {
        Prenda prenda = crearPrendaPublicadoEjemplo();
        when(consultarCatalogoService.listarPublicadas(null, null)).thenReturn(List.of(prenda));

        mockMvc.perform(get("/api/v1/catalogo/prendas"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].slug").value("washed-tee"))
                .andExpect(jsonPath("$.items[0].nombre").value("Camiseta Washed"))
                .andExpect(jsonPath("$.items[0].estilo").value("vintage"))
                .andExpect(jsonPath("$.items[0].estiloEtiqueta").value("Vintage"))
                .andExpect(jsonPath("$.items[0].tipo").value("camiseta"))
                .andExpect(jsonPath("$.items[0].tipoEtiqueta").value("Camisetas"))
                .andExpect(jsonPath("$.items[0].color").value("Carbón"))
                .andExpect(jsonPath("$.items[0].precioCrc").value(10500))
                .andExpect(jsonPath("$.items[0].moneda").value("CRC"))
                .andExpect(jsonPath("$.items[0].imagenUrl").value("assets/washed-tee.webp"))
                .andExpect(jsonPath("$.items[0].esMuestra").value(true))
                .andExpect(jsonPath("$.items[0].descripcion").doesNotExist())
                .andExpect(jsonPath("$.items[0].publicadaEn").doesNotExist())
                .andExpect(jsonPath("$.items[0].id").doesNotExist());

        verify(consultarCatalogoService).listarPublicadas(null, null);
    }

    @Test
    void listadoConFiltrosIndividualesDelegaCorrectamente() throws Exception {
        when(consultarCatalogoService.listarPublicadas(Estilo.VINTAGE, null))
                .thenReturn(List.of(crearPrendaPublicadoEjemplo()));
        when(consultarCatalogoService.listarPublicadas(null, TipoPrenda.PANTALON))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/v1/catalogo/prendas").param("estilo", "vintage"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)));

        mockMvc.perform(get("/api/v1/catalogo/prendas").param("tipo", "pantalon"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(0)));

        verify(consultarCatalogoService).listarPublicadas(Estilo.VINTAGE, null);
        verify(consultarCatalogoService).listarPublicadas(null, TipoPrenda.PANTALON);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "todos", "urbano", "VINTAGE"})
    void listadoConEstiloInvalidoDevuelve400ProblemJson(String valorInvalido) throws Exception {
        mockMvc.perform(get("/api/v1/catalogo/prendas").param("estilo", valorInvalido))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("FILTRO_CATALOGO_INVALIDO"))
                .andExpect(jsonPath("$.type").value("https://wefor.cr/errores/filtro-catalogo-invalido"))
                .andExpect(jsonPath("$.errors[0].campo").value("estilo"));

        verifyNoInteractions(consultarCatalogoService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "todos", "gorra", "CAMISETA"})
    void listadoConTipoInvalidoDevuelve400ProblemJson(String valorInvalido) throws Exception {
        mockMvc.perform(get("/api/v1/catalogo/prendas").param("tipo", valorInvalido))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("FILTRO_CATALOGO_INVALIDO"))
                .andExpect(jsonPath("$.errors[0].campo").value("tipo"));

        verifyNoInteractions(consultarCatalogoService);
    }

    @Test
    void detallePublicadoSerializaDtoDetalleConDescripcionYPublicadaEnIso8601() throws Exception {
        Prenda prenda = crearPrendaPublicadoEjemplo();
        when(consultarCatalogoService.obtenerPublicadaPorSlug("washed-tee")).thenReturn(prenda);

        mockMvc.perform(get("/api/v1/catalogo/prendas/washed-tee"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.slug").value("washed-tee"))
                .andExpect(jsonPath("$.nombre").value("Camiseta Washed"))
                .andExpect(jsonPath("$.estilo").value("vintage"))
                .andExpect(jsonPath("$.estiloEtiqueta").value("Vintage"))
                .andExpect(jsonPath("$.tipo").value("camiseta"))
                .andExpect(jsonPath("$.tipoEtiqueta").value("Camisetas"))
                .andExpect(jsonPath("$.color").value("Carbón"))
                .andExpect(jsonPath("$.precioCrc").value(10500))
                .andExpect(jsonPath("$.moneda").value("CRC"))
                .andExpect(jsonPath("$.imagenUrl").value("assets/washed-tee.webp"))
                .andExpect(jsonPath("$.esMuestra").value(true))
                .andExpect(jsonPath("$.descripcion").value(
                        "Camiseta de corte holgado con un acabado desgastado en tono carbón."))
                .andExpect(jsonPath("$.publicadaEn").value("2026-12-01T00:00:00Z"))
                .andExpect(jsonPath("$.id").doesNotExist());
    }

    @Test
    void detalleAceptaSlugValidoDeExactamente80Caracteres() throws Exception {
        String slug80 = "a".repeat(80);
        when(consultarCatalogoService.obtenerPublicadaPorSlug(slug80))
                .thenThrow(new PrendaNoEncontradaException(slug80));

        mockMvc.perform(get("/api/v1/catalogo/prendas/{slug}", slug80))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("PRENDA_NO_ENCONTRADA"));

        verify(consultarCatalogoService).obtenerPublicadaPorSlug(slug80);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Washed-Tee", "washed_tee", "-washed", "washed-", "washed--tee", "con espacio"})
    void detalleConSlugMalformadoDevuelve400ProblemJson(String slugInvalido) throws Exception {
        mockMvc.perform(get("/api/v1/catalogo/prendas/{slug}", slugInvalido))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("SLUG_INVALIDO"))
                .andExpect(jsonPath("$.type").value("https://wefor.cr/errores/slug-invalido"))
                .andExpect(jsonPath("$.errors[0].campo").value("slug"));

        verifyNoInteractions(consultarCatalogoService);
    }

    @Test
    void detalleConSlugMayorA80CaracteresDevuelve400ProblemJson() throws Exception {
        String slug81 = "a".repeat(81);

        mockMvc.perform(get("/api/v1/catalogo/prendas/{slug}", slug81))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("SLUG_INVALIDO"));

        verifyNoInteractions(consultarCatalogoService);
    }

    @Test
    void detalleNoEncontradoDevuelve404ProblemJson() throws Exception {
        when(consultarCatalogoService.obtenerPublicadaPorSlug("no-existe"))
                .thenThrow(new PrendaNoEncontradaException("no-existe"));

        mockMvc.perform(get("/api/v1/catalogo/prendas/no-existe"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("PRENDA_NO_ENCONTRADA"))
                .andExpect(jsonPath("$.detail").value(
                        "No existe una prenda publicada con el identificador solicitado."));
    }

    @Test
    void errorInesperadoSeRegistraUnaSolaVezYDevuelve500GenericoSinFugas(CapturedOutput output) throws Exception {
        when(consultarCatalogoService.listarPublicadas(null, null))
                .thenThrow(new RuntimeException("SELECT * FROM catalogo_prendas; password=clave_secreta"));

        MvcResult result = mockMvc.perform(get("/api/v1/catalogo/prendas"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.code").value("ERROR_INTERNO"))
                .andExpect(jsonPath("$.detail").value("Ocurrió un error interno inesperado."))
                .andReturn();

        String body = result.getResponse().getContentAsString();
        assertThat(body)
                .doesNotContain("SELECT")
                .doesNotContain("catalogo_prendas")
                .doesNotContain("clave_secreta")
                .doesNotContain("RuntimeException");

        long ocurrencias = output.getOut().lines()
                .filter(line -> line.contains("Error inesperado procesando GET /api/v1/catalogo/prendas"))
                .count();
        assertThat(ocurrencias).isEqualTo(1);
    }

    private static Prenda crearPrendaPublicadoEjemplo() {
        return Prenda.crearPublicada(
                UUID.fromString("11111111-1111-4111-8111-111111111101"),
                "washed-tee",
                "Camiseta Washed",
                Estilo.VINTAGE,
                TipoPrenda.CAMISETA,
                "Carbón",
                PrecioCrc.de(10500),
                "assets/washed-tee.webp",
                "Camiseta de corte holgado con un acabado desgastado en tono carbón.",
                true,
                1,
                PUBLICADA_EN,
                PUBLICADA_EN
        );
    }
}
