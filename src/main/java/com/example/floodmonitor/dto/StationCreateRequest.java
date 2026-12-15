package com.example.floodmonitor.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import com.fasterxml.jackson.annotation.JsonRootName;

/**
 * Request body for creating a station (JSON or XML).
 * Status and warning level are not part of the request – the server sets them.
 */
@JsonRootName("station")
@Schema(name = "StationCreateRequest", description = "Daten für eine neue Messstation")
public record StationCreateRequest(
        @NotBlank @Pattern(regexp = "ST-\\d{3}", message = "muss dem Format ST-000 entsprechen")
        @Schema(example = "ST-010") String id,
        @NotBlank @Size(max = 80) @Schema(example = "Melk") String name,
        @NotBlank @Size(max = 80) @Schema(example = "Donau") String river,
        @NotNull @Valid LocationRequest location,
        @NotNull @PositiveOrZero @Schema(example = "290") Double normalWaterLevel,
        @NotNull @Positive @Schema(example = "390") Double warningWaterLevel,
        @NotNull @Positive @Schema(example = "490") Double criticalWaterLevel,
        @NotNull @PositiveOrZero @Schema(example = "1600") Double normalFlowRate,
        @JsonProperty("isActive") @Schema(example = "true", defaultValue = "true") Boolean isActive) {

    /** Coordinates with range validation. */
    @Schema(name = "LocationRequest")
    public record LocationRequest(
            @NotNull @DecimalMin("-90") @DecimalMax("90") @Schema(example = "48.2276") Double latitude,
            @NotNull @DecimalMin("-180") @DecimalMax("180") @Schema(example = "15.3317") Double longitude) {
    }
}
