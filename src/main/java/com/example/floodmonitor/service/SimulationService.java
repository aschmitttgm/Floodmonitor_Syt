package com.example.floodmonitor.service;

import com.example.floodmonitor.config.SimulationProperties;
import com.example.floodmonitor.model.Measurement;
import com.example.floodmonitor.model.Station;
import com.example.floodmonitor.repository.MeasurementRepository;
import com.example.floodmonitor.repository.StationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Runs the simulation: creates one new measurement per active station and stores it.
 * The periodic trigger lives in {@link com.example.floodmonitor.config.SimulationScheduler},
 * so the simulation can be disabled for tests.
 */
@Service
public class SimulationService {

    private static final Logger log = LoggerFactory.getLogger(SimulationService.class);

    private final StationRepository stationRepository;
    private final MeasurementRepository measurementRepository;
    private final MeasurementSimulator simulator;
    private final SimulationProperties properties;
    private final Clock clock;

    public SimulationService(StationRepository stationRepository, MeasurementRepository measurementRepository,
                             MeasurementSimulator simulator, SimulationProperties properties, Clock clock) {
        this.stationRepository = stationRepository;
        this.measurementRepository = measurementRepository;
        this.simulator = simulator;
        this.properties = properties;
        this.clock = clock;
    }

    /**
     * Creates one new measurement for every active station (one simulation tick).
     */
    public void simulateTick() {
        Instant now = clock.instant().truncatedTo(ChronoUnit.SECONDS);
        stationRepository.findAll().forEach(station -> simulateStation(station, now));
    }

    /**
     * Fills the repository with a history of the last hours, so the client
     * has data to display right after the start.
     */
    public void seedHistory() {
        Instant now = clock.instant().truncatedTo(ChronoUnit.SECONDS);
        Duration step = Duration.ofMinutes(properties.historyStepMinutes());
        Instant start = now.minus(Duration.ofHours(properties.historyHours()));
        for (Station station : stationRepository.findAll()) {
            for (Instant t = start; !t.isAfter(now); t = t.plus(step)) {
                simulateStation(station, t);
            }
        }
        log.info("Simulated {} hours of measurement history", properties.historyHours());
    }

    private void simulateStation(Station station, Instant timestamp) {
        Measurement previous = measurementRepository.findLatest(station.getId()).orElse(null);
        simulator.next(station, previous, timestamp).ifPresent(measurement -> {
            measurementRepository.add(measurement);
            station.setStatus(measurement.status());
        });
    }
}
