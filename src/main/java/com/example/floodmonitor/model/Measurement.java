package com.example.floodmonitor.model;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import com.fasterxml.jackson.annotation.JsonRootName;

import java.time.Instant;

/**
 * A single, immutable measurement of a station.
 * <p>
 * The same object is serialized to JSON and XML, so both formats always contain
 * exactly the same information.
 *
 * @param stationId    id of the station that produced the measurement
 * @param timestamp    point in time of the measurement (UTC, ISO-8601)
 * @param waterLevel   water level in cm
 * @param flowRate     flow rate in m³/s
 * @param rainfall     rainfall of the last hour in mm/h
 * @param temperature  air temperature in °C
 * @param batteryLevel battery level in percent (0-100)
 * @param status       technical state of the station at measurement time
 * @param warningLevel warning level calculated by the server
 */
@JsonRootName("measurement")
@JsonPropertyOrder({"stationId", "timestamp", "waterLevel", "flowRate", "rainfall",
        "temperature", "batteryLevel", "status", "warningLevel"})
@Schema(name = "Measurement", description = "Ein Messwert einer Station")
public record Measurement(
        @Schema(example = "ST-001") String stationId,
        @Schema(description = "Zeitpunkt (ISO-8601, UTC)", example = "2026-05-01T10:15:00Z") Instant timestamp,
        @Schema(description = "Wasserstand in cm", example = "318.4") double waterLevel,
        @Schema(description = "Durchflussmenge in m³/s", example = "742.6") double flowRate,
        @Schema(description = "Niederschlag der letzten Stunde in mm/h", example = "12.7") double rainfall,
        @Schema(description = "Lufttemperatur in °C", example = "14.3") double temperature,
        @Schema(description = "Akkustand in %", example = "87", minimum = "0", maximum = "100") int batteryLevel,
        StationStatus status,
        @Schema(description = "Serverseitig berechnete Warnstufe") WarningLevel warningLevel) {
}
