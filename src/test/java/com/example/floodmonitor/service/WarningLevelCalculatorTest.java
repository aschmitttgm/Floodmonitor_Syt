package com.example.floodmonitor.service;

import com.example.floodmonitor.config.WarningProperties;
import com.example.floodmonitor.model.Location;
import com.example.floodmonitor.model.Measurement;
import com.example.floodmonitor.model.Station;
import com.example.floodmonitor.model.StationStatus;
import com.example.floodmonitor.model.WarningLevel;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests of the warning level rules (no Spring context, fully deterministic).
 */
class WarningLevelCalculatorTest {

    private final WarningLevelCalculator calculator =
            new WarningLevelCalculator(new WarningProperties(Duration.ofMinutes(5), 30, 10, 0.9));

    /** normal 280 cm, warning 380 cm, critical 480 cm */
    private final Station station = new Station("ST-001", "Test", "Donau", new Location(48, 16),
            280, 380, 480, 1900, true, StationStatus.ONLINE);

    @Test
    void belowWarningLevelIsNormal() {
        assertThat(calculator.calculate(station, 379.9, null, 0)).isEqualTo(WarningLevel.NORMAL);
    }

    @Test
    void fromWarningLevelIsWarning() {
        assertThat(calculator.calculate(station, 380, null, 0)).isEqualTo(WarningLevel.WARNING);
        assertThat(calculator.calculate(station, 479.9, null, 0)).isEqualTo(WarningLevel.WARNING);
    }

    @Test
    void fromCriticalLevelIsCritical() {
        assertThat(calculator.calculate(station, 480, null, 0)).isEqualTo(WarningLevel.CRITICAL);
        assertThat(calculator.calculate(station, 900, 100.0, 50)).isEqualTo(WarningLevel.CRITICAL);
    }

    @Test
    void invalidValuesAreUnknown() {
        assertThat(calculator.calculate(station, -1, null, 0)).isEqualTo(WarningLevel.UNKNOWN);
        assertThat(calculator.calculate(station, Double.NaN, null, 0)).isEqualTo(WarningLevel.UNKNOWN);
    }

    @Test
    void heavyRainWithFastRiseNearWarningLevelIsWarning() {
        // 345 cm >= 0.9 * 380 = 342, rise 15 cm >= 10 cm, rain 35 mm/h >= 30 mm/h
        assertThat(calculator.calculate(station, 345, 330.0, 35)).isEqualTo(WarningLevel.WARNING);
        // same values without heavy rain stay NORMAL
        assertThat(calculator.calculate(station, 345, 330.0, 5)).isEqualTo(WarningLevel.NORMAL);
        // heavy rain but slow rise stays NORMAL
        assertThat(calculator.calculate(station, 345, 340.0, 35)).isEqualTo(WarningLevel.NORMAL);
    }

    @Test
    void missingOrOutdatedMeasurementIsUnknown() {
        Instant now = Instant.parse("2026-05-01T10:00:00Z");
        assertThat(calculator.currentLevel(station, null, now)).isEqualTo(WarningLevel.UNKNOWN);

        Measurement old = measurement(now.minus(Duration.ofMinutes(6)), WarningLevel.CRITICAL);
        assertThat(calculator.currentLevel(station, old, now)).isEqualTo(WarningLevel.UNKNOWN);

        Measurement fresh = measurement(now.minus(Duration.ofMinutes(1)), WarningLevel.CRITICAL);
        assertThat(calculator.currentLevel(station, fresh, now)).isEqualTo(WarningLevel.CRITICAL);
    }

    @Test
    void inactiveStationIsUnknown() {
        Instant now = Instant.parse("2026-05-01T10:00:00Z");
        station.setActive(false);
        assertThat(calculator.currentLevel(station, measurement(now, WarningLevel.NORMAL), now))
                .isEqualTo(WarningLevel.UNKNOWN);
    }

    private Measurement measurement(Instant timestamp, WarningLevel level) {
        return new Measurement("ST-001", timestamp, 300, 2000, 0, 10, 90, StationStatus.ONLINE, level);
    }
}
