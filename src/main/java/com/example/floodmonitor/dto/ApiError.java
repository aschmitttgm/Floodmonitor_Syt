package com.example.floodmonitor.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import com.fasterxml.jackson.annotation.JsonRootName;

import java.time.Instant;

/**
 * Uniform error response, delivered as JSON or XML depending on the Accept header.
 */
@JsonRootName("error")
@JsonPropertyOrder({"timestamp", "status", "error", "message", "path"})
@Schema(name = "ApiError", description = "Einheitliche Fehlerantwort")
public record ApiError(
        @Schema(example = "2026-05-01T10:20:00Z") Instant timestamp,
        @Schema(example = "404") int status,
        @Schema(example = "Not Found") String error,
        @Schema(example = "Station ST-999 wurde nicht gefunden") String message,
        @Schema(example = "/api/v1/stations/ST-999") String path) {
}
