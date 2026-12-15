package com.example.floodmonitor.controller;

import com.example.floodmonitor.model.Measurement;
import com.example.floodmonitor.model.Station;
import com.example.floodmonitor.model.StationStatus;
import com.example.floodmonitor.repository.MeasurementRepository;
import com.example.floodmonitor.repository.StationRepository;
import com.example.floodmonitor.service.WarningLevelCalculator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.xpath;

/**
 * Integration tests of the REST API (MockMvc, full Spring context).
 * <p>
 * The simulation is switched off, every test writes its own fixed measurements,
 * so the results are deterministic.
 */
@SpringBootTest(properties = {"simulation.enabled=false", "api.key=test-key", "api.max-limit=1000"})
@AutoConfigureMockMvc
class FloodMonitorApiTest {

    private static final String API = "/api/v1";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private StationRepository stationRepository;
    @Autowired
    private MeasurementRepository measurementRepository;
    @Autowired
    private WarningLevelCalculator calculator;

    private Instant now;

    @BeforeEach
    void resetData() {
        stationRepository.resetToDefaults();
        measurementRepository.clear();
        now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
    }

    /** Stores a measurement for ST-001 (warning 380 cm, critical 480 cm). */
    private Measurement addMeasurement(String stationId, Instant timestamp, double waterLevel) {
        Station station = stationRepository.findById(stationId).orElseThrow();
        Measurement m = new Measurement(stationId, timestamp, waterLevel, 2000, 1.5, 12.0, 88,
                StationStatus.ONLINE, calculator.calculate(station, waterLevel, null, 1.5));
        measurementRepository.add(m);
        return m;
    }

    // ------------------------------------------------------------ stations

    @Nested
    class Stations {

        @Test
        void allStationsAsJson() throws Exception {
            mvc.perform(get(API + "/stations").accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.count").value(5))
                    .andExpect(jsonPath("$.stations[0].id").value("ST-001"))
                    .andExpect(jsonPath("$.stations[0].river").value("Donau"))
                    .andExpect(jsonPath("$.stations[0].location.latitude").value(48.2266))
                    .andExpect(jsonPath("$.stations[0].isActive").value(true));
        }

        @Test
        void allStationsAsXml() throws Exception {
            mvc.perform(get(API + "/stations").accept(MediaType.APPLICATION_XML))
                    .andExpect(status().isOk())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_XML))
                    .andExpect(content().string(startsWith("<?xml")))
                    .andExpect(xpath("/stations/count").string("5"))
                    .andExpect(xpath("count(/stations/station)").number(5.0))
                    .andExpect(xpath("/stations/station[1]/id").string("ST-001"))
                    .andExpect(xpath("/stations/station[1]/location/longitude").string("16.4105"));
        }

        @Test
        void withoutAcceptHeaderJsonIsReturned() throws Exception {
            mvc.perform(get(API + "/stations"))
                    .andExpect(status().isOk())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
        }

        @Test
        void existingStation() throws Exception {
            mvc.perform(get(API + "/stations/ST-002"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value("ST-002"))
                    .andExpect(jsonPath("$.name").value("Linz"))
                    .andExpect(jsonPath("$.warningWaterLevel").value(430.0))
                    .andExpect(jsonPath("$.currentWarningLevel").value("UNKNOWN"));
        }

        @Test
        void unknownStationReturns404() throws Exception {
            mvc.perform(get(API + "/stations/ST-999"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404))
                    .andExpect(jsonPath("$.error").value("Not Found"))
                    .andExpect(jsonPath("$.message").value("Station ST-999 wurde nicht gefunden"))
                    .andExpect(jsonPath("$.path").value("/api/v1/stations/ST-999"));
        }

        @Test
        void unknownStationErrorAsXml() throws Exception {
            mvc.perform(get(API + "/stations/ST-999").accept(MediaType.APPLICATION_XML))
                    .andExpect(status().isNotFound())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_XML))
                    .andExpect(xpath("/error/status").string("404"))
                    .andExpect(xpath("/error/message").string("Station ST-999 wurde nicht gefunden"));
        }

        @Test
        void filterByRiverAndActive() throws Exception {
            mvc.perform(get(API + "/stations").param("river", "donau"))
                    .andExpect(jsonPath("$.count").value(3));
            mvc.perform(get(API + "/stations").param("isActive", "false"))
                    .andExpect(jsonPath("$.count").value(1))
                    .andExpect(jsonPath("$.stations[0].id").value("ST-005"));
        }

        @Test
        void filterByCurrentWarningLevel() throws Exception {
            addMeasurement("ST-001", now, 300);   // NORMAL
            addMeasurement("ST-002", now, 450);   // WARNING (430)
            addMeasurement("ST-003", now, 520);   // CRITICAL (500)

            mvc.perform(get(API + "/stations").param("warningLevel", "NORMAL"))
                    .andExpect(jsonPath("$.count").value(1))
                    .andExpect(jsonPath("$.stations[0].id").value("ST-001"));
            mvc.perform(get(API + "/stations").param("warningLevel", "WARNING"))
                    .andExpect(jsonPath("$.count").value(1))
                    .andExpect(jsonPath("$.stations[0].id").value("ST-002"));
            mvc.perform(get(API + "/stations").param("warningLevel", "CRITICAL"))
                    .andExpect(jsonPath("$.count").value(1))
                    .andExpect(jsonPath("$.stations[0].id").value("ST-003"));
        }

        @Test
        void invalidWarningLevelReturns400() throws Exception {
            mvc.perform(get(API + "/stations").param("warningLevel", "ORANGE"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(containsString("Ungültige Warnstufe 'ORANGE'")));
        }

        @Test
        void unsupportedFormatReturns406() throws Exception {
            mvc.perform(get(API + "/stations").accept(MediaType.TEXT_PLAIN))
                    .andExpect(status().isNotAcceptable())
                    .andExpect(jsonPath("$.status").value(406));
        }
    }

    // --------------------------------------------------------- measurements

    @Nested
    class Measurements {

        @Test
        void latestMeasurement() throws Exception {
            addMeasurement("ST-001", now.minusSeconds(20), 300);
            addMeasurement("ST-001", now.minusSeconds(10), 310.5);

            mvc.perform(get(API + "/stations/ST-001/measurements/latest"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.stationId").value("ST-001"))
                    .andExpect(jsonPath("$.waterLevel").value(310.5))
                    .andExpect(jsonPath("$.timestamp").value(now.minusSeconds(10).toString()))
                    .andExpect(jsonPath("$.warningLevel").value("NORMAL"));
        }

        @Test
        void latestMeasurementAsXmlHasSameFields() throws Exception {
            addMeasurement("ST-001", now, 400);

            mvc.perform(get(API + "/stations/ST-001/measurements/latest").accept(MediaType.APPLICATION_XML))
                    .andExpect(status().isOk())
                    .andExpect(xpath("/measurement/stationId").string("ST-001"))
                    .andExpect(xpath("/measurement/waterLevel").string("400.0"))
                    .andExpect(xpath("/measurement/batteryLevel").string("88"))
                    .andExpect(xpath("/measurement/status").string("ONLINE"))
                    .andExpect(xpath("/measurement/warningLevel").string("WARNING"));
        }

        @Test
        void latestWithoutMeasurementReturns404() throws Exception {
            mvc.perform(get(API + "/stations/ST-005/measurements/latest"))
                    .andExpect(status().isNotFound());
        }

        @Test
        void filterByTimeRange() throws Exception {
            Instant base = Instant.parse("2026-05-01T08:00:00Z");
            for (int i = 0; i < 6; i++) {       // 08:00, 09:00, ... 13:00
                addMeasurement("ST-001", base.plusSeconds(3600L * i), 300 + i);
            }

            mvc.perform(get(API + "/stations/ST-001/measurements")
                            .param("from", "2026-05-01T09:00:00Z")
                            .param("to", "2026-05-01T11:00:00Z"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.count").value(3))
                    // newest first
                    .andExpect(jsonPath("$.measurements[0].timestamp").value("2026-05-01T11:00:00Z"))
                    .andExpect(jsonPath("$.measurements[2].timestamp").value("2026-05-01T09:00:00Z"));
        }

        @Test
        void filterByWarningLevel() throws Exception {
            addMeasurement("ST-001", now.minusSeconds(30), 300);  // NORMAL
            addMeasurement("ST-001", now.minusSeconds(20), 400);  // WARNING
            addMeasurement("ST-001", now.minusSeconds(10), 500);  // CRITICAL

            mvc.perform(get(API + "/stations/ST-001/measurements").param("warningLevel", "CRITICAL"))
                    .andExpect(jsonPath("$.count").value(1))
                    .andExpect(jsonPath("$.measurements[0].waterLevel").value(500.0));
        }

        @Test
        void fromAfterToReturns400() throws Exception {
            mvc.perform(get(API + "/stations/ST-001/measurements")
                            .param("from", "2026-05-01T12:00:00Z")
                            .param("to", "2026-05-01T08:00:00Z"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(containsString("Ungültiger Zeitraum")));
        }

        @Test
        void invalidDateFormatReturns400() throws Exception {
            mvc.perform(get(API + "/stations/ST-001/measurements").param("from", "01.05.2026"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(containsString("Ungültiges Datumsformat")));
        }

        @Test
        void maximumLimitIsAccepted() throws Exception {
            for (int i = 0; i < 1005; i++) {
                addMeasurement("ST-001", now.minusSeconds(2000 - i), 300);
            }
            mvc.perform(get(API + "/stations/ST-001/measurements").param("limit", "1000"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.count").value(1000));
        }

        @Test
        void limitAboveMaximumOrNegativeReturns400() throws Exception {
            mvc.perform(get(API + "/stations/ST-001/measurements").param("limit", "1001"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(containsString("zwischen 1 und 1000")));
            mvc.perform(get(API + "/stations/ST-001/measurements").param("limit", "-5"))
                    .andExpect(status().isBadRequest());
            mvc.perform(get(API + "/stations/ST-001/measurements").param("limit", "abc"))
                    .andExpect(status().isBadRequest());
        }

        @Test
        void statistics() throws Exception {
            addMeasurement("ST-001", now.minusSeconds(30), 300);  // NORMAL
            addMeasurement("ST-001", now.minusSeconds(20), 400);  // WARNING
            addMeasurement("ST-001", now.minusSeconds(10), 500);  // CRITICAL

            mvc.perform(get(API + "/stations/ST-001/statistics"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.measurementCount").value(3))
                    .andExpect(jsonPath("$.minWaterLevel").value(300.0))
                    .andExpect(jsonPath("$.maxWaterLevel").value(500.0))
                    .andExpect(jsonPath("$.avgWaterLevel").value(400.0))
                    .andExpect(jsonPath("$.avgFlowRate").value(2000.0))
                    .andExpect(jsonPath("$.totalRainfall").value(4.5))
                    .andExpect(jsonPath("$.warningCount").value(2))
                    .andExpect(jsonPath("$.criticalCount").value(1));
        }
    }

    // --------------------------------------------------------------- alerts

    @Nested
    class Alerts {

        @Test
        void currentAlertsCriticalFirstAndFiltered() throws Exception {
            addMeasurement("ST-001", now, 300);   // NORMAL  -> no alert
            addMeasurement("ST-002", now, 450);   // WARNING
            addMeasurement("ST-004", now, 390);   // CRITICAL (Salzach, 380)

            mvc.perform(get(API + "/alerts"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.count").value(2))
                    .andExpect(jsonPath("$.alerts[0].stationId").value("ST-004"))
                    .andExpect(jsonPath("$.alerts[0].warningLevel").value("CRITICAL"))
                    .andExpect(jsonPath("$.alerts[1].stationId").value("ST-002"));

            mvc.perform(get(API + "/alerts").param("river", "Donau"))
                    .andExpect(jsonPath("$.count").value(1));
            mvc.perform(get(API + "/alerts").param("warningLevel", "CRITICAL").accept(MediaType.APPLICATION_XML))
                    .andExpect(xpath("count(/alerts/alert)").number(1.0))
                    .andExpect(xpath("/alerts/alert/stationId").string("ST-004"));
        }

        @Test
        void outdatedMeasurementCreatesNoAlert() throws Exception {
            addMeasurement("ST-003", now.minusSeconds(3600), 600);
            mvc.perform(get(API + "/alerts")).andExpect(jsonPath("$.count").value(0));
        }

        @Test
        void normalIsNoValidAlertFilter() throws Exception {
            mvc.perform(get(API + "/alerts").param("warningLevel", "NORMAL"))
                    .andExpect(status().isBadRequest());
        }
    }

    // ------------------------------------------------------ write + security

    @Nested
    class WriteAccess {

        private static final String NEW_STATION = """
                {"id":"ST-010","name":"Melk","river":"Donau",
                 "location":{"latitude":48.2276,"longitude":15.3317},
                 "normalWaterLevel":290,"warningWaterLevel":390,"criticalWaterLevel":490,
                 "normalFlowRate":1600}""";

        @Test
        void withoutApiKeyReturns401() throws Exception {
            mvc.perform(post(API + "/stations").contentType(MediaType.APPLICATION_JSON).content(NEW_STATION))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        void wrongApiKeyReturns403() throws Exception {
            mvc.perform(post(API + "/stations").header("X-API-Key", "wrong")
                            .contentType(MediaType.APPLICATION_JSON).content(NEW_STATION))
                    .andExpect(status().isForbidden());
        }

        @Test
        void createStationReturns201AndDuplicateReturns409() throws Exception {
            mvc.perform(post(API + "/stations").header("X-API-Key", "test-key")
                            .contentType(MediaType.APPLICATION_JSON).content(NEW_STATION))
                    .andExpect(status().isCreated())
                    .andExpect(header().string("Location", "http://localhost/api/v1/stations/ST-010"))
                    .andExpect(jsonPath("$.id").value("ST-010"))
                    .andExpect(jsonPath("$.status").value("ONLINE"));

            mvc.perform(post(API + "/stations").header("X-API-Key", "test-key")
                            .contentType(MediaType.APPLICATION_JSON).content(NEW_STATION))
                    .andExpect(status().isConflict());
        }

        @Test
        void createStationFromXml() throws Exception {
            String xml = "<station><id>ST-011</id><name>Tulln</name><river>Donau</river>"
                    + "<location><latitude>48.33</latitude><longitude>16.05</longitude></location>"
                    + "<normalWaterLevel>250</normalWaterLevel><warningWaterLevel>350</warningWaterLevel>"
                    + "<criticalWaterLevel>450</criticalWaterLevel><normalFlowRate>1800</normalFlowRate></station>";
            mvc.perform(post(API + "/stations").header("X-API-Key", "test-key")
                            .contentType(MediaType.APPLICATION_XML).content(xml).accept(MediaType.APPLICATION_XML))
                    .andExpect(status().isCreated())
                    .andExpect(xpath("/station/id").string("ST-011"));
        }

        @Test
        void invalidBodyReturns400() throws Exception {
            mvc.perform(post(API + "/stations").header("X-API-Key", "test-key")
                            .contentType(MediaType.APPLICATION_JSON).content("{\"id\":\"x\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(containsString("id muss dem Format ST-000 entsprechen")));
        }

        @Test
        void unsupportedContentTypeReturns415() throws Exception {
            mvc.perform(post(API + "/stations").header("X-API-Key", "test-key")
                            .contentType(MediaType.TEXT_PLAIN).content("Melk"))
                    .andExpect(status().isUnsupportedMediaType());
        }

        @Test
        void deleteStationReturns204() throws Exception {
            mvc.perform(delete(API + "/stations/ST-004").header("X-API-Key", "test-key"))
                    .andExpect(status().isNoContent());
            mvc.perform(get(API + "/stations/ST-004")).andExpect(status().isNotFound());
        }
    }
}
