package com.issora.core.rest.mvc;

import com.issora.core.infrastructure.util.EMessage;
import com.issora.core.infrastructure.util.ValidationErrors;
import com.issora.core.rest.PublicRestException;
import com.issora.core.rest.RestResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.beans.TypeMismatchException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Opt-in MVC error responses. Import this class explicitly in an application;
 * the library does not register it through auto-configuration.
 */
@RestControllerAdvice
public class IssoraMvcExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(IssoraMvcExceptionHandler.class);

    @ExceptionHandler(PublicRestException.class)
    public ResponseEntity<RestResponse<Void>> handlePublicError(PublicRestException error) {
        return ResponseEntity.status(error.getStatus()).body(new RestResponse<>(
                false, error.getMessage(), error.getCode(), error.getDetails(), null));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<RestResponse<Void>> handleUnexpectedError(Exception error) {
        log.error("Unhandled MVC request failure", error);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(new RestResponse<>(
                false, EMessage.INTERNAL_SERVER_ERROR.getMessage(), null,
                List.of(EMessage.ERROR_GENERIC.getMessage()), null));
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException error, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return ResponseEntity.badRequest().body(new RestResponse<>(
                false, EMessage.ERROR_VALIDATION.getMessage(), null,
                ValidationErrors.from(error.getBindingResult()), null));
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException error, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return badRequest("Invalid request body");
    }

    @Override
    protected ResponseEntity<Object> handleMissingServletRequestParameter(
            MissingServletRequestParameterException error, HttpHeaders headers, HttpStatusCode status,
            WebRequest request) {
        return badRequest("Required parameter: " + error.getParameterName());
    }

    @Override
    protected ResponseEntity<Object> handleTypeMismatch(
            TypeMismatchException error, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        if (error instanceof MethodArgumentTypeMismatchException parameterError) {
            Class<?> requiredType = parameterError.getRequiredType();
            String detail = "Invalid parameter: " + parameterError.getName();
            if (requiredType != null && (requiredType.isPrimitive()
                    || requiredType == String.class || requiredType == UUID.class
                    || requiredType == Integer.class || requiredType == Long.class
                    || requiredType == Double.class || requiredType == Boolean.class)) {
                detail += " (expected " + requiredType.getSimpleName() + ")";
            }
            return badRequest(detail);
        }
        return badRequest("Invalid parameter value");
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException error, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        if (error.isForReturnValue()) {
            log.error("MVC return value validation failed", error);
            return serverError(status, headers);
        }
        List<String> details = error.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream().map(issue -> {
                    String name = result.getMethodParameter().getParameterName();
                    return (name == null ? "parameter" : name) + ": " + issue.getDefaultMessage();
                }))
                .toList();
        return ResponseEntity.status(status).headers(headers).body(new RestResponse<>(
                false, EMessage.ERROR_VALIDATION.getMessage(), null, details, null));
    }

    @Override
    protected ResponseEntity<Object> handleHttpRequestMethodNotSupported(
            HttpRequestMethodNotSupportedException error, HttpHeaders headers, HttpStatusCode status,
            WebRequest request) {
        String[] allowed = error.getSupportedMethods();
        return ResponseEntity.status(status).headers(headers).body(new RestResponse<>(
                false, "Method not allowed", null,
                allowed == null || allowed.length == 0 ? List.of() : List.of("Allowed methods: " + String.join(", ", allowed)),
                null));
    }

    @Override
    protected ResponseEntity<Object> handleHttpMediaTypeNotSupported(
            HttpMediaTypeNotSupportedException error, HttpHeaders headers, HttpStatusCode status,
            WebRequest request) {
        List<MediaType> supported = error.getSupportedMediaTypes();
        return ResponseEntity.status(status).headers(headers).body(new RestResponse<>(
                false, "Unsupported media type", null,
                supported.isEmpty() ? List.of() : List.of("Supported media types: "
                        + supported.stream().map(MediaType::toString).collect(Collectors.joining(", "))),
                null));
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception error, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        if (status.is5xxServerError()) {
            log.error("MVC request failure", error);
            return serverError(status, headers);
        }
        return ResponseEntity.status(status).headers(headers).body(new RestResponse<>(
                false, clientMessage(status), null, List.of(), null));
    }

    private static String clientMessage(HttpStatusCode status) {
        return switch (status.value()) {
            case 400 -> EMessage.BAD_REQUEST.getMessage();
            case 404 -> EMessage.RESOURCE_NOT_FOUND.getMessage();
            case 405 -> "Method not allowed";
            case 406 -> "Not acceptable";
            case 415 -> "Unsupported media type";
            default -> "Client error";
        };
    }

    private static ResponseEntity<Object> serverError(HttpStatusCode status, HttpHeaders headers) {
        return ResponseEntity.status(status).headers(headers).body(new RestResponse<>(
                false, EMessage.INTERNAL_SERVER_ERROR.getMessage(), null,
                List.of(EMessage.ERROR_GENERIC.getMessage()), null));
    }

    private ResponseEntity<Object> badRequest(String detail) {
        return ResponseEntity.badRequest().body(new RestResponse<>(
                false, EMessage.BAD_REQUEST.getMessage(), null, List.of(detail), null));
    }
}
