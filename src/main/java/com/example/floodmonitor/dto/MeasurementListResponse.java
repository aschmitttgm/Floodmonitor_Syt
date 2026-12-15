package com.example.floodmonitor.dto;

import com.example.floodmonitor.model.Measurement;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import tools.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import tools.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import com.fasterxml.jackson.annotation.JsonRootName;

import java.util.List;

/**
 * Historical measurements of one station, newest first.
 */
@JsonRootName("measurements")
@Schema(name = "MeasurementList")
public record MeasurementListResponse(
        @Schema(example = "ST-001") String stationId,
        int count,
        @JsonProperty("measurements")
        @JacksonXmlElementWrapper(useWrapping = false)
        @JacksonXmlProperty(localName = "measurement")
        List<Measurement> measurements) {
}
