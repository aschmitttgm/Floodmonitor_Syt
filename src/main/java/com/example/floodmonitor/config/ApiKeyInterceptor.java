package com.example.floodmonitor.config;

import com.example.floodmonitor.exception.ApiException.ForbiddenException;
import com.example.floodmonitor.exception.ApiException.UnauthorizedException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Set;

/**
 * Simple API key protection for write operations.
 * <p>
 * Read requests (GET, HEAD, OPTIONS) are public. POST, PUT, PATCH and DELETE require
 * the header {@code X-API-Key}: missing → 401, wrong → 403. Exceptions thrown here are
 * handled by the {@link com.example.floodmonitor.exception.GlobalExceptionHandler}.
 */
@Component
public class ApiKeyInterceptor implements HandlerInterceptor {

    public static final String HEADER = "X-API-Key";
    private static final Set<String> READ_METHODS = Set.of("GET", "HEAD", "OPTIONS");

    private final byte[] expectedKey;

    public ApiKeyInterceptor(ApiProperties properties) {
        String key = properties.key() == null ? "" : properties.key();
        this.expectedKey = key.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (READ_METHODS.contains(request.getMethod())) {
            return true;
        }
        String provided = request.getHeader(HEADER);
        if (provided == null || provided.isBlank()) {
            throw new UnauthorizedException("Für schreibende Zugriffe ist der Header " + HEADER + " erforderlich");
        }
        // Constant-time comparison prevents timing attacks on the key
        if (expectedKey.length == 0
                || !MessageDigest.isEqual(expectedKey, provided.getBytes(StandardCharsets.UTF_8))) {
            throw new ForbiddenException("API-Key ist ungültig");
        }
        return true;
    }
}
