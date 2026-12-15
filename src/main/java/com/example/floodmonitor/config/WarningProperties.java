package com.example.floodmonitor.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/**
 * Rules for the warning level calculation ({@code warning.*}).
 *
 * @param maxMeasurementAge age after which the latest measurement no longer counts as current
 * @param rainThreshold     rainfall in mm/h from which the optional trend rule applies
 * @param riseThreshold     rise in cm since the previous measurement for the trend rule
 * @param trendFactor       fraction of the warning level that must already be reached for the trend rule
 */
@ConfigurationProperties(prefix = "warning")
public record WarningProperties(
        @DefaultValue("PT5M") Duration maxMeasurementAge,
        @DefaultValue("30") double rainThreshold,
        @DefaultValue("10") double riseThreshold,
        @DefaultValue("0.9") double trendFactor) {
}
