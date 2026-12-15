package com.example.floodmonitor.dto;

import com.example.floodmonitor.model.Location;
import com.example.floodmonitor.model.Station;
import com.example.floodmonitor.model.StationStatus;
import com.example.floodmonitor.model.WarningLevel;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import com.fasterxml.jackson.annotation.JsonRootName;

/**
 * Station as returned by the API, including the current (calculated) warning level.
 */
@JsonRootName("station")
@JsonPropertyOrder({"id", "name", "river", "location", "normalWaterLevel", "warningWaterLevel",
        "criticalWaterLevel", "normalFlowRate", "isActive", "status", "currentWarningLevel"})
@Schema(name = "Station", description = "Messstation inkl. aktueller Warnstufe")
public record StationResponse(
        @Schema(example = "ST-001") String id,
        @Schema(example = "Wien Reichsbrücke") String name,
        @Schema(example = "Donau") String river,
        Location location,
        @Schema(description = "Normaler Wasserstand in cm", example = "280") double normalWaterLevel,
        @Schema(description = "Warnwert in cm", example = "380") double warningWaterLevel,
        @Schema(description = "Kritischer Wert in cm", example = "480") double criticalWaterLevel,
        @Schema(description = "Durchfluss beim normalen Wasserstand in m³/s", example = "1900") double normalFlowRate,
        @JsonProperty("isActive") @Schema(example = "true") boolean isActive,
        StationStatus status,
        @Schema(description = "Warnstufe der aktuellsten Messung (UNKNOWN, wenn keine aktuelle Messung)")
        WarningLevel currentWarningLevel) {

    public static StationResponse of(Station s, WarningLevel currentWarningLevel) {
        return new StationResponse(s.getId(), s.getName(), s.getRiver(), s.getLocation(),
                s.getNormalWaterLevel(), s.getWarningWaterLevel(), s.getCriticalWaterLevel(),
                s.getNormalFlowRate(), s.isActive(), s.getStatus(), currentWarningLevel);
    }
}
