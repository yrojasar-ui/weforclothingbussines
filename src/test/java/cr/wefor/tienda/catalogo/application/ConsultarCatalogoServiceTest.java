package cr.wefor.tienda.catalogo.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import cr.wefor.tienda.catalogo.domain.Estilo;
import cr.wefor.tienda.catalogo.domain.PrecioCrc;
import cr.wefor.tienda.catalogo.domain.Prenda;
import cr.wefor.tienda.catalogo.domain.PrendaNoEncontradaException;
import cr.wefor.tienda.catalogo.domain.PrendaRepository;
import cr.wefor.tienda.catalogo.domain.TipoPrenda;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ConsultarCatalogoServiceTest {

    private static final Instant T0 = Instant.parse("2026-12-01T00:00:00Z");

    @Test
    void filtraPrendasNoPublicadasComoDefensaEnProfundidad() {
        PrendaRepository repo = mock(PrendaRepository.class);
        ConsultarCatalogoService service = new ConsultarCatalogoService(repo);

        Prenda publicada = Prenda.crearPublicada(
                UUID.randomUUID(), "washed-tee", "Camiseta Washed", Estilo.VINTAGE, TipoPrenda.CAMISETA,
                "Carbón", PrecioCrc.de(10500), "assets/washed-tee.webp", "Descripción", true, 1, T0, T0
        );
        Prenda borrador = Prenda.crearBorrador(
                UUID.randomUUID(), "borrador-tee", "Borrador", Estilo.VINTAGE, TipoPrenda.CAMISETA,
                "Negro", PrecioCrc.de(9000), "assets/washed-tee.webp", "Descripción", true, 2, T0
        );

        when(repo.buscarPublicadas(Estilo.VINTAGE, null)).thenReturn(List.of(publicada, borrador));

        assertThat(service.listarPublicadas(Estilo.VINTAGE, null))
                .extracting(Prenda::slug)
                .containsExactly("washed-tee");
    }

    @Test
    void lanzaPrendaNoEncontradaCuandoNoExisteONoEsVisible() {
        PrendaRepository repo = mock(PrendaRepository.class);
        ConsultarCatalogoService service = new ConsultarCatalogoService(repo);

        Prenda borrador = Prenda.crearBorrador(
                UUID.randomUUID(), "borrador-tee", "Borrador", Estilo.VINTAGE, TipoPrenda.CAMISETA,
                "Negro", PrecioCrc.de(9000), "assets/washed-tee.webp", "Descripción", true, 2, T0
        );

        when(repo.buscarPublicadaPorSlug("borrador-tee")).thenReturn(Optional.of(borrador));
        when(repo.buscarPublicadaPorSlug("no-existe")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.obtenerPublicadaPorSlug("borrador-tee"))
                .isInstanceOf(PrendaNoEncontradaException.class);
        assertThatThrownBy(() -> service.obtenerPublicadaPorSlug("no-existe"))
                .isInstanceOf(PrendaNoEncontradaException.class);
    }
}
