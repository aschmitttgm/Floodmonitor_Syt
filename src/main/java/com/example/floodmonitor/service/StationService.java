package com.example.floodmonitor.service;

import com.example.floodmonitor.dto.StationCreateRequest;
import com.example.floodmonitor.dto.StationResponse;
import com.example.floodmonitor.exception.ApiException.BadRequestException;
import com.example.floodmonitor.exception.ApiException.ConflictException;
import com.example.floodmonitor.exception.ApiException.NotFoundException;
import com.example.floodmonitor.model.Location;
import com.example.floodmonitor.model.Station;
import com.example.floodmonitor.model.StationStatus;
import com.example.floodmonitor.model.WarningLevel;
import com.example.floodmonitor.repository.MeasurementRepository;
import com.example.floodmonitor.repository.StationRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/**
 * Business logic for stations: filtering, lookup, creation and deletion.
 */
@Service
public class StationService {

    private final StationRepository stationRepository;
    private final MeasurementRepository measurementRepository;
    private final WarningLevelCalculator calculator;
    private final Clock clock;

    public StationService(StationRepository stationRepository, MeasurementRepository measurementRepository,
                          WarningLevelCalculator calculator, Clock clock) {
        this.stationRepository = stationRepository;
        this.measurementRepository = measurementRepository;
        this.calculator = calculator;
        this.clock = clock;
    }

    /**
     * Returns all stations matching the optional filters ({@code null} = no filter).
     */
    public List<StationResponse> findStations(String river, Boolean isActive, WarningLevel warningLevel) {
        Instant now = clock.instant();
        return stationRepository.findAll().stream()
                .filter(s -> river == null || river.isBlank() || s.getRiver().equalsIgnoreCase(river.trim()))
                .filter(s -> isActive == null || s.isActive() == isActive)
                .map(s -> toResponse(s, now))
                .filter(r -> warningLevel == null || r.currentWarningLevel() == warningLevel)
                .toList();
    }

    public StationResponse getStation(String stationId) {
        return toResponse(requireStation(stationId), clock.instant());
    }

    /**
     * Returns the station or throws a 404 error.
     */
    public Station requireStation(String stationId) {
        return stationRepository.findById(stationId)
                .orElseThrow(() -> new NotFoundException("Station " + stationId + " wurde nicht gefunden"));
    }

    /**
     * Creates a new station.
     *
     * @throws ConflictException   if the id already exists
     * @throws BadRequestException if the thresholds are not ascending
     */
    public StationResponse createStation(StationCreateRequest request) {
        if (!(request.normalWaterLevel() < request.warningWaterLevel()
                && request.warningWaterLevel() < request.criticalWaterLevel())) {
            throw new BadRequestException(
                    "Es muss gelten: normalWaterLevel < warningWaterLevel < criticalWaterLevel");
        }
        if (stationRepository.existsById(request.id())) {
            throw new ConflictException("Station " + request.id() + " existiert bereits");
        }
        boolean active = request.isActive() == null || request.isActive();
        Station station = new Station(request.id(), request.name().trim(), request.river().trim(),
                new Location(request.location().latitude(), request.location().longitude()),
                request.normalWaterLevel(), request.warningWaterLevel(), request.criticalWaterLevel(),
                request.normalFlowRate(), active, active ? StationStatus.ONLINE : StationStatus.OFFLINE);
        stationRepository.save(station);
        return toResponse(station, clock.instant());
    }

    /**
     * Deletes a station including all its measurements.
     */
    public void deleteStation(String stationId) {
        requireStation(stationId);
        stationRepository.deleteById(stationId);
        measurementRepository.deleteByStation(stationId);
    }

    private StationResponse toResponse(Station station, Instant now) {
        WarningLevel current = calculator.currentLevel(station,
                measurementRepository.findLatest(station.getId()).orElse(null), now);
        return StationResponse.of(station, current);
    }
}
