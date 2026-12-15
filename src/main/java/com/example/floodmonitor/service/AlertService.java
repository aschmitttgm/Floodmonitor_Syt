package com.example.floodmonitor.service;

import com.example.floodmonitor.dto.AlertListResponse;
import com.example.floodmonitor.dto.AlertResponse;
import com.example.floodmonitor.exception.ApiException.BadRequestException;
import com.example.floodmonitor.model.Measurement;
import com.example.floodmonitor.model.Station;
import com.example.floodmonitor.model.WarningLevel;
import com.example.floodmonitor.repository.MeasurementRepository;
import com.example.floodmonitor.repository.StationRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Creates the list of current alerts. A station has an alert if its current
 * (not outdated) measurement has the warning level WARNING or CRITICAL.
 */
@Service
public class AlertService {

    private final StationRepository stationRepository;
    private final MeasurementRepository measurementRepository;
    private final WarningLevelCalculator calculator;
    private final Clock clock;

    public AlertService(StationRepository stationRepository, MeasurementRepository measurementRepository,
                        WarningLevelCalculator calculator, Clock clock) {
        this.stationRepository = stationRepository;
        this.measurementRepository = measurementRepository;
        this.calculator = calculator;
        this.clock = clock;
    }

    /**
     * Returns current alerts, optionally filtered.
     *
     * @param warningLevel only WARNING or CRITICAL are allowed as filter
     * @param river        optional river name (case-insensitive)
     */
    public AlertListResponse getCurrentAlerts(WarningLevel warningLevel, String river) {
        if (warningLevel != null && warningLevel != WarningLevel.WARNING && warningLevel != WarningLevel.CRITICAL) {
            throw new BadRequestException("Warnungen gibt es nur mit warningLevel WARNING oder CRITICAL");
        }
        Instant now = clock.instant();
        List<AlertResponse> alerts = new ArrayList<>();
        for (Station station : stationRepository.findAll()) {
            if (river != null && !river.isBlank() && !station.getRiver().equalsIgnoreCase(river.trim())) {
                continue;
            }
            Measurement latest = measurementRepository.findLatest(station.getId()).orElse(null);
            WarningLevel level = calculator.currentLevel(station, latest, now);
            boolean isAlert = level == WarningLevel.WARNING || level == WarningLevel.CRITICAL;
            if (isAlert && (warningLevel == null || warningLevel == level)) {
                alerts.add(toAlert(station, latest, level));
            }
        }
        // CRITICAL before WARNING, then by station id
        alerts.sort(Comparator.comparing((AlertResponse a) -> a.warningLevel() != WarningLevel.CRITICAL)
                .thenComparing(AlertResponse::stationId));
        return new AlertListResponse(alerts.size(), alerts);
    }

    private AlertResponse toAlert(Station station, Measurement m, WarningLevel level) {
        String message = level == WarningLevel.CRITICAL
                ? String.format(Locale.ROOT, "Wasserstand %.1f cm hat den kritischen Wert %.1f cm erreicht",
                        m.waterLevel(), station.getCriticalWaterLevel())
                : String.format(Locale.ROOT, "Wasserstand %.1f cm, Warnwert liegt bei %.1f cm",
                        m.waterLevel(), station.getWarningWaterLevel());
        return new AlertResponse(station.getId(), station.getName(), station.getRiver(), level,
                m.waterLevel(), station.getWarningWaterLevel(), station.getCriticalWaterLevel(),
                m.timestamp(), message);
    }
}
