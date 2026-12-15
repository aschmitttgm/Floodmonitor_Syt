package com.example.floodmonitor.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Settings of the measurement simulation ({@code simulation.*} in application.properties).
 *
 * @param enabled               whether measurements are generated periodically
 * @param interval              interval between two simulation ticks in milliseconds
 * @param seed                  optional seed for reproducible random values
 * @param historyEnabled        whether a history is simulated on startup
 * @param historyHours          how many hours of history are simulated on startup
 * @param historyStepMinutes    distance between two history measurements in minutes
 * @param stormProbability      probability of a heavy rain event per measurement
 * @param maxLevelChange        maximum change of the water level per measurement in cm
 * @param lowBatteryThreshold   battery level (%) below which a station switches to MAINTENANCE
 */
@ConfigurationProperties(prefix = "simulation")
public record SimulationProperties(
        @DefaultValue("true") boolean enabled,
        @DefaultValue("10000") long interval,
        Long seed,
        @DefaultValue("true") boolean historyEnabled,
        @DefaultValue("6") int historyHours,
        @DefaultValue("5") int historyStepMinutes,
        @DefaultValue("0.04") double stormProbability,
        @DefaultValue("30") double maxLevelChange,
        @DefaultValue("10") int lowBatteryThreshold) {
}
