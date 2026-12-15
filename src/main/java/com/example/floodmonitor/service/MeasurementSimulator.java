package com.example.floodmonitor.service;

import com.example.floodmonitor.config.SimulationProperties;
import com.example.floodmonitor.model.Measurement;
import com.example.floodmonitor.model.Station;
import com.example.floodmonitor.model.StationStatus;
import com.example.floodmonitor.model.WarningLevel;

import java.time.Instant;
import java.util.Optional;
import java.util.random.RandomGenerator;

/**
 * Generates the next measurement of a station based on its previous measurement.
 * <p>
 * The class contains no Spring or time logic, so it can be tested deterministically
 * with a seeded random generator. See README section "Simulationsregeln".
 */
public class MeasurementSimulator {

    /** Base air temperature in °C: start value and value the temperature returns to. */
    static final double START_TEMPERATURE = 12.0;
    /** Fraction of the difference to the base temperature that is recovered per measurement. */
    static final double TEMPERATURE_REVERSION = 0.05;
    /** How much of the rain intensity remains for the next measurement. */
    static final double RAIN_DECAY = 0.85;
    /** Water level rise in cm per mm/h of rainfall and measurement. */
    static final double RAIN_TO_LEVEL = 0.6;
    /** Fraction of the difference to the normal level that drains per measurement. */
    static final double DRAIN_FACTOR = 0.06;
    /** Exponent of the simplified rating curve (flow ~ level^1.5). */
    static final double FLOW_EXPONENT = 1.5;
    /** Probability that the battery loses one percent per measurement. */
    static final double BATTERY_DRAIN_PROBABILITY = 0.3;

    private final RandomGenerator random;
    private final SimulationProperties properties;
    private final WarningLevelCalculator calculator;

    public MeasurementSimulator(RandomGenerator random, SimulationProperties properties,
                                WarningLevelCalculator calculator) {
        this.random = random;
        this.properties = properties;
        this.calculator = calculator;
    }

    /**
     * Creates the next measurement.
     *
     * @param station   station to simulate
     * @param previous  previous measurement, or {@code null} for the first measurement
     * @param timestamp timestamp of the new measurement
     * @return new measurement, or empty if the station is deactivated or offline
     */
    public Optional<Measurement> next(Station station, Measurement previous, Instant timestamp) {
        if (!station.isActive() || station.getStatus() == StationStatus.OFFLINE) {
            return Optional.empty();
        }

        double previousLevel = previous == null ? station.getNormalWaterLevel() : previous.waterLevel();
        double previousRain = previous == null ? 0 : previous.rainfall();
        double previousTemperature = previous == null ? START_TEMPERATURE : previous.temperature();
        int previousBattery = previous == null ? 100 : previous.batteryLevel();
        StationStatus previousStatus = previous == null ? station.getStatus() : previous.status();

        // 1. Rainfall: decays slowly, small noise, sometimes a heavy rain event
        double rainfall = previousRain * RAIN_DECAY + random.nextGaussian() * 0.8;
        if (random.nextDouble() < properties.stormProbability()) {
            rainfall += 15 + random.nextDouble() * 25;
        }
        rainfall = clamp(rainfall, 0, 80);

        // 2. Water level: rain raises it, otherwise it drains back to the normal level
        double rise = rainfall * RAIN_TO_LEVEL;
        double drain = (previousLevel - station.getNormalWaterLevel()) * DRAIN_FACTOR;
        double change = rise - drain + random.nextGaussian() * 1.5;
        change = clamp(change, -properties.maxLevelChange(), properties.maxLevelChange());
        double waterLevel = Math.max(0, previousLevel + change);

        // 3. Flow rate follows the water level (simplified rating curve)
        double flowRate = flowRateFor(station, waterLevel);

        // 4. Temperature changes slowly and returns to the base temperature; heavy rain cools a bit
        double temperature = previousTemperature
                + (START_TEMPERATURE - previousTemperature) * TEMPERATURE_REVERSION
                + random.nextGaussian() * 0.3
                - (rainfall > 10 ? 0.2 : 0);
        temperature = clamp(temperature, -25, 40);

        // 5. Battery and status: in MAINTENANCE the battery is replaced
        int battery;
        StationStatus status;
        if (previousStatus == StationStatus.MAINTENANCE) {
            battery = 100;
            status = StationStatus.ONLINE;
        } else {
            battery = previousBattery - (random.nextDouble() < BATTERY_DRAIN_PROBABILITY ? 1 : 0);
            battery = (int) clamp(battery, 0, 100);
            status = battery < properties.lowBatteryThreshold() ? StationStatus.MAINTENANCE : StationStatus.ONLINE;
        }

        double roundedLevel = round(waterLevel);
        WarningLevel warningLevel = calculator.calculate(station, roundedLevel,
                previous == null ? null : previousLevel, round(rainfall));

        return Optional.of(new Measurement(station.getId(), timestamp, roundedLevel, round(flowRate),
                round(rainfall), round(temperature), battery, status, warningLevel));
    }

    /**
     * Simplified rating curve: higher water level means a higher flow rate.
     */
    public static double flowRateFor(Station station, double waterLevel) {
        if (station.getNormalWaterLevel() <= 0) {
            return 0;
        }
        return station.getNormalFlowRate() * Math.pow(waterLevel / station.getNormalWaterLevel(), FLOW_EXPONENT);
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private static double round(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
