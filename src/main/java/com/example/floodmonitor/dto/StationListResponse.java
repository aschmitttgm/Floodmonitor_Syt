package com.example.floodmonitor.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import tools.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import tools.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import com.fasterxml.jackson.annotation.JsonRootName;

import java.util.List;

/**
 * List of stations. The wrapper gives the XML document a clean structure:
 * {@code <stations><count>..</count><station>..</station>...</stations>}.
 */
@JsonRootName("stations")
@Schema(name = "StationList")
public record StationListResponse(
        int count,
        @JsonProperty("stations")
        @JacksonXmlElementWrapper(useWrapping = false)
        @JacksonXmlProperty(localName = "station")
        List<StationResponse> stations) {

    public static StationListResponse of(List<StationResponse> stations) {
        return new StationListResponse(stations.size(), stations);
    }
}
