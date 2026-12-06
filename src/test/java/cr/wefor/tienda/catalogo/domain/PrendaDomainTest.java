package cr.wefor.tienda.catalogo.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PrendaDomainTest {

    private static final Instant T0 = Instant.parse("2026-12-01T10:00:00Z");
    private static final Instant T1 = Instant.parse("2026-12-01T12:00:00Z");
    private static final Instant T2 = Instant.parse("2026-12-01T14:00:00Z");

    @ParameterizedTest
    @ValueSource(ints = {0, -1, -10500})
    void precioCrcRechazaValoresNoPositivos(int montoInvalido) {
        assertThatThrownBy(() -> PrecioCrc.de(montoInvalido))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("positivo");
    }

    @Test
    void precioCrcAceptaEnteroPositivoYExponeMonedaCrc() {
        PrecioCrc precio = PrecioCrc.de(10500);
        assertThat(precio.monto()).isEqualTo(10500);
        assertThat(precio.moneda()).isEqualTo("CRC");
    }

    @Test
    void estiloYTipoPrendaResuelvenClavesYRechazanDesconocidos() {
        assertThat(Estilo.desdeClave("vintage")).isEqualTo(Estilo.VINTAGE);
        assertThat(Estilo.desdeClave("  BASICOS ")).isEqualTo(Estilo.BASICOS);
        assertThat(Estilo.TENDENCIAS.etiqueta()).isEqualTo("Tendencias");
        assertThatThrownBy(() -> Estilo.desdeClave("urbano"))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(TipoPrenda.desdeClave("camiseta")).isEqualTo(TipoPrenda.CAMISETA);
        assertThat(TipoPrenda.desdeClave("PANTALON")).isEqualTo(TipoPrenda.PANTALON);
        assertThat(TipoPrenda.SUDADERA.etiqueta()).isEqualTo("Sudaderas");
        assertThatThrownBy(() -> TipoPrenda.desdeClave("gorra"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void prendaPublicadaExigePublicadaEn() {
        assertThatThrownBy(() -> Prenda.crearPublicada(
                UUID.randomUUID(),
                "washed-tee",
                "Camiseta Washed",
                Estilo.VINTAGE,
                TipoPrenda.CAMISETA,
                "Carbón",
                PrecioCrc.de(10500),
                "assets/washed-tee.webp",
                "Descripción válida",
                true,
                1,
                null,
                T0
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("publicadaEn");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "Washed-Tee", "washed_tee", "-washed", "washed-", "washed--tee", "con espacio"})
    void rechazaSlugsConFormatoInvalido(String slugInvalido) {
        assertThatThrownBy(() -> Prenda.crearBorrador(
                UUID.randomUUID(),
                slugInvalido,
                "Camiseta Washed",
                Estilo.VINTAGE,
                TipoPrenda.CAMISETA,
                "Carbón",
                PrecioCrc.de(10500),
                "assets/washed-tee.webp",
                "Descripción válida",
                true,
                1,
                T0
        ))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rechazaCamposObligatoriosVaciosYFechasIncoherentes() {
        assertThatThrownBy(() -> Prenda.crearBorrador(
                UUID.randomUUID(),
                "washed-tee",
                "   ",
                Estilo.VINTAGE,
                TipoPrenda.CAMISETA,
                "Carbón",
                PrecioCrc.de(10500),
                "assets/washed-tee.webp",
                "Descripción válida",
                true,
                1,
                T0
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("nombre");

        assertThatThrownBy(() -> Prenda.reconstituir(
                UUID.randomUUID(),
                "washed-tee",
                "Camiseta Washed",
                Estilo.VINTAGE,
                TipoPrenda.CAMISETA,
                "Carbón",
                PrecioCrc.de(10500),
                "assets/washed-tee.webp",
                "Descripción válida",
                EstadoPublicacion.BORRADOR,
                true,
                1,
                null,
                T1,
                T0
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("actualizadaEn");
    }

    @Test
    void cicloDeVidaBorradorPublicadaArchivadaAplicaReglasDeDominio() {
        Prenda borrador = Prenda.crearBorrador(
                UUID.randomUUID(),
                "washed-tee",
                "Camiseta Washed",
                Estilo.VINTAGE,
                TipoPrenda.CAMISETA,
                "Carbón",
                PrecioCrc.de(10500),
                "assets/washed-tee.webp",
                "Camiseta de corte holgado.",
                true,
                1,
                T0
        );

        assertThat(borrador.estadoPublicacion()).isEqualTo(EstadoPublicacion.BORRADOR);
        assertThat(borrador.publicadaEn()).isNull();
        assertThat(borrador.esVisibleEnCatalogoPublico()).isFalse();

        Prenda publicada = borrador.publicar(T1);
        assertThat(publicada.estadoPublicacion()).isEqualTo(EstadoPublicacion.PUBLICADA);
        assertThat(publicada.publicadaEn()).isEqualTo(T1);
        assertThat(publicada.actualizadaEn()).isEqualTo(T1);
        assertThat(publicada.esVisibleEnCatalogoPublico()).isTrue();

        assertThatThrownBy(() -> publicada.publicar(T2))
                .isInstanceOf(IllegalStateException.class);

        Prenda archivada = publicada.archivar(T2);
        assertThat(archivada.estadoPublicacion()).isEqualTo(EstadoPublicacion.ARCHIVADA);
        assertThat(archivada.publicadaEn()).isEqualTo(T1);
        assertThat(archivada.esVisibleEnCatalogoPublico()).isFalse();

        assertThatThrownBy(() -> archivada.publicar(T2))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> archivada.archivar(T2))
                .isInstanceOf(IllegalStateException.class);
    }
}
