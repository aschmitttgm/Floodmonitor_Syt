package com.example.floodmonitor.repository;

import com.example.floodmonitor.model.Location;
import com.example.floodmonitor.model.Station;
import com.example.floodmonitor.model.StationStatus;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Thread-safe in-memory storage of all stations.
 * <p>
 * On startup the repository contains five example stations along Danube, Salzach and Mur.
 * A database is not required for this exercise; the repository hides the storage
 * from the services, so it could be replaced by JPA later.
 */
@Repository
public class StationRepository {

    private final Map<String, Station> stations = new LinkedHashMap<>();

    public StationRepository() {
        resetToDefaults();
    }

    /**
     * Restores the default example stations (also used by the tests).
     */
    public synchronized void resetToDefaults() {
        stations.clear();
        save(new Station("ST-001", "Wien Reichsbrücke", "Donau", new Location(48.2266, 16.4105),
                280, 380, 480, 1900, true, StationStatus.ONLINE));
        save(new Station("ST-002", "Linz", "Donau", new Location(48.3069, 14.2858),
                320, 430, 540, 1500, true, StationStatus.ONLINE));
        save(new Station("ST-003", "Krems", "Donau", new Location(48.4098, 15.6031),
                300, 400, 500, 1700, true, StationStatus.ONLINE));
        save(new Station("ST-004", "Salzburg", "Salzach", new Location(47.8095, 13.0550),
                200, 300, 380, 180, true, StationStatus.ONLINE));
        save(new Station("ST-005", "Graz", "Mur", new Location(47.0707, 15.4395),
                150, 240, 310, 120, false, StationStatus.OFFLINE));
    }

    public synchronized List<Station> findAll() {
        return new ArrayList<>(stations.values());
    }

    public synchronized Optional<Station> findById(String id) {
        return Optional.ofNullable(stations.get(id));
    }

    public synchronized boolean existsById(String id) {
        return stations.containsKey(id);
    }

    public synchronized Station save(Station station) {
        stations.put(station.getId(), station);
        return station;
    }

    public synchronized void deleteById(String id) {
        stations.remove(id);
    }
}
