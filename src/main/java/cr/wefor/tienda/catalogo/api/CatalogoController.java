package cr.wefor.tienda.catalogo.api;

import cr.wefor.tienda.catalogo.api.ParametroCatalogoInvalidoException.CampoError;
import cr.wefor.tienda.catalogo.api.dto.CatalogoListadoResponse;
import cr.wefor.tienda.catalogo.api.dto.PrendaDetalleResponse;
import cr.wefor.tienda.catalogo.api.dto.PrendaResumenResponse;
import cr.wefor.tienda.catalogo.application.ConsultarCatalogoService;
import cr.wefor.tienda.catalogo.domain.Estilo;
import cr.wefor.tienda.catalogo.domain.Prenda;
import cr.wefor.tienda.catalogo.domain.TipoPrenda;
import cr.wefor.tienda.shared.web.ApiErrorCode;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/catalogo")
public class CatalogoController {

    private static final Pattern SLUG_PATTERN = Pattern.compile("^[a-z0-9]+(-[a-z0-9]+)*$");

    private final ConsultarCatalogoService consultarCatalogoService;

    public CatalogoController(ConsultarCatalogoService consultarCatalogoService) {
        this.consultarCatalogoService = consultarCatalogoService;
    }

    @GetMapping("/prendas")
    public CatalogoListadoResponse listarPrendas(
            @RequestParam(name = "estilo", required = false) String estiloParam,
            @RequestParam(name = "tipo", required = false) String tipoParam
    ) {
        List<CampoError> errores = new ArrayList<>();
        Estilo estilo = parsearEstilo(estiloParam, errores);
        TipoPrenda tipo = parsearTipo(tipoParam, errores);

        if (!errores.isEmpty()) {
            throw new ParametroCatalogoInvalidoException(
                    ApiErrorCode.FILTRO_CATALOGO_INVALIDO,
                    "Uno o más filtros del catálogo no son válidos.",
                    errores
            );
        }

        List<PrendaResumenResponse> items = consultarCatalogoService.listarPublicadas(estilo, tipo)
                .stream()
                .map(PrendaResumenResponse::desde)
                .toList();

        return new CatalogoListadoResponse(items);
    }

    @GetMapping("/prendas/{slug}")
    public PrendaDetalleResponse obtenerDetalle(@PathVariable("slug") String slug) {
        validarSlug(slug);
        Prenda prenda = consultarCatalogoService.obtenerPublicadaPorSlug(slug);
        return PrendaDetalleResponse.desde(prenda);
    }

    private static Estilo parsearEstilo(String valor, List<CampoError> errores) {
        if (valor == null) {
            return null;
        }
        for (Estilo candidato : Estilo.values()) {
            if (candidato.clave().equals(valor)) {
                return candidato;
            }
        }
        errores.add(new CampoError(
                "estilo",
                "Debe omitirse o ser uno de: vintage, basicos, tendencias."
        ));
        return null;
    }

    private static TipoPrenda parsearTipo(String valor, List<CampoError> errores) {
        if (valor == null) {
            return null;
        }
        for (TipoPrenda candidato : TipoPrenda.values()) {
            if (candidato.clave().equals(valor)) {
                return candidato;
            }
        }
        errores.add(new CampoError(
                "tipo",
                "Debe omitirse o ser uno de: camiseta, pantalon, sudadera."
        ));
        return null;
    }

    private static void validarSlug(String slug) {
        if (slug == null
                || slug.isEmpty()
                || slug.length() > Prenda.MAX_SLUG_LENGTH
                || !SLUG_PATTERN.matcher(slug).matches()) {
            throw new ParametroCatalogoInvalidoException(
                    ApiErrorCode.SLUG_INVALIDO,
                    "El identificador de la prenda debe tener máximo 80 caracteres y usar solo minúsculas, dígitos y guiones simples.",
                    List.of(new CampoError(
                            "slug",
                            "Formato esperado: segmentos alfanuméricos en minúscula separados por guiones (máximo 80 caracteres)."
                    ))
            );
        }
    }
}
