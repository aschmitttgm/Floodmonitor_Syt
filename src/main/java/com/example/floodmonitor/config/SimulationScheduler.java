package com.example.floodmonitor.config;

import com.example.floodmonitor.service.SimulationService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * Triggers the simulation periodically. The whole bean is only created when
 * {@code simulation.enabled=true}, so tests can switch the simulation off
 * and work with fixed, non-random measurements.
 */
@Configuration
@EnableScheduling
@ConditionalOnProperty(prefix = "simulation", name = "enabled", havingValue = "true", matchIfMissing = true)
public class SimulationScheduler {

    private final SimulationService simulationService;
    private final SimulationProperties properties;

    public SimulationScheduler(SimulationService simulationService, SimulationProperties properties) {
        this.simulationService = simulationService;
        this.properties = properties;
    }

    /** Creates the start history once the application is ready. */
    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        if (properties.historyEnabled()) {
            simulationService.seedHistory();
        }
    }

    /** One simulation tick every {@code simulation.interval} milliseconds. */
    @Scheduled(fixedDelayString = "${simulation.interval:10000}", initialDelayString = "${simulation.interval:10000}")
    public void tick() {
        simulationService.simulateTick();
    }
}
