package com.example.floodmonitor.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Settings of the REST API ({@code api.*}).
 *
 * @param defaultLimit   number of measurements returned when no {@code limit} is given
 * @param maxLimit       largest allowed {@code limit}
 * @param historyMaxSize maximum number of stored measurements per station
 * @param key            API key required for write operations (POST/DELETE)
 */
@ConfigurationProperties(prefix = "api")
public record ApiProperties(
        @DefaultValue("100") int defaultLimit,
        @DefaultValue("1000") int maxLimit,
        @DefaultValue("10000") int historyMaxSize,
        String key) {
}
