package com.example.floodmonitor.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import com.fasterxml.jackson.annotation.JsonRootName;

import java.time.Instant;

/**
 * Simple statistics over the measurements of a station in a time range.
 * Min/max/average values are {@code null} if there is no measurement in the range.
 */
@JsonRootName("statistics")
@JsonPropertyOrder({"stationId", "from", "to", "measurementCount", "minWaterLevel", "maxWaterLevel",
        "avgWaterLevel", "avgFlowRate", "totalRainfall", "warningCount", "criticalCount"})
@Schema(name = "Statistics", description = "Statistik über einen Zeitraum")
public record StatisticsResponse(
        @Schema(example = "ST-001") String stationId,
        @Schema(description = "Beginn des Zeitraums (null = ab der ersten Messung)") Instant from,
        @Schema(description = "Ende des Zeitraums (null = bis jetzt)") Instant to,
        @Schema(description = "Anzahl der Messungen", example = "72") int measurementCount,
        @Schema(description = "Niedrigster Wasserstand in cm", example = "271.4") Double minWaterLevel,
        @Schema(description = "Höchster Wasserstand in cm", example = "402.9") Double maxWaterLevel,
        @Schema(description = "Durchschnittlicher Wasserstand in cm", example = "312.8") Double avgWaterLevel,
        @Schema(description = "Durchschnittliche Durchflussmenge in m³/s", example = "2110.5") Double avgFlowRate,
        @Schema(description = "Summe der gemessenen Niederschlagswerte in mm/h", example = "184.2") double totalRainfall,
        @Schema(description = "Anzahl der Messungen mit Warnstufe WARNING oder CRITICAL", example = "6") int warningCount,
        @Schema(description = "Anzahl der Messungen mit Warnstufe CRITICAL", example = "1") int criticalCount) {
}
