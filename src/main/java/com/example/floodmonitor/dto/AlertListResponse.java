package com.example.floodmonitor.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import tools.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import tools.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import com.fasterxml.jackson.annotation.JsonRootName;

import java.util.List;

/**
 * List of current alerts, CRITICAL first.
 */
@JsonRootName("alerts")
@Schema(name = "AlertList")
public record AlertListResponse(
        int count,
        @JsonProperty("alerts")
        @JacksonXmlElementWrapper(useWrapping = false)
        @JacksonXmlProperty(localName = "alert")
        List<AlertResponse> alerts) {
}
