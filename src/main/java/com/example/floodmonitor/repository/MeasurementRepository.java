package com.example.floodmonitor.repository;

import com.example.floodmonitor.config.ApiProperties;
import com.example.floodmonitor.model.Measurement;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Thread-safe in-memory storage of measurements, kept per station in chronological order.
 * <p>
 * Only the newest {@code api.history-max-size} measurements per station are kept, so
 * the memory usage stays bounded while the simulation is running.
 */
@Repository
public class MeasurementRepository {

    private final Map<String, Deque<Measurement>> measurementsByStation = new HashMap<>();
    private final int maxSizePerStation;

    public MeasurementRepository(ApiProperties apiProperties) {
        this.maxSizePerStation = apiProperties.historyMaxSize();
    }

    /**
     * Appends a measurement. Measurements must be added in chronological order.
     */
    public synchronized void add(Measurement measurement) {
        Deque<Measurement> list = measurementsByStation
                .computeIfAbsent(measurement.stationId(), id -> new ArrayDeque<>());
        list.addLast(measurement);
        while (list.size() > maxSizePerStation) {
            list.removeFirst();
        }
    }

    public synchronized Optional<Measurement> findLatest(String stationId) {
        Deque<Measurement> list = measurementsByStation.get(stationId);
        return list == null ? Optional.empty() : Optional.ofNullable(list.peekLast());
    }

    /**
     * Returns all measurements of a station within the inclusive range, oldest first.
     * {@code null} bounds mean "unbounded".
     */
    public synchronized List<Measurement> findByStation(String stationId, Instant from, Instant to) {
        Deque<Measurement> list = measurementsByStation.get(stationId);
        if (list == null) {
            return List.of();
        }
        List<Measurement> result = new ArrayList<>();
        for (Measurement m : list) {
            if ((from == null || !m.timestamp().isBefore(from)) && (to == null || !m.timestamp().isAfter(to))) {
                result.add(m);
            }
        }
        return result;
    }

    public synchronized void deleteByStation(String stationId) {
        measurementsByStation.remove(stationId);
    }

    public synchronized void clear() {
        measurementsByStation.clear();
    }
}
