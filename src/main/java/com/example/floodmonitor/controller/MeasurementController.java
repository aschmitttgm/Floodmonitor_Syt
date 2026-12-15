package com.example.floodmonitor.controller;

import com.example.floodmonitor.dto.ApiError;
import com.example.floodmonitor.dto.MeasurementListResponse;
import com.example.floodmonitor.dto.StatisticsResponse;
import com.example.floodmonitor.model.Measurement;
import com.example.floodmonitor.model.WarningLevel;
import com.example.floodmonitor.service.MeasurementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

/**
 * HTTP endpoints for the measurements of a station.
 */
@RestController
@RequestMapping(value = "/api/v1/stations/{stationId}",
        produces = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
@Tag(name = "Messwerte", description = "Aktuelle und historische Messwerte, Statistik")
public class MeasurementController {

    private final MeasurementService measurementService;

    public MeasurementController(MeasurementService measurementService) {
        this.measurementService = measurementService;
    }

    @GetMapping("/measurements/latest")
    @Operation(summary = "Aktuellsten Messwert abrufen")
    @ApiResponse(responseCode = "200", description = "Aktuellster Messwert")
    @ApiResponse(responseCode = "404", description = "Station unbekannt oder noch keine Messung", content = {
            @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiError.class)),
            @Content(mediaType = MediaType.APPLICATION_XML_VALUE, schema = @Schema(implementation = ApiError.class))})
    public Measurement getLatest(@Parameter(example = "ST-001") @PathVariable String stationId) {
        return measurementService.getLatest(stationId);
    }

    @GetMapping("/measurements")
    @Operation(summary = "Historische Messwerte abrufen",
            description = "Neueste Messung zuerst. Zeitpunkte im ISO-8601-Format, z. B. 2026-05-01T08:00:00Z.")
    @ApiResponse(responseCode = "200", description = "Gefilterte Messwerte")
    @ApiResponse(responseCode = "400", description = "Ungültiger Zeitraum, Datumsformat, Limit oder Warnstufe", content = {
            @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiError.class)),
            @Content(mediaType = MediaType.APPLICATION_XML_VALUE, schema = @Schema(implementation = ApiError.class))})
    @ApiResponse(responseCode = "404", description = "Station nicht gefunden", content = @Content(
            mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiError.class)))
    public MeasurementListResponse getHistory(
            @Parameter(example = "ST-001") @PathVariable String stationId,
            @Parameter(description = "Beginn (inklusive), ISO-8601", example = "2026-05-01T08:00:00Z")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @Parameter(description = "Ende (inklusive), ISO-8601", example = "2026-05-01T12:00:00Z")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @Parameter(description = "Maximale Anzahl (1 bis api.max-limit, Standard api.default-limit)", example = "100")
            @RequestParam(required = false) Integer limit,
            @Parameter(description = "Nur Messungen mit dieser Warnstufe")
            @RequestParam(required = false) WarningLevel warningLevel) {
        return measurementService.getHistory(stationId, from, to, limit, warningLevel);
    }

    @GetMapping("/statistics")
    @Operation(summary = "Statistik einer Station",
            description = "Min/Max/Durchschnitt des Wasserstands, Durchschnitt Durchfluss, Niederschlagssumme, Anzahl Messungen und Warnungen.")
    @ApiResponse(responseCode = "200", description = "Statistik")
    @ApiResponse(responseCode = "400", description = "Ungültiger Zeitraum", content = @Content(
            mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "Station nicht gefunden", content = @Content(
            mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiError.class)))
    public StatisticsResponse getStatistics(
            @Parameter(example = "ST-001") @PathVariable String stationId,
            @Parameter(description = "Beginn (inklusive), ISO-8601")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @Parameter(description = "Ende (inklusive), ISO-8601")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
        return measurementService.getStatistics(stationId, from, to);
    }
}
