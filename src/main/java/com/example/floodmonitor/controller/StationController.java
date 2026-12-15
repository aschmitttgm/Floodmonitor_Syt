package com.example.floodmonitor.controller;

import com.example.floodmonitor.dto.ApiError;
import com.example.floodmonitor.dto.StationCreateRequest;
import com.example.floodmonitor.dto.StationListResponse;
import com.example.floodmonitor.dto.StationResponse;
import com.example.floodmonitor.model.WarningLevel;
import com.example.floodmonitor.service.StationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

/**
 * HTTP endpoints for stations. Contains no business logic – everything is
 * delegated to {@link StationService}.
 */
@RestController
@RequestMapping(value = "/api/v1/stations",
        produces = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
@Tag(name = "Stationen", description = "Messstationen abrufen und verwalten")
public class StationController {

    private final StationService stationService;

    public StationController(StationService stationService) {
        this.stationService = stationService;
    }

    @GetMapping
    @Operation(summary = "Alle Messstationen abrufen", description = "Optional gefiltert nach Fluss, Aktivität und aktueller Warnstufe.")
    @ApiResponse(responseCode = "200", description = "Liste der Stationen")
    @ApiResponse(responseCode = "400", description = "Ungültiger Filterwert", content = {
            @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiError.class)),
            @Content(mediaType = MediaType.APPLICATION_XML_VALUE, schema = @Schema(implementation = ApiError.class))})
    @ApiResponse(responseCode = "406", description = "Format nicht unterstützt", content = @Content(
            mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiError.class)))
    public StationListResponse getStations(
            @Parameter(description = "Name des Flusses (Groß-/Kleinschreibung egal)", example = "Donau")
            @RequestParam(required = false) String river,
            @Parameter(description = "Nur aktive (true) bzw. inaktive (false) Stationen")
            @RequestParam(required = false) Boolean isActive,
            @Parameter(description = "Aktuelle Warnstufe der Station")
            @RequestParam(required = false) WarningLevel warningLevel) {
        return StationListResponse.of(stationService.findStations(river, isActive, warningLevel));
    }

    @GetMapping("/{stationId}")
    @Operation(summary = "Einzelne Station abrufen")
    @ApiResponse(responseCode = "200", description = "Station gefunden")
    @ApiResponse(responseCode = "404", description = "Station nicht gefunden", content = {
            @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiError.class)),
            @Content(mediaType = MediaType.APPLICATION_XML_VALUE, schema = @Schema(implementation = ApiError.class))})
    public StationResponse getStation(
            @Parameter(description = "Stations-ID", example = "ST-001") @PathVariable String stationId) {
        return stationService.getStation(stationId);
    }

    @PostMapping(consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
    @Operation(summary = "Neue Station anlegen", description = "Erfordert den Header X-API-Key.",
            security = @SecurityRequirement(name = "ApiKeyAuth"))
    @ApiResponse(responseCode = "201", description = "Station angelegt, Location-Header zeigt auf die neue Ressource")
    @ApiResponse(responseCode = "400", description = "Ungültiger Request-Body", content = @Content(
            mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "401", description = "API-Key fehlt", content = @Content(
            mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "403", description = "API-Key falsch", content = @Content(
            mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = "Stations-ID existiert bereits", content = @Content(
            mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "415", description = "Content-Type nicht unterstützt", content = @Content(
            mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiError.class)))
    public ResponseEntity<StationResponse> createStation(@Valid @RequestBody StationCreateRequest request) {
        StationResponse created = stationService.createStation(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @DeleteMapping("/{stationId}")
    @Operation(summary = "Station löschen", description = "Löscht die Station und alle Messungen. Erfordert X-API-Key.",
            security = @SecurityRequirement(name = "ApiKeyAuth"))
    @ApiResponse(responseCode = "204", description = "Station gelöscht")
    @ApiResponse(responseCode = "401", description = "API-Key fehlt", content = @Content(
            mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "403", description = "API-Key falsch", content = @Content(
            mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "Station nicht gefunden", content = @Content(
            mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiError.class)))
    public ResponseEntity<Void> deleteStation(@PathVariable String stationId) {
        stationService.deleteStation(stationId);
        return ResponseEntity.noContent().build();
    }
}
