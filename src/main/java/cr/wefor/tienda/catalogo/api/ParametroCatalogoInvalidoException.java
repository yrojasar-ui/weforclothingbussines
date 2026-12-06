package cr.wefor.tienda.catalogo.api;

import cr.wefor.tienda.shared.web.ApiErrorCode;
import java.util.List;

public class ParametroCatalogoInvalidoException extends RuntimeException {

    private final ApiErrorCode errorCode;
    private final List<CampoError> errors;

    public ParametroCatalogoInvalidoException(ApiErrorCode errorCode, String detail, List<CampoError> errors) {
        super(detail);
        this.errorCode = errorCode;
        this.errors = List.copyOf(errors);
    }

    public ApiErrorCode errorCode() {
        return errorCode;
    }

    public List<CampoError> errors() {
        return errors;
    }

    public record CampoError(String campo, String motivo) {
    }
}
