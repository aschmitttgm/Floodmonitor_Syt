package com.example.floodmonitor.service;

import com.example.floodmonitor.config.WarningProperties;
import com.example.floodmonitor.model.Measurement;
import com.example.floodmonitor.model.Station;
import com.example.floodmonitor.model.WarningLevel;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Calculates warning levels on the server. Clients can never set a warning level.
 * <p>
 * Rules (in this order):
 * <ol>
 *   <li>invalid value (negative, NaN, infinite) → UNKNOWN</li>
 *   <li>water level ≥ critical level → CRITICAL</li>
 *   <li>water level ≥ warning level → WARNING</li>
 *   <li>optional trend rule: rainfall ≥ rain threshold, rise since the previous measurement ≥
 *       rise threshold and water level ≥ trend factor × warning level → WARNING</li>
 *   <li>otherwise → NORMAL</li>
 * </ol>
 * For the current state of a station, a missing or outdated measurement results in UNKNOWN.
 */
@Component
public class WarningLevelCalculator {

    private final WarningProperties properties;

    public WarningLevelCalculator(WarningProperties properties) {
        this.properties = properties;
    }

    /**
     * Calculates the warning level of a new measurement.
     *
     * @param station          station with its thresholds
     * @param waterLevel       measured water level in cm
     * @param previousLevel    water level of the previous measurement, or {@code null}
     * @param rainfall         rainfall in mm/h
     * @return calculated warning level
     */
    public WarningLevel calculate(Station station, double waterLevel, Double previousLevel, double rainfall) {
        if (!Double.isFinite(waterLevel) || waterLevel < 0 || !Double.isFinite(rainfall) || rainfall < 0) {
            return WarningLevel.UNKNOWN;
        }
        if (waterLevel >= station.getCriticalWaterLevel()) {
            return WarningLevel.CRITICAL;
        }
        if (waterLevel >= station.getWarningWaterLevel()) {
            return WarningLevel.WARNING;
        }
        if (previousLevel != null
                && rainfall >= properties.rainThreshold()
                && waterLevel - previousLevel >= properties.riseThreshold()
                && waterLevel >= station.getWarningWaterLevel() * properties.trendFactor()) {
            return WarningLevel.WARNING;
        }
        return WarningLevel.NORMAL;
    }

    /**
     * Determines the current warning level of a station from its latest measurement.
     *
     * @param station station
     * @param latest  latest measurement, or {@code null} if there is none
     * @param now     current time
     * @return warning level of the latest measurement, or UNKNOWN if it is missing or outdated
     */
    public WarningLevel currentLevel(Station station, Measurement latest, Instant now) {
        if (!station.isActive() || latest == null) {
            return WarningLevel.UNKNOWN;
        }
        if (latest.timestamp().isBefore(now.minus(properties.maxMeasurementAge()))) {
            return WarningLevel.UNKNOWN;
        }
        return latest.warningLevel();
    }
}
