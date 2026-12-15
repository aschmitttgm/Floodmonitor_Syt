package com.example.floodmonitor.service;

import com.example.floodmonitor.config.ApiProperties;
import com.example.floodmonitor.dto.MeasurementListResponse;
import com.example.floodmonitor.dto.StatisticsResponse;
import com.example.floodmonitor.exception.ApiException.BadRequestException;
import com.example.floodmonitor.exception.ApiException.NotFoundException;
import com.example.floodmonitor.model.Measurement;
import com.example.floodmonitor.model.WarningLevel;
import com.example.floodmonitor.repository.MeasurementRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Comparator;
import java.util.DoubleSummaryStatistics;
import java.util.List;

/**
 * Business logic for measurements: latest value, history with filters and statistics.
 */
@Service
public class MeasurementService {

    private final StationService stationService;
    private final MeasurementRepository measurementRepository;
    private final ApiProperties apiProperties;

    public MeasurementService(StationService stationService, MeasurementRepository measurementRepository,
                              ApiProperties apiProperties) {
        this.stationService = stationService;
        this.measurementRepository = measurementRepository;
        this.apiProperties = apiProperties;
    }

    /**
     * Returns the latest measurement of a station.
     *
     * @throws NotFoundException if the station is unknown or has no measurement yet
     */
    public Measurement getLatest(String stationId) {
        stationService.requireStation(stationId);
        return measurementRepository.findLatest(stationId)
                .orElseThrow(() -> new NotFoundException(
                        "Für Station " + stationId + " liegt noch keine Messung vor"));
    }

    /**
     * Returns historical measurements, newest first.
     *
     * @param from         start of the range (inclusive) or {@code null}
     * @param to           end of the range (inclusive) or {@code null}
     * @param limit        maximum number of results or {@code null} for the default
     * @param warningLevel optional filter
     */
    public MeasurementListResponse getHistory(String stationId, Instant from, Instant to,
                                              Integer limit, WarningLevel warningLevel) {
        stationService.requireStation(stationId);
        validateRange(from, to);
        int effectiveLimit = validateLimit(limit);

        List<Measurement> result = measurementRepository.findByStation(stationId, from, to).stream()
                .filter(m -> warningLevel == null || m.warningLevel() == warningLevel)
                .sorted(Comparator.comparing(Measurement::timestamp).reversed())
                .limit(effectiveLimit)
                .toList();
        return new MeasurementListResponse(stationId, result.size(), result);
    }

    /**
     * Calculates statistics for a station in the given range.
     */
    public StatisticsResponse getStatistics(String stationId, Instant from, Instant to) {
        stationService.requireStation(stationId);
        validateRange(from, to);
        List<Measurement> list = measurementRepository.findByStation(stationId, from, to);

        DoubleSummaryStatistics level = list.stream().mapToDouble(Measurement::waterLevel).summaryStatistics();
        DoubleSummaryStatistics flow = list.stream().mapToDouble(Measurement::flowRate).summaryStatistics();
        double rain = list.stream().mapToDouble(Measurement::rainfall).sum();
        int warnings = (int) list.stream()
                .filter(m -> m.warningLevel() == WarningLevel.WARNING || m.warningLevel() == WarningLevel.CRITICAL)
                .count();
        int critical = (int) list.stream().filter(m -> m.warningLevel() == WarningLevel.CRITICAL).count();
        boolean empty = list.isEmpty();

        return new StatisticsResponse(stationId, from, to, list.size(),
                empty ? null : level.getMin(),
                empty ? null : level.getMax(),
                empty ? null : round(level.getAverage()),
                empty ? null : round(flow.getAverage()),
                round(rain), warnings, critical);
    }

    private void validateRange(Instant from, Instant to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new BadRequestException("Ungültiger Zeitraum: 'from' (" + from + ") liegt nach 'to' (" + to + ")");
        }
    }

    private int validateLimit(Integer limit) {
        if (limit == null) {
            return apiProperties.defaultLimit();
        }
        if (limit < 1 || limit > apiProperties.maxLimit()) {
            throw new BadRequestException("Parameter 'limit' muss zwischen 1 und "
                    + apiProperties.maxLimit() + " liegen (war " + limit + ")");
        }
        return limit;
    }

    private static double round(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
