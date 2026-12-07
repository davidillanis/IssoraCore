package com.issora.core.rest;

import org.springframework.http.HttpStatusCode;

import java.io.Serial;
import java.util.List;

/** A client error whose message, details and optional code are safe to publish. */
public final class PublicRestException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    private final HttpStatusCode status;
    private final List<String> details;
    private final String code;

    private PublicRestException(HttpStatusCode status, String message, List<String> details, String code) {
        super(message);
        if (status == null || !status.is4xxClientError()) {
            throw new IllegalArgumentException("Public REST errors require a 4xx status");
        }
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("Public REST errors require a non-blank message");
        }
        if (details == null || details.stream().anyMatch(detail -> detail == null || detail.isBlank())) {
            throw new IllegalArgumentException("Public REST error details must be a list of non-blank messages");
        }
        if (code != null && code.isBlank()) {
            throw new IllegalArgumentException("A public REST error code must not be blank");
        }
        this.status = status;
        this.details = List.copyOf(details);
        this.code = code;
    }

    /** Creates a public error without a code. Use an empty list when the message is sufficient. */
    public static PublicRestException of(HttpStatusCode status, String message, List<String> details) {
        return of(status, message, details, null);
    }

    /**
     * Creates a public error with a Spanish message for known 4xx statuses.
     * Unrecognized 4xx statuses use "Error del cliente"; use the overload with
     * an explicit message if the application needs a more specific description.
     */
    public static PublicRestException of(HttpStatusCode status, List<String> details) {
        if (status == null || !status.is4xxClientError()) {
            throw new IllegalArgumentException("Public REST errors require a 4xx status");
        }
        return of(status, defaultMessage(status.value()), details);
    }

    private static String defaultMessage(int status) {
        return switch (status) {
            case 400 -> "Solicitud incorrecta";
            case 401 -> "No autenticado";
            case 402 -> "Pago requerido";
            case 403 -> "Prohibido";
            case 404 -> "Recurso no encontrado";
            case 405 -> "Método no permitido";
            case 406 -> "No aceptable";
            case 407 -> "Autenticación de proxy requerida";
            case 408 -> "Tiempo de espera de la solicitud agotado";
            case 409 -> "Conflicto";
            case 410 -> "Recurso ya no disponible";
            case 411 -> "Longitud requerida";
            case 412 -> "Condición previa fallida";
            case 413 -> "Contenido demasiado grande";
            case 414 -> "URI demasiado larga";
            case 415 -> "Tipo de contenido no admitido";
            case 416 -> "Rango solicitado no satisfacible";
            case 417 -> "Expectativa fallida";
            case 418 -> "Soy una tetera";
            case 421 -> "Solicitud mal dirigida";
            case 422 -> "Contenido no procesable";
            case 423 -> "Bloqueado";
            case 424 -> "Dependencia fallida";
            case 425 -> "Demasiado pronto";
            case 426 -> "Actualización requerida";
            case 428 -> "Condición previa requerida";
            case 429 -> "Demasiadas solicitudes";
            case 431 -> "Campos de cabecera demasiado grandes";
            case 451 -> "No disponible por motivos legales";
            default -> "Error del cliente";
        };
    }

    /** Creates a public error, keeping the supplied code and detail order. */
    public static PublicRestException of(HttpStatusCode status, String message, List<String> details, String code) {
        return new PublicRestException(status, message, details, code);
    }

    public HttpStatusCode getStatus() {
        return status;
    }

    public List<String> getDetails() {
        return details;
    }

    public String getCode() {
        return code;
    }
}
