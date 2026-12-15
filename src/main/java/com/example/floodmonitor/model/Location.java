package com.example.floodmonitor.model;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Geographic position of a station (WGS84).
 *
 * @param latitude  latitude in degrees (-90 to 90)
 * @param longitude longitude in degrees (-180 to 180)
 */
@Schema(description = "Geografische Position der Station (WGS84)")
public record Location(
        @Schema(description = "Breitengrad", example = "48.2167") double latitude,
        @Schema(description = "Längengrad", example = "16.3833") double longitude) {
}
