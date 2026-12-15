package com.example.floodmonitor.controller;

import com.example.floodmonitor.dto.AlertListResponse;
import com.example.floodmonitor.dto.ApiError;
import com.example.floodmonitor.model.WarningLevel;
import com.example.floodmonitor.service.AlertService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * HTTP endpoint for current flood alerts.
 */
@RestController
@RequestMapping(value = "/api/v1/alerts",
        produces = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
@Tag(name = "Warnungen", description = "Aktuelle Hochwasserwarnungen")
public class AlertController {

    private final AlertService alertService;

    public AlertController(AlertService alertService) {
        this.alertService = alertService;
    }

    @GetMapping
    @Operation(summary = "Aktuelle Warnungen abrufen",
            description = "Alle Stationen, deren aktuelle Messung WARNING oder CRITICAL ist (CRITICAL zuerst).")
    @ApiResponse(responseCode = "200", description = "Liste der Warnungen (kann leer sein)")
    @ApiResponse(responseCode = "400", description = "Ungültige Warnstufe", content = {
            @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiError.class)),
            @Content(mediaType = MediaType.APPLICATION_XML_VALUE, schema = @Schema(implementation = ApiError.class))})
    public AlertListResponse getAlerts(
            @Parameter(description = "WARNING oder CRITICAL") @RequestParam(required = false) WarningLevel warningLevel,
            @Parameter(description = "Name des Flusses", example = "Donau") @RequestParam(required = false) String river) {
        return alertService.getCurrentAlerts(warningLevel, river);
    }
}
