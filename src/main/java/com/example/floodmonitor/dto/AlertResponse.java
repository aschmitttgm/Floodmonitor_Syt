package com.example.floodmonitor.dto;

import com.example.floodmonitor.model.WarningLevel;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import com.fasterxml.jackson.annotation.JsonRootName;

import java.time.Instant;

/**
 * Current warning of a station (only WARNING or CRITICAL).
 */
@JsonRootName("alert")
@JsonPropertyOrder({"stationId", "stationName", "river", "warningLevel", "waterLevel",
        "warningWaterLevel", "criticalWaterLevel", "timestamp", "message"})
@Schema(name = "Alert", description = "Aktuelle Hochwasserwarnung einer Station")
public record AlertResponse(
        @Schema(example = "ST-003") String stationId,
        @Schema(example = "Krems") String stationName,
        @Schema(example = "Donau") String river,
        WarningLevel warningLevel,
        @Schema(example = "512.3") double waterLevel,
        @Schema(example = "400") double warningWaterLevel,
        @Schema(example = "500") double criticalWaterLevel,
        Instant timestamp,
        @Schema(example = "Wasserstand 512.3 cm hat den kritischen Wert 500.0 cm erreicht") String message) {
}
