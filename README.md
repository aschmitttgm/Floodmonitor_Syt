# DEZSYS_GK71 – Flood Monitor REST

REST-Schnittstelle eines Hochwasser-Frühwarnsystems mit Spring Boot. Messstationen erzeugen simulierte Messwerte. Die API liefert sie wahlweise als **JSON** oder **XML** (Content Negotiation über den `Accept`-Header), und ein jQuery-Webclient zeigt die Daten an.

| Dokument | Inhalt |
|---|---|
| [docs/SCHRITT_FUER_SCHRITT.md](docs/SCHRITT_FUER_SCHRITT.md) | Erklärung der Umsetzung, Schritt für Schritt |
| [docs/FRAGEN.md](docs/FRAGEN.md) | Antworten auf die Fragestellungen (mit Quellen) |
| [docs/AI_PROMPTS.md](docs/AI_PROMPTS.md) | Dokumentation der verwendeten AI-Prompts |
| [docs/openapi.json](docs/openapi.json) / [docs/openapi.yaml](docs/openapi.yaml) | Exportierte OpenAPI-Spezifikation |
| [TASK.md](TASK.md) | Originale Aufgabenstellung |

---

## 1. Startanleitung

**Voraussetzungen:** JDK 21 oder neuer (getestet mit Temurin 25). Gradle muss nicht installiert sein, der Gradle Wrapper ist im Projekt enthalten.

```bash
# Windows (PowerShell)
.\gradlew.bat bootRun

# Linux / macOS
./gradlew bootRun
```

| URL | Beschreibung |
|---|---|
| http://localhost:8080/ | Webclient |
| http://localhost:8080/swagger-ui.html | Swagger UI (interaktive API-Doku) |
| http://localhost:8080/v3/api-docs | OpenAPI-Dokument (JSON) |
| http://localhost:8080/v3/api-docs.yaml | OpenAPI-Dokument (YAML) |

Tests ausführen:

```bash
./gradlew test
```

Den Testbericht findest du danach unter `build/reports/tests/test/index.html`.

### Konfiguration

Alle Einstellungen stehen in [`src/main/resources/application.properties`](src/main/resources/application.properties). Ein Beispiel ohne Geheimnisse liegt in [`config/application.example.properties`](config/application.example.properties).

| Property | Standard | Bedeutung |
|---|---|---|
| `simulation.enabled` | `true` | Simulation ein/aus (in Tests `false`) |
| `simulation.interval` | `10000` | Intervall zwischen zwei Messungen in ms |
| `simulation.seed` | leer | fester Zufalls-Seed für reproduzierbare Werte |
| `simulation.history-hours` / `-step-minutes` | `6` / `5` | Historie, die beim Start simuliert wird |
| `simulation.storm-probability` | `0.04` | Wahrscheinlichkeit eines Starkregens pro Messung |
| `simulation.max-level-change` | `30` | maximale Wasserstandsänderung pro Messung (cm) |
| `simulation.low-battery-threshold` | `10` | unter diesem Akkustand → `MAINTENANCE` |
| `warning.max-measurement-age` | `PT5M` | ältere Messungen gelten als nicht aktuell → `UNKNOWN` |
| `api.default-limit` / `api.max-limit` | `100` / `1000` | Standard- und Maximalwert für `limit` |
| `api.key` | Umgebungsvariable `FLOODMONITOR_API_KEY`, sonst `local-dev-key` | API-Key für POST/DELETE |

> Der Standard-Key `local-dev-key` ist nur für die lokale Entwicklung gedacht. Im Betrieb setzt man `FLOODMONITOR_API_KEY`.

---

## 2. Architektur

```
src/main/java/com/example/floodmonitor/
├── FloodMonitorApplication.java      Startpunkt
├── model/                            Datenklassen + Enums
│   ├── Station, Location, Measurement
│   └── WarningLevel, StationStatus
├── repository/                       In-Memory-Speicher (thread-safe)
│   ├── StationRepository             5 Beispielstationen
│   └── MeasurementRepository         Messungen pro Station, begrenzt
├── service/                          Geschäftslogik
│   ├── MeasurementSimulator          Simulationsregeln (rein, testbar)
│   ├── SimulationService             erzeugt + speichert Messungen
│   ├── WarningLevelCalculator        Warnstufen-Regeln
│   ├── StationService                Filter, Anlegen, Löschen
│   ├── MeasurementService            aktuell, Historie, Statistik, Validierung
│   └── AlertService                  aktuelle Warnungen
├── controller/                       nur HTTP, keine Geschäftslogik
│   ├── StationController             /api/v1/stations
│   ├── MeasurementController         /api/v1/stations/{id}/measurements|statistics
│   └── AlertController               /api/v1/alerts
├── dto/                              Antwort-/Request-Objekte (JSON + XML)
├── exception/                        ApiException + GlobalExceptionHandler
└── config/                           Properties, Scheduler, WebConfig, API-Key, OpenAPI
src/main/resources/static/            Webclient (index.html, css/, js/app.js)
```

Ablauf einer Anfrage:

```
Client ──HTTP──▶ ApiKeyInterceptor ──▶ Controller ──▶ Service ──▶ Repository
   ▲                (nur POST/DELETE)                    │
   └── JSON oder XML ◀── HttpMessageConverter ◀── DTO ◀──┘
        (je nach Accept)        Fehler ──▶ GlobalExceptionHandler ──▶ ApiError
```

### Datenmodell

```
Station                                Measurement (record, unveränderlich)
 ├ id            "ST-001"               ├ stationId
 ├ name, river                          ├ timestamp      Instant (ISO-8601, UTC)
 ├ location ──▶ Location                ├ waterLevel     cm
 │               ├ latitude              ├ flowRate       m³/s
 │               └ longitude             ├ rainfall       mm/h
 ├ normalWaterLevel     cm              ├ temperature    °C
 ├ warningWaterLevel    cm              ├ batteryLevel   %
 ├ criticalWaterLevel   cm              ├ status         StationStatus
 ├ normalFlowRate       m³/s            └ warningLevel   WarningLevel
 ├ active (isActive)
 └ status  ──▶ StationStatus { ONLINE, MAINTENANCE, OFFLINE }
               WarningLevel  { NORMAL, WARNING, CRITICAL, UNKNOWN }
```

Beispielstationen:

| ID | Name | Fluss | normal / Warnung / kritisch (cm) | aktiv |
|---|---|---|---|---|
| ST-001 | Wien Reichsbrücke | Donau | 280 / 380 / 480 | ja |
| ST-002 | Linz | Donau | 320 / 430 / 540 | ja |
| ST-003 | Krems | Donau | 300 / 400 / 500 | ja |
| ST-004 | Salzburg | Salzach | 200 / 300 / 380 | ja |
| ST-005 | Graz | Mur | 150 / 240 / 310 | nein (OFFLINE) |

---

## 3. Simulationsregeln

Die Simulation läuft alle `simulation.interval` ms (Standard 10 s) und erzeugt für jede **aktive** Station, die nicht `OFFLINE` ist, eine neue Messung. Jede Messung baut auf der **vorherigen** Messung auf (`MeasurementSimulator.next(station, previous, timestamp)`). Beim Start wird zusätzlich eine Historie der letzten 6 Stunden im 5-Minuten-Raster erzeugt.

| Größe | Regel |
|---|---|
| Niederschlag | `neu = alt × 0,85 + Rauschen(σ = 0,8)`; mit 4 % Wahrscheinlichkeit Starkregen `+15 … +40 mm/h`; begrenzt auf 0 bis 80 mm/h |
| Wasserstand | `Anstieg = Niederschlag × 0,6` (Regen erhöht den Pegel), `Abfluss = (Pegel − Normalpegel) × 0,06` (Pegel kehrt zum Normalwert zurück), dazu Rauschen (σ = 1,5); die Änderung ist auf ±30 cm pro Messung begrenzt, der Pegel ist nie negativ |
| Durchfluss | vereinfachte Schlüsselkurve: `Q = Q_normal × (Pegel / Normalpegel)^1,5`, d. h. höherer Pegel → höherer Durchfluss |
| Temperatur | `alt + (12 °C − alt) × 0,05 + Rauschen(σ = 0,3)`: kehrt langsam zur Basistemperatur 12 °C zurück; bei Regen > 10 mm/h zusätzlich −0,2 °C; begrenzt auf −25 bis 40 °C |
| Akku | sinkt mit 30 % Wahrscheinlichkeit um 1 %; Wertebereich 0 bis 100 |
| Status | Akku < 10 % → `MAINTENANCE`; bei der nächsten Messung wird der Akku getauscht (100 %, `ONLINE`) |
| Inaktiv/Offline | es wird keine Messung erzeugt |

Alle Konstanten stehen dokumentiert in `MeasurementSimulator`, alle Schwellwerte sind über `application.properties` konfigurierbar. Mit `simulation.seed` lässt sich die Simulation reproduzierbar machen.

## 4. Warnstufen-Regeln

Die Warnstufe wird **nur auf dem Server** berechnet (`WarningLevelCalculator`). Kein Request-Body enthält ein Feld dafür.

| Reihenfolge | Bedingung | Warnstufe |
|---|---|---|
| 1 | Wert ungültig (negativ, NaN) | `UNKNOWN` |
| 2 | Wasserstand ≥ kritischer Wert | `CRITICAL` |
| 3 | Wasserstand ≥ Warnwert | `WARNING` |
| 4 | *Trendregel (optional):* Niederschlag ≥ 30 mm/h **und** Anstieg seit letzter Messung ≥ 10 cm **und** Wasserstand ≥ 90 % des Warnwerts | `WARNING` |
| 5 | sonst | `NORMAL` |

Aktuelle Warnstufe einer Station (`currentWarningLevel`, Filter `warningLevel`, `/alerts`): Gibt es keine Messung, ist die letzte älter als 5 Minuten (`warning.max-measurement-age`) oder ist die Station inaktiv, ist die Warnstufe `UNKNOWN`.

---

## 5. REST-Schnittstelle

Basis-URL: `/api/v1`. Alle Endpunkte liefern JSON (Standard) oder XML.

| Methode | Endpunkt | Parameter | Beschreibung |
|---|---|---|---|
| GET | `/stations` | `river`, `isActive`, `warningLevel` | alle Stationen (gefiltert) |
| GET | `/stations/{stationId}` | | eine Station |
| GET | `/stations/{stationId}/measurements/latest` | | aktuellster Messwert |
| GET | `/stations/{stationId}/measurements` | `from`, `to`, `limit`, `warningLevel` | Historie (neueste zuerst) |
| GET | `/stations/{stationId}/statistics` | `from`, `to` | Statistik |
| GET | `/alerts` | `warningLevel` (WARNING/CRITICAL), `river` | aktuelle Warnungen |
| POST | `/stations` | Body JSON/XML, Header `X-API-Key` | Station anlegen → 201 |
| DELETE | `/stations/{stationId}` | Header `X-API-Key` | Station löschen → 204 |

Die Statistik enthält: `measurementCount`, `minWaterLevel`, `maxWaterLevel`, `avgWaterLevel`, `avgFlowRate`, `totalRainfall` (Summe der gemessenen mm/h-Werte), `warningCount` (WARNING + CRITICAL) und `criticalCount`.

### Beispiele JSON

```bash
curl http://localhost:8080/api/v1/stations/ST-001/measurements/latest
```

```json
{
  "stationId": "ST-001",
  "timestamp": "2026-12-15T07:10:11Z",
  "waterLevel": 340.4,
  "flowRate": 2546.9,
  "rainfall": 0.0,
  "temperature": 11.0,
  "batteryLevel": 75,
  "status": "ONLINE",
  "warningLevel": "NORMAL"
}
```

```bash
curl "http://localhost:8080/api/v1/stations?river=Donau&isActive=true"
curl "http://localhost:8080/api/v1/stations?warningLevel=CRITICAL"
curl "http://localhost:8080/api/v1/stations/ST-001/measurements?from=2026-12-15T06:00:00Z&to=2026-12-15T08:00:00Z&limit=100"
curl "http://localhost:8080/api/v1/alerts?warningLevel=WARNING&river=Donau"
curl http://localhost:8080/api/v1/stations/ST-001/statistics
```

### Beispiele XML

```bash
curl -H "Accept: application/xml" http://localhost:8080/api/v1/stations/ST-001/measurements/latest
```

```xml
<?xml version='1.0' encoding='UTF-8'?>
<measurement>
  <stationId>ST-001</stationId>
  <timestamp>2026-12-15T07:10:11Z</timestamp>
  <waterLevel>340.4</waterLevel>
  <flowRate>2546.9</flowRate>
  <rainfall>0.0</rainfall>
  <temperature>11.0</temperature>
  <batteryLevel>75</batteryLevel>
  <status>ONLINE</status>
  <warningLevel>NORMAL</warningLevel>
</measurement>
```

Listen werden in ein Wurzelelement verpackt, damit das XML gültig und gut lesbar ist (die Ausgabe hier ist zur Lesbarkeit eingerückt):

```xml
<stations>
  <count>1</count>
  <station>
    <id>ST-004</id><name>Salzburg</name><river>Salzach</river>
    <location><latitude>47.8095</latitude><longitude>13.055</longitude></location>
    ...
    <isActive>true</isActive><status>ONLINE</status><currentWarningLevel>WARNING</currentWarningLevel>
  </station>
</stations>
```

JSON verwendet dieselbe Struktur: `{"count":1,"stations":[{...}]}`.

Station anlegen (XML-Body):

```bash
curl -X POST http://localhost:8080/api/v1/stations \
  -H "X-API-Key: local-dev-key" -H "Content-Type: application/xml" \
  -d "<station><id>ST-010</id><name>Melk</name><river>Donau</river><location><latitude>48.2</latitude><longitude>15.3</longitude></location><normalWaterLevel>290</normalWaterLevel><warningWaterLevel>390</warningWaterLevel><criticalWaterLevel>490</criticalWaterLevel><normalFlowRate>1600</normalFlowRate></station>"
# → 201 Created, Location: http://localhost:8080/api/v1/stations/ST-010
```

---

## 6. Statuscodes und Fehlerbehandlung

Alle Fehler laufen über den `GlobalExceptionHandler` (`@RestControllerAdvice`) und haben dieselbe Struktur, als JSON oder XML. Stacktraces werden nur geloggt und nie an den Client geschickt (`server.error.include-stacktrace=never`).

```json
{
  "timestamp": "2026-12-15T07:08:36Z",
  "status": 404,
  "error": "Not Found",
  "message": "Station ST-999 wurde nicht gefunden",
  "path": "/api/v1/stations/ST-999"
}
```

| Situation | Status | Beispiel |
|---|---|---|
| Erfolg | 200 | GET |
| Ressource erstellt | 201 | POST `/stations` (+ `Location`-Header) |
| Erfolgreich ohne Inhalt | 204 | DELETE `/stations/ST-010` |
| ungültige Eingabe | 400 | `from` nach `to`, `from=gestern`, `limit=0`/`5000`/`abc`, `warningLevel=ORANGE`, ungültiger Body |
| API-Key fehlt | 401 | POST ohne `X-API-Key` |
| API-Key falsch | 403 | POST mit falschem Key |
| Station unbekannt | 404 | `/stations/ST-999` |
| Methode nicht erlaubt | 405 | PUT `/stations` |
| Format nicht unterstützt | 406 | `Accept: text/csv` (Fehlertext kommt als JSON) |
| Konflikt | 409 | Station-ID existiert schon |
| Medientyp nicht unterstützt | 415 | POST mit `Content-Type: text/plain` |
| interner Fehler | 500 | unerwartete Exception (Meldung ohne Details) |

## 7. Sicherheit

- **API-Key** für schreibende Methoden (`ApiKeyInterceptor`): Header `X-API-Key`. Fehlt er, kommt 401, ist er falsch, kommt 403. Der Vergleich läuft in konstanter Zeit (`MessageDigest.isEqual`), damit keine Timing-Angriffe möglich sind.
- Der Key steht nicht im Code, sondern kommt aus der Umgebungsvariable `FLOODMONITOR_API_KEY`.
- **Eingabevalidierung:** Bean Validation für Request-Bodies, Prüfung von Zeitraum, Limit und Enum-Werten.
- **Begrenzung:** `limit` maximal 1000, pro Station werden höchstens 10 000 Messungen gespeichert. Das schützt vor zu großen Antworten und Speicherüberlauf.
- **Keine Stacktraces** in Antworten.
- Der Webclient setzt alle Texte HTML-escaped ein (Schutz vor XSS).
- Warnstufe und Status kann kein Client setzen.

## 8. Webclient

`src/main/resources/static/` – HTML, CSS, jQuery 3.7.1.

- lädt Stationen (links, farbig nach Warnstufe)
- zeigt den aktuellen Messwert mit Pegelanzeige (Warn- und kritischer Wert markiert)
- zeigt die Historie als Tabelle (Station, Zeitpunkt, Wasserstand, Durchfluss, Niederschlag, Akku, Stationsstatus, Warnstufe) und darüber die Statistik
- filtert nach Zeitraum (`from`/`to`), Warnstufe und Limit
- **JSON/XML-Umschalter:** Je nach Auswahl schickt der Client `Accept: application/json` oder `application/xml`. Die Antwort wird je nach Format mit `JSON.parse` oder `$.parseXML` gelesen und in dieselben JavaScript-Objekte umgewandelt. Unter „Letzte Rohantwort“ sieht man das Original.
- automatische Aktualisierung (5/10/30 s), Ladeanzeige, verständliche Fehlermeldungen (die `message` aus dem `ApiError`)
- Farben: NORMAL grün, WARNING orange, CRITICAL rot, UNKNOWN grau

`http://localhost:8080/#xml` startet den Client direkt im XML-Modus.

### Screenshots

Webclient (JSON):

![Webclient](docs/screenshots/webclient-overview.png)

Webclient (XML-Modus):

![Webclient XML](docs/screenshots/webclient-xml.png)

Swagger UI:

![Swagger UI](docs/screenshots/swagger-ui.png)

---

## 9. Automatisierte Tests

44 Tests, alle deterministisch: Die Simulation ist in den API-Tests abgeschaltet (`simulation.enabled=false`), die Testdaten werden fest angelegt, und die Simulator-Tests verwenden einen festen Seed.

| Testklasse | Inhalt |
|---|---|
| `FloodMonitorApiTest.Stations` | Stationen als JSON, als XML, ohne Accept → JSON, existierende Station, unbekannte Station (JSON + XML), Filter `river`/`isActive`/`warningLevel` (NORMAL, WARNING, CRITICAL), ungültige Warnstufe, nicht unterstütztes Format (406) |
| `FloodMonitorApiTest.Measurements` | aktuellster Messwert (JSON + XML), keine Messung (404), Filterung nach Zeitraum, Filter Warnstufe, `from` nach `to`, ungültiges Datumsformat, maximales Limit (1000 ok), Limit zu groß/negativ/keine Zahl, Statistik |
| `FloodMonitorApiTest.Alerts` | Warnungen sortiert und gefiltert (JSON + XML), veraltete Messung → keine Warnung, ungültiger Filter |
| `FloodMonitorApiTest.WriteAccess` | 401, 403, 201 + Location, 409, POST mit XML, 400 Validierung, 415, 204 |
| `WarningLevelCalculatorTest` | NORMAL, WARNING, CRITICAL inkl. Grenzwerte, UNKNOWN (ungültig, fehlend, veraltet, inaktiv), Trendregel |
| `MeasurementSimulatorTest` | 5000 Schritte plausibel (Pegel ≥ 0, Akku 0–100, Temperatur 0–24 °C, max. Änderung), Temperatur kehrt zu 12 °C zurück, Regen erhöht Pegel, Durchfluss steigt mit Pegel, MAINTENANCE bei niedrigem Akku, keine Messung bei inaktiv/offline |

---

## 10. Reflexion – aufgetretene Probleme

1. **Java 25 und Gradle 8.7:** Das Starterprojekt verwendete Gradle 8.7 und Spring Boot 3.2. Gradle 8.7 läuft nicht unter Java 25. Ich habe den Wrapper deshalb auf Gradle 9.7.1 und das Projekt auf Spring Boot 4.1 gehoben.
2. **Spring Boot 4 verwendet Jackson 3:** Die Pakete heißen jetzt `tools.jackson...` statt `com.fasterxml.jackson...` (nur die Annotationen sind gleich geblieben). `@JacksonXmlRootElement` ist veraltet, stattdessen verwendet man `@JsonRootName`.
3. **XML-Listen:** Gibt man eine `List<Station>` direkt zurück, erzeugt Jackson XML wie `<List><item>…`. Wrapper-DTOs mit `@JacksonXmlElementWrapper(useWrapping = false)` liefern stattdessen ein sauberes `<stations><station>…`.
4. **`isActive`:** Jackson macht aus einem boolean-Getter `isActive()` die Property `active`. `@JsonProperty("isActive")` erzwingt den geforderten Namen.
5. **406 mit Fehlertext:** Fordert der Client `text/csv` an, kann Spring den Fehler-Body in diesem Format natürlich auch nicht schreiben, und die Antwort wäre leer. Der Exception-Handler setzt daher den `Content-Type` explizit (JSON bzw. XML, wenn der Client XML bevorzugt).
6. **Swagger YAML lieferte 406:** Mit `defaultContentType(JSON)` lieferte auch `/v3/api-docs.yaml` 406. Die Lösung ist `defaultContentType(JSON, ALL)`: JSON wird bevorzugt, andere Formate bleiben möglich.
7. **Deterministische Tests:** Zufallswerte und Zeit machen Tests instabil. Deshalb ist die Simulation abschaltbar, der `MeasurementSimulator` ist eine reine Klasse mit injizierbarem `Random`, und Zeit kommt über eine `Clock`.
8. **Browser schicken `Accept: …application/xml;q=0.9…`:** Ruft man die API direkt im Browser auf, bekommt man deshalb XML. Das ist korrektes Content-Negotiation-Verhalten, kein Fehler.
9. **Temperatur sank immer weiter:** Beim Testen zeigte eine Station −0,2 °C. Die Regel kühlte bei Regen ab, wärmte aber nie wieder auf. Jetzt kehrt die Temperatur pro Messung um 5 % zur Basistemperatur (12 °C) zurück, und ein Test stellt sicher, dass sie über 5000 Schritte im Bereich bleibt.
