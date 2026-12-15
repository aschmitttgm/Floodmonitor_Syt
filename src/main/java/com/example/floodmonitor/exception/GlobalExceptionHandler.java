package com.example.floodmonitor.exception;

import com.example.floodmonitor.dto.ApiError;
import com.example.floodmonitor.model.WarningLevel;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Central error handling: converts every exception into an {@link ApiError}.
 * <p>
 * The response format (JSON or XML) follows the Accept header. The content type is
 * always set explicitly, so even a 406 response (client accepts neither JSON nor XML)
 * gets a readable JSON body. Stack traces are never sent to the client, only logged.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiError> handleApiException(ApiException ex, HttpServletRequest request) {
        return build(ex.getStatus(), ex.getMessage(), request);
    }

    /** Wrong type of a path or query parameter, e.g. invalid date, enum value or number. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> handleTypeMismatch(MethodArgumentTypeMismatchException ex,
                                                       HttpServletRequest request) {
        String name = ex.getName();
        String value = String.valueOf(ex.getValue());
        Class<?> type = ex.getRequiredType();
        String message;
        if (type == WarningLevel.class) {
            message = "Ungültige Warnstufe '" + value + "' für Parameter '" + name + "'. Erlaubt: "
                    + Arrays.toString(WarningLevel.values());
        } else if (type == Instant.class) {
            message = "Ungültiges Datumsformat '" + value + "' für Parameter '" + name
                    + "'. Erwartet wird ISO-8601, z. B. 2026-05-01T08:00:00Z";
        } else if (type == Integer.class || type == int.class) {
            message = "Parameter '" + name + "' muss eine ganze Zahl sein (war '" + value + "')";
        } else if (type == Boolean.class || type == boolean.class) {
            message = "Parameter '" + name + "' muss true oder false sein (war '" + value + "')";
        } else {
            message = "Ungültiger Wert '" + value + "' für Parameter '" + name + "'";
        }
        return build(HttpStatus.BAD_REQUEST, message, request);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiError> handleMissingParameter(MissingServletRequestParameterException ex,
                                                           HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, "Parameter '" + ex.getParameterName() + "' fehlt", request);
    }

    /** Bean Validation errors in a request body. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        String details = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + " " + e.getDefaultMessage())
                .sorted()
                .collect(Collectors.joining("; "));
        return build(HttpStatus.BAD_REQUEST, "Ungültige Eingabe: " + details, request);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleUnreadable(HttpMessageNotReadableException ex, HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, "Request-Body ist leer oder kein gültiges JSON/XML", request);
    }

    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    public ResponseEntity<ApiError> handleNotAcceptable(HttpMediaTypeNotAcceptableException ex,
                                                        HttpServletRequest request) {
        return build(HttpStatus.NOT_ACCEPTABLE, "Format '" + request.getHeader(HttpHeaders.ACCEPT)
                + "' wird nicht unterstützt. Möglich sind application/json und application/xml", request);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiError> handleUnsupportedMediaType(HttpMediaTypeNotSupportedException ex,
                                                               HttpServletRequest request) {
        return build(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Content-Type '" + ex.getContentType()
                + "' wird nicht unterstützt. Möglich sind application/json und application/xml", request);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiError> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex,
                                                             HttpServletRequest request) {
        return build(HttpStatus.METHOD_NOT_ALLOWED, "HTTP-Methode " + ex.getMethod()
                + " ist für diese Ressource nicht erlaubt", request);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiError> handleNoResource(NoResourceFoundException ex, HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, "Ressource " + request.getRequestURI() + " existiert nicht", request);
    }

    /** Fallback for unexpected errors: log the stack trace, but never send it to the client. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleUnexpected(Exception ex, HttpServletRequest request) {
        log.error("Unexpected error on {} {}", request.getMethod(), request.getRequestURI(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Interner Serverfehler", request);
    }

    private ResponseEntity<ApiError> build(HttpStatus status, String message, HttpServletRequest request) {
        ApiError body = new ApiError(Instant.now().truncatedTo(ChronoUnit.SECONDS), status.value(),
                status.getReasonPhrase(), message, request.getRequestURI());
        return ResponseEntity.status(status).contentType(chooseErrorFormat(request)).body(body);
    }

    /**
     * Picks XML if the client prefers XML, otherwise JSON (also for unsupported formats).
     */
    static MediaType chooseErrorFormat(HttpServletRequest request) {
        String accept = request.getHeader(HttpHeaders.ACCEPT);
        if (accept == null || accept.isBlank()) {
            return MediaType.APPLICATION_JSON;
        }
        List<MediaType> types;
        try {
            types = MediaType.parseMediaTypes(accept);
        } catch (RuntimeException e) {
            return MediaType.APPLICATION_JSON;
        }
        List<MediaType> byQuality = types.stream()
                .sorted(Comparator.comparingDouble(MediaType::getQualityValue).reversed())
                .toList();
        for (MediaType type : byQuality) {
            if (type.getQualityValue() == 0) {
                continue;
            }
            if (type.isCompatibleWith(MediaType.APPLICATION_JSON) && !type.isWildcardSubtype()) {
                return MediaType.APPLICATION_JSON;
            }
            if (type.equalsTypeAndSubtype(MediaType.APPLICATION_XML) || type.equalsTypeAndSubtype(MediaType.TEXT_XML)) {
                return MediaType.APPLICATION_XML;
            }
            if (type.isWildcardSubtype()) {
                return MediaType.APPLICATION_JSON;
            }
        }
        return MediaType.APPLICATION_JSON;
    }
}
