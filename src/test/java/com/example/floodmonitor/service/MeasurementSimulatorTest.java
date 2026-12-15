package com.example.floodmonitor.service;

import com.example.floodmonitor.config.SimulationProperties;
import com.example.floodmonitor.config.WarningProperties;
import com.example.floodmonitor.model.Location;
import com.example.floodmonitor.model.Measurement;
import com.example.floodmonitor.model.Station;
import com.example.floodmonitor.model.StationStatus;
import com.example.floodmonitor.model.WarningLevel;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/**
 * Tests of the simulation rules. A fixed random seed makes every run identical,
 * so the tests can never fail by chance.
 */
class MeasurementSimulatorTest {

    private static final long SEED = 42L;
    private static final Instant T0 = Instant.parse("2026-05-01T08:00:00Z");

    private final SimulationProperties properties =
            new SimulationProperties(true, 10000, SEED, true, 6, 5, 0.04, 30, 10);
    private final WarningLevelCalculator calculator =
            new WarningLevelCalculator(new WarningProperties(Duration.ofMinutes(5), 30, 10, 0.9));

    private Station station() {
        return new Station("ST-001", "Test", "Donau", new Location(48, 16),
                280, 380, 480, 1900, true, StationStatus.ONLINE);
    }

    private MeasurementSimulator simulator() {
        return new MeasurementSimulator(new Random(SEED), properties, calculator);
    }

    @Test
    void valuesStayPlausibleOverManySteps() {
        MeasurementSimulator simulator = simulator();
        Station station = station();
        Measurement previous = null;
        for (int i = 0; i < 5000; i++) {
            Measurement m = simulator.next(station, previous, T0.plusSeconds(10L * i)).orElseThrow();
            assertThat(m.waterLevel()).isGreaterThanOrEqualTo(0);
            assertThat(m.batteryLevel()).isBetween(0, 100);
            assertThat(m.rainfall()).isBetween(0.0, 80.0);
            // temperature must not drift away over time
            assertThat(m.temperature()).isBetween(0.0, 24.0);
            assertThat(m.warningLevel())
                    .isEqualTo(calculator.calculate(station, m.waterLevel(),
                            previous == null ? null : previous.waterLevel(), m.rainfall()));
            if (previous != null) {
                // the level never jumps randomly: max. change per step (+ rounding)
                assertThat(Math.abs(m.waterLevel() - previous.waterLevel()))
                        .isLessThanOrEqualTo(properties.maxLevelChange() + 0.1);
            }
            station.setStatus(m.status());
            previous = m;
        }
    }

    @Test
    void heavyRainRaisesTheWaterLevel() {
        Station station = station();
        Measurement dry = new Measurement("ST-001", T0, 300, 2000, 0, 12, 90, StationStatus.ONLINE, WarningLevel.NORMAL);
        Measurement wet = new Measurement("ST-001", T0, 300, 2000, 40, 12, 90, StationStatus.ONLINE, WarningLevel.NORMAL);

        // same seed -> same random numbers; only the rainfall differs
        double levelAfterDry = simulator().next(station, dry, T0.plusSeconds(10)).orElseThrow().waterLevel();
        double levelAfterWet = simulator().next(station, wet, T0.plusSeconds(10)).orElseThrow().waterLevel();

        assertThat(levelAfterWet).isGreaterThan(levelAfterDry + 10);
    }

    @Test
    void temperatureReturnsToBaseTemperature() {
        SimulationProperties noStorms = new SimulationProperties(true, 10000, SEED, true, 6, 5, 0.0, 30, 10);
        MeasurementSimulator simulator = new MeasurementSimulator(new Random(SEED), noStorms, calculator);
        Station station = station();
        Measurement previous = new Measurement("ST-001", T0, 280, 1900, 0, -10, 100,
                StationStatus.ONLINE, WarningLevel.NORMAL);
        for (int i = 1; i <= 200; i++) {
            previous = simulator.next(station, previous, T0.plusSeconds(10L * i)).orElseThrow();
        }
        assertThat(previous.temperature()).isCloseTo(MeasurementSimulator.START_TEMPERATURE, within(3.0));
    }

    @Test
    void higherWaterLevelMeansHigherFlowRate() {
        Station station = station();
        assertThat(MeasurementSimulator.flowRateFor(station, 280)).isCloseTo(1900, within(0.001));
        assertThat(MeasurementSimulator.flowRateFor(station, 400))
                .isGreaterThan(MeasurementSimulator.flowRateFor(station, 300));
    }

    @Test
    void lowBatterySwitchesToMaintenanceAndBatteryIsReplaced() {
        MeasurementSimulator simulator = simulator();
        Station station = station();
        Measurement low = new Measurement("ST-001", T0, 300, 2000, 0, 12, 5, StationStatus.ONLINE, WarningLevel.NORMAL);

        Measurement maintenance = simulator.next(station, low, T0.plusSeconds(10)).orElseThrow();
        assertThat(maintenance.status()).isEqualTo(StationStatus.MAINTENANCE);

        Measurement afterMaintenance = simulator.next(station, maintenance, T0.plusSeconds(20)).orElseThrow();
        assertThat(afterMaintenance.status()).isEqualTo(StationStatus.ONLINE);
        assertThat(afterMaintenance.batteryLevel()).isEqualTo(100);
    }

    @Test
    void inactiveOrOfflineStationsProduceNoMeasurement() {
        Station inactive = station();
        inactive.setActive(false);
        assertThat(simulator().next(inactive, null, T0)).isEmpty();

        Station offline = station();
        offline.setStatus(StationStatus.OFFLINE);
        assertThat(simulator().next(offline, null, T0)).isEmpty();
    }

    @Test
    void firstMeasurementStartsNearTheNormalLevel() {
        Measurement first = simulator().next(station(), null, T0).orElseThrow();
        assertThat(first.waterLevel()).isCloseTo(280, within(properties.maxLevelChange()));
        assertThat(first.batteryLevel()).isBetween(99, 100);
    }
}
