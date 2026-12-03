package cr.wefor.tienda.shared.web;

import cr.wefor.tienda.catalogo.api.ParametroCatalogoInvalidoException;
import cr.wefor.tienda.catalogo.domain.PrendaNoEncontradaException;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ParametroCatalogoInvalidoException.class)
    public ResponseEntity<ProblemDetail> handleParametroInvalido(
            ParametroCatalogoInvalidoException ex,
            HttpServletRequest request
    ) {
        ProblemDetail problem = construirProblema(
                HttpStatus.BAD_REQUEST,
                ex.errorCode(),
                ex.getMessage(),
                request
        );
        if (!ex.errors().isEmpty()) {
            problem.setProperty("errors", ex.errors());
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problem);
    }

    @ExceptionHandler(PrendaNoEncontradaException.class)
    public ResponseEntity<ProblemDetail> handlePrendaNoEncontrada(
            PrendaNoEncontradaException ex,
            HttpServletRequest request
    ) {
        ProblemDetail problem = construirProblema(
                HttpStatus.NOT_FOUND,
                ApiErrorCode.PRENDA_NO_ENCONTRADA,
                "No existe una prenda publicada con el identificador solicitado.",
                request
        );
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problem);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ProblemDetail> handleIllegalArgument(
            IllegalArgumentException ex,
            HttpServletRequest request
    ) {
        ProblemDetail problem = construirProblema(
                HttpStatus.BAD_REQUEST,
                ApiErrorCode.SOLICITUD_INVALIDA,
                "La solicitud contiene parámetros inválidos.",
                request
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problem);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleUnexpected(
            Exception ex,
            HttpServletRequest request
    ) {
        log.error("Error inesperado procesando {} {}", request.getMethod(), request.getRequestURI(), ex);
        ProblemDetail problem = construirProblema(
                HttpStatus.INTERNAL_SERVER_ERROR,
                ApiErrorCode.ERROR_INTERNO,
                "Ocurrió un error interno inesperado.",
                request
        );
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problem);
    }

    private static ProblemDetail construirProblema(
            HttpStatus status,
            ApiErrorCode errorCode,
            String detail,
            HttpServletRequest request
    ) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(URI.create(errorCode.typeUri()));
        problem.setTitle(errorCode.title());
        asignarInstance(problem, request);
        problem.setProperty("code", errorCode.name());
        return problem;
    }

    private static void asignarInstance(ProblemDetail problem, HttpServletRequest request) {
        String uri = request.getRequestURI();
        if (uri == null || uri.isBlank()) {
            return;
        }
        try {
            problem.setInstance(URI.create(uri));
        } catch (IllegalArgumentException ignored) {
            // Evita fallos si la ruta entrante contiene caracteres no codificados
        }
    }
}
