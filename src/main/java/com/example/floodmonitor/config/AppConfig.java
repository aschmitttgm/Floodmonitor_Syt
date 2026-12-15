package com.example.floodmonitor.config;

import com.example.floodmonitor.service.MeasurementSimulator;
import com.example.floodmonitor.service.WarningLevelCalculator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.util.Random;

/**
 * General beans: clock and simulator.
 */
@Configuration
public class AppConfig {

    /** UTC clock; injected so that time-dependent logic stays testable. */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    /** Simulator with an optional fixed seed for reproducible values. */
    @Bean
    public MeasurementSimulator measurementSimulator(SimulationProperties properties,
                                                     WarningLevelCalculator calculator) {
        Random random = properties.seed() == null ? new Random() : new Random(properties.seed());
        return new MeasurementSimulator(random, properties, calculator);
    }
}
