# Umsetzung Schritt für Schritt

Dieses Dokument erklärt, **was** in welcher Reihenfolge gebaut wurde und **warum**. Jeder Schritt hat zwei Teile:

- **Hintergrund:** die Theorie hinter dem Thema, also was man fürs Verständnis (und fürs Abgabegespräch) wissen sollte.
- **Umsetzung:** was konkret im Projekt gemacht wurde.

Die Schritte folgen ungefähr der Nummerierung der Aufgabenstellung.

## Inhalt

0. [Überblick: Wie hängt alles zusammen?](#schritt-0--überblick-wie-hängt-alles-zusammen)
1. [Projekt einrichten (Gradle, Spring Boot)](#schritt-1--projekt-einrichten)
2. [Datenmodell (Klassen, Records, Enums, java.time)](#schritt-2--datenmodell-model)
3. [Repository (Datenzugriff, Thread-Sicherheit)](#schritt-3--repository-repository)
4. [Simulation (Scheduling, Zufall, Random Walk)](#schritt-4--simulation)
5. [Warnstufe (Geschäftsregeln)](#schritt-5--warnstufe-servicewarninglevelcalculator)
6. [REST-Controller (HTTP, Ressourcen, Methoden, Statuscodes)](#schritt-6--rest-controller-controller)
7. [Content Negotiation (JSON und XML)](#schritt-7--content-negotiation-json-und-xml)
8. [Fehlerbehandlung (Exceptions, ControllerAdvice)](#schritt-8--fehlerbehandlung-exception)
9. [Sicherheit (API-Key, 401 vs. 403)](#schritt-9--sicherheit-configapikeyinterceptor)
10. [Webclient (HTML, CSS, jQuery, AJAX)](#schritt-10--webclient-srcmainresourcesstatic)
11. [Tests (JUnit, MockMvc, Determinismus)](#schritt-11--tests-srctestjava)
12. [OpenAPI-Dokumentation (Swagger)](#schritt-12--openapi-dokumentation)
13. [Konfiguration (application.properties)](#schritt-13--konfiguration)

---

## Schritt 0 – Überblick: Wie hängt alles zusammen?

### Hintergrund

Ein **verteiltes System** besteht aus Programmen, die auf verschiedenen Rechnern laufen und über ein Netzwerk Nachrichten austauschen. Hier sind das zwei Teile:

- der **Server** (Spring-Boot-Anwendung in Java), der Messdaten erzeugt, speichert und über **HTTP** anbietet
- der **Client** (Webseite im Browser), der die Daten per HTTP abfragt und anzeigt

Die beiden kennen sich nur über die **Schnittstelle** (API): welche URLs es gibt, welche Parameter erlaubt sind und wie die Antworten aussehen. Deshalb ist eine standardisierte, gut dokumentierte Schnittstelle so wichtig. Jeder beliebige Client (Webseite, App, anderes Programm) kann sie nutzen, ohne den Servercode zu kennen.

### Umsetzung

```
 Browser (index.html + app.js)
        │  GET /api/v1/stations          Accept: application/xml
        ▼
 ┌──────────────────── Spring Boot (Port 8080) ────────────────────┐
 │ Controller  →  Service  →  Repository (im Arbeitsspeicher)       │
 │                   ▲                                              │
 │     Simulation (alle 10 s) erzeugt neue Messungen                │
 └──────────────────────────────────────────────────────────────────┘
        │  200 OK                        Content-Type: application/xml
        ▼
 <stations><station>…</station></stations>
```

---

## Schritt 1 – Projekt einrichten

### Hintergrund

**Build-Tool (Gradle/Maven):** Ein Java-Projekt braucht Bibliotheken (Abhängigkeiten), muss kompiliert, getestet und gestartet werden. Ein Build-Tool übernimmt das:

- `build.gradle` beschreibt das Projekt: Plugins, Java-Version und Abhängigkeiten.
- Gradle lädt die Abhängigkeiten automatisch aus dem **Maven Central Repository** und legt sie im Cache ab (`~/.gradle`).
- **Tasks** sind die Arbeitsschritte: `compileJava`, `test`, `bootRun`, `build`.
- Der **Gradle Wrapper** (`gradlew`, `gradlew.bat`, `gradle/wrapper/`) lädt automatisch die richtige Gradle-Version herunter. Wer das Projekt klont, muss Gradle deshalb nicht installieren, und alle verwenden dieselbe Version.

**Spring Framework und Spring Boot:**

- **Spring** ist ein Framework für Java-Anwendungen. Sein Kern ist ein **IoC-Container** (Inversion of Control): Statt Objekte selbst mit `new` zu erzeugen, beschreibt man sie als **Beans**, und Spring erzeugt und verbindet sie.
- **Dependency Injection (DI):** Eine Klasse bekommt ihre Abhängigkeiten von außen, z. B. über den Konstruktor:
  ```java
  public StationController(StationService stationService) { … }
  ```
  Spring sieht, dass der Controller einen `StationService` braucht, und übergibt ihn automatisch. Vorteil: lose Kopplung, und in Tests kann man leicht andere Objekte einsetzen.
- Annotationen wie `@Service`, `@Repository`, `@RestController` und `@Configuration` markieren Klassen als Beans. `@SpringBootApplication` sucht sie beim Start automatisch (Component Scan).
- **Spring Boot** baut auf Spring auf und bringt **Auto-Configuration** mit: Liegt eine Bibliothek am Classpath, konfiguriert Boot sie automatisch. Ein Beispiel: Ist `jackson-dataformat-xml` vorhanden, wird XML automatisch unterstützt.
- **Starter** sind Sammelpakete von Abhängigkeiten. `spring-boot-starter-web` bringt Spring MVC, den eingebetteten Webserver **Tomcat** und Jackson für JSON mit. Deshalb braucht man keinen extra Server, die Anwendung ist ein normales Java-Programm mit `main`-Methode.

### Umsetzung

**Ausgangslage:** Das Starter-ZIP enthielt ein Spring-Boot-3.2-Projekt mit Gradle 8.7, eine `Station`-Klasse mit Zufallswerten und einen Controller.

- Den Gradle Wrapper auf **9.7.1** gehoben (`gradle/wrapper/gradle-wrapper.properties`). Gradle 8.7 startet unter Java 25 nicht.
- In `build.gradle` auf **Spring Boot 4.1.0** gewechselt und diese Abhängigkeiten eingetragen:
  - `spring-boot-starter-web`: Spring MVC, eingebetteter Tomcat und Jackson für JSON
  - `spring-boot-starter-validation`: Bean Validation (`@NotBlank`, `@Positive` …)
  - `tools.jackson.dataformat:jackson-dataformat-xml`: **Sobald diese Bibliothek am Classpath ist, registriert Spring automatisch einen XML-Konverter.** Für XML ist sonst kein weiterer Code nötig.
  - `springdoc-openapi-starter-webmvc-ui`: erzeugt aus den Controllern automatisch die OpenAPI-Doku und Swagger UI
- Mit `options.release = 21` wird Bytecode für Java 21 erzeugt. So läuft das Projekt mit jedem JDK ab 21.

**Start:** `./gradlew bootRun` (Windows: `.\gradlew.bat bootRun`)

---

## Schritt 2 – Datenmodell (`model/`)

### Hintergrund

- **Klasse vs. Record:** Eine normale Klasse hat Felder, Konstruktor, Getter und Setter und kann ihren Zustand ändern. Ein **`record`** (seit Java 16) ist eine kompakte, **unveränderliche** Datenklasse. Java erzeugt Konstruktor, Zugriffsmethoden, `equals`, `hashCode` und `toString` automatisch:
  ```java
  public record Location(double latitude, double longitude) { }
  ```
  Unveränderliche Objekte sind sicherer, weil sie niemand nachträglich verändern kann. Das ist besonders wichtig, wenn mehrere Threads gleichzeitig darauf zugreifen.
- **Enum:** ein Typ mit einer festen Menge von Werten. Statt Strings wie `"WARNING"` (Tippfehler möglich) verwendet man `WarningLevel.WARNING`. Der Compiler prüft die Werte, und Spring wandelt URL-Parameter automatisch in Enums um.
- **`java.time`:** die moderne Datums-API von Java.
  - `Instant` ist ein exakter Zeitpunkt auf der Zeitachse in **UTC**. Er eignet sich für Messzeitpunkte, weil er unabhängig von Zeitzone und Sommerzeit ist.
  - `LocalDateTime` (im Starterprojekt) hat **keine** Zeitzone. „10:00“ ist dann mehrdeutig, deshalb ist dieser Typ für Messdaten ungeeignet.
  - **ISO-8601** ist das internationale Datumsformat: `2026-05-01T10:15:00Z`. Das `Z` steht für UTC („Zulu“).
- **DTO (Data Transfer Object):** ein Objekt nur für die Übertragung über die Schnittstelle. Es trennt das interne Modell vom öffentlichen API-Format. Man kann intern etwas ändern, ohne dass sich die API ändert, und man gibt nur aus, was der Client sehen soll.
- **Serialisierung:** das Umwandeln eines Java-Objekts in Text (JSON/XML). **Deserialisierung** ist der umgekehrte Weg. Das erledigt die Bibliothek **Jackson** anhand der Feld- bzw. Record-Namen.

### Umsetzung

| Klasse | Typ | Warum so? |
|---|---|---|
| `WarningLevel` | enum | feste Werte NORMAL, WARNING, CRITICAL, UNKNOWN |
| `StationStatus` | enum | ONLINE, MAINTENANCE, OFFLINE |
| `Location` | record | Breiten- und Längengrad, unveränderlich |
| `Measurement` | record | Ein Messwert ändert sich nach dem Messen nicht mehr. Der Zeitpunkt ist ein `Instant`. |
| `Station` | class | Die Grenzwerte (normal, Warnung, kritisch) gehören zur Station, weil jeder Flussabschnitt andere Werte hat. `active` und `status` sind veränderlich, weil die Simulation den Status umschaltet. |

**DTOs (`dto/`):** Die API gibt nicht direkt die `Station` zurück, sondern eine `StationResponse`. Dort steht zusätzlich die berechnete `currentWarningLevel`. Für Listen gibt es Wrapper wie `StationListResponse`, damit XML ein sauberes Wurzelelement hat:

```java
@JsonRootName("stations")                       // XML-Wurzelelement <stations>
public record StationListResponse(
        int count,
        @JsonProperty("stations")               // JSON: "stations": [...]
        @JacksonXmlElementWrapper(useWrapping = false)
        @JacksonXmlProperty(localName = "station")  // XML: <station>…</station><station>…
        List<StationResponse> stations) { }
```

`@JsonProperty("isActive")` ist nötig, weil Jackson aus der Methode `isActive()` sonst die Property `active` machen würde.

---

## Schritt 3 – Repository (`repository/`)

### Hintergrund

- **Schichtenarchitektur:** Die Anwendung ist in Schichten geteilt, und jede Schicht hat genau eine Aufgabe:
  - **Controller:** nimmt HTTP-Anfragen an und gibt Antworten zurück
  - **Service:** Geschäftslogik (Regeln, Berechnungen, Prüfungen)
  - **Repository:** Datenzugriff (speichern, suchen, löschen)

  Eine Schicht ruft nur die darunterliegende auf. Vorteile: Jede Schicht ist einzeln verständlich und testbar, und man kann z. B. den Speicher austauschen, ohne den Rest zu ändern (Prinzip *Separation of Concerns*).
- **Repository-Pattern:** Das Repository versteckt, *wie* Daten gespeichert werden. Der Service ruft nur `findById(...)` auf. Ob dahinter eine `HashMap`, eine Datenbank oder eine Datei steckt, ist ihm egal.
- **Nebenläufigkeit (Concurrency):** Ein Webserver bearbeitet mehrere Anfragen gleichzeitig in **verschiedenen Threads**, und die Simulation läuft in einem eigenen Thread. Greifen mehrere Threads gleichzeitig auf dieselbe `HashMap` zu, kann sie kaputtgehen (*Race Condition*). `synchronized` sorgt dafür, dass immer nur ein Thread gleichzeitig in der Methode ist.
- **`ArrayDeque`:** eine Warteschlange, bei der man vorne und hinten schnell hinzufügen und entfernen kann. Sie eignet sich gut für „neue Messung hinten anhängen, älteste vorne entfernen“.

### Umsetzung

Für die Übung reicht ein Speicher **im Arbeitsspeicher**, eine Datenbank braucht es nicht.

- `StationRepository`: eine `LinkedHashMap` (behält die Reihenfolge) mit 5 Beispielstationen an Donau, Salzach und Mur. ST-005 ist absichtlich **inaktiv**, damit man sieht, dass für sie keine Messungen entstehen.
- `MeasurementRepository`: pro Station eine `ArrayDeque` in zeitlicher Reihenfolge. Wird die maximale Größe (10 000) überschritten, fällt die älteste Messung weg. So wächst der Speicher nicht endlos.
- Alle Methoden sind `synchronized`, weil der Simulations-Thread schreibt, während HTTP-Threads lesen.

Weil Services nur mit dem Repository sprechen, könnte man es später durch eine Datenbank (Spring Data JPA) ersetzen, ohne Controller oder Services zu ändern.

---

## Schritt 4 – Simulation

### Hintergrund

- **Simulation:** Es gibt keine echten Messstationen, also erzeugt ein Programm Werte, die sich *wie* echte verhalten. Wichtig ist, dass die Werte **zusammenhängen**. Ein echter Pegel springt nicht in 10 Sekunden von 2 m auf 5 m.
- **Random Walk:** Der neue Wert ist der alte Wert plus eine kleine zufällige Änderung. So entsteht ein glatter, realistischer Verlauf.
- **Mean Reversion (Rückkehr zum Mittelwert):** Ein reiner Random Walk kann beliebig weit wegdriften. Deshalb zieht ein Term den Wert langsam zurück zu einem Normalwert, z. B. `(Normal − aktuell) × 0,05`. Das gilt hier für Pegel und Temperatur.
- **Gauß-Verteilung (`nextGaussian`):** Zufallszahlen um 0, bei denen kleine Werte häufig und große selten sind. Sie eignet sich für natürliches „Messrauschen“.
- **Seed:** Ein Zufallsgenerator erzeugt aus einem Startwert (Seed) immer dieselbe Zahlenfolge. Mit festem Seed ist die Simulation **reproduzierbar**, was für Tests wichtig ist.
- **Scheduling:** Spring kann Methoden regelmäßig aufrufen. `@EnableScheduling` aktiviert das, und `@Scheduled(fixedDelay = …)` ruft die Methode jeweils X ms nach dem Ende des letzten Aufrufs auf.
- **Pegel-Abfluss-Beziehung (Schlüsselkurve):** In der Hydrologie hängt der Durchfluss Q (m³/s) vom Wasserstand ab, ungefähr nach `Q ~ h^1,5`. Ein höherer Pegel bedeutet also überproportional mehr Durchfluss.

### Umsetzung

**Idee:** Jede neue Messung entsteht aus der **vorherigen**.

```java
public Optional<Measurement> next(Station station, Measurement previous, Instant timestamp)
```

1. **Niederschlag:** Der Regen klingt langsam ab (×0,85). Mit kleiner Wahrscheinlichkeit beginnt ein Starkregen (+15 bis +40 mm/h).
2. **Wasserstand:** `Regen × 0,6` hebt den Pegel. Gleichzeitig fließt Wasser ab: `(Pegel − Normalpegel) × 0,06`, der Pegel kehrt also langsam zum Normalwert zurück. Die Änderung ist auf ±30 cm begrenzt, und der Pegel wird nie negativ.
3. **Durchfluss:** `Q = Q_normal × (Pegel / Normalpegel)^1,5`
4. **Temperatur:** ändert sich nur leicht und kehrt jedes Mal um 5 % zur Basistemperatur (12 °C) zurück. Starker Regen kühlt etwas ab. Ohne diese Rückkehr würde die Temperatur durch die Regenabkühlung immer weiter sinken (beim Testen fiel sie unter 0 °C).
5. **Akku:** sinkt langsam. Unter 10 % wechselt die Station auf `MAINTENANCE`, bei der nächsten Messung ist der Akku „getauscht“ (100 %, `ONLINE`).
6. **Inaktiv oder OFFLINE:** `Optional.empty()`, es wird also keine Messung erzeugt.

`Optional` ist ein Behälter, der einen Wert enthält oder leer ist. So sieht man schon an der Signatur, dass manchmal kein Ergebnis kommt, und es gibt keine `NullPointerException`.

**Warum drei Klassen?**

- `MeasurementSimulator` enthält **nur die Regeln**, ohne Spring und ohne Uhrzeit. Er bekommt sein `Random` von außen (Dependency Injection) und lässt sich deshalb mit festem Seed deterministisch testen.
- `SimulationService` holt die vorige Messung, ruft den Simulator auf und speichert das Ergebnis.
- `SimulationScheduler` enthält nur `@Scheduled(fixedDelayString = "${simulation.interval}")`. Er wird nur angelegt, wenn `simulation.enabled=true` gesetzt ist (`@ConditionalOnProperty`). In den Tests ist die Simulation damit komplett aus.

Beim Start (`ApplicationReadyEvent`) wird eine Historie von 6 Stunden erzeugt, damit der Client sofort Daten zeigen kann.

---

## Schritt 5 – Warnstufe (`service/WarningLevelCalculator`)

### Hintergrund

- **Geschäftslogik** sind die fachlichen Regeln einer Anwendung, hier: Ab wann gibt es eine Hochwasserwarnung? Sie gehört in die Service-Schicht, nicht in den Controller und nicht in den Client.
- **Warum serverseitig?** Dem Client kann man nicht vertrauen: Jeder kann HTTP-Anfragen manipulieren. Würde der Client die Warnstufe mitschicken, könnte jemand „NORMAL“ senden, obwohl Hochwasser ist. Außerdem gilt die Regel so für alle Clients einheitlich.
- **Aktualität:** Eine Warnung ist nur so gut wie die letzte Messung. Ist die Messung alt, weiß man den aktuellen Zustand nicht, also ist die Warnstufe `UNKNOWN`.

### Umsetzung

Die Klasse hat zwei Methoden:

- `calculate(station, waterLevel, previousLevel, rainfall)`: Warnstufe eines neuen Messwerts
  1. ungültig (negativ, NaN) → UNKNOWN
  2. ≥ kritischer Wert → CRITICAL
  3. ≥ Warnwert → WARNING
  4. *Trendregel:* starker Regen (≥ 30 mm/h) **und** schneller Anstieg (≥ 10 cm) **und** schon ≥ 90 % des Warnwerts → WARNING. Das ist eine Frühwarnung, bevor der Warnwert erreicht ist.
  5. sonst NORMAL
- `currentLevel(station, latest, now)`: aktuelle Warnstufe einer Station. Ist die letzte Messung älter als 5 Minuten, fehlt sie oder ist die Station inaktiv, ist das Ergebnis UNKNOWN („keine aktuelle Messung“).

Die Reihenfolge der Prüfungen ist wichtig: CRITICAL wird vor WARNING geprüft, sonst wäre jeder kritische Wert nur eine Warnung.

---

## Schritt 6 – REST-Controller (`controller/`)

### Hintergrund

**HTTP** ist das Protokoll des Webs. Eine Anfrage besteht aus:

```
GET /api/v1/stations/ST-001/measurements?limit=10 HTTP/1.1     ← Methode, Pfad, Query-Parameter
Accept: application/json                                       ← Header
                                                               ← (Body, z. B. bei POST)
```

Eine Antwort besteht aus Statuscode, Headern und Body:

```
HTTP/1.1 200 OK
Content-Type: application/json

{"stationId":"ST-001", …}
```

**REST-Prinzipien**, kurz zusammengefasst (Details in `FRAGEN.md`):

- **Ressourcen** sind „Dinge“ (Stationen, Messungen, Warnungen), adressiert über **URIs**, die Nomen enthalten, keine Verben: `/stations/ST-001`, nicht `/getStation?id=1`.
- Die **HTTP-Methode** sagt, was passieren soll: GET lesen, POST anlegen, PUT ersetzen, PATCH teilweise ändern, DELETE löschen.
- **Zustandslos:** Jede Anfrage enthält alles, was der Server braucht.
- **Hierarchische Pfade** zeigen Beziehungen: `/stations/{id}/measurements` sind die Messungen *dieser* Station.
- **Versionierung** (`/api/v1`): Ändert sich die API inkompatibel, kann man `/api/v2` anbieten, ohne alte Clients kaputtzumachen.
- **Pfad- vs. Query-Parameter:** Der Pfad identifiziert die Ressource (`{stationId}`), Query-Parameter filtern oder steuern die Ausgabe (`?from=…&limit=…`).

**HTTP-Statuscodes** in Gruppen:

| Bereich | Bedeutung | Beispiele hier |
|---|---|---|
| 2xx | Erfolg | 200 OK, 201 Created, 204 No Content |
| 4xx | Fehler des Clients | 400, 401, 403, 404, 405, 406, 409, 415 |
| 5xx | Fehler des Servers | 500 |

**Spring MVC Annotationen:**

- `@RestController`: Die Rückgabewerte der Methoden werden direkt als Body serialisiert (nicht als HTML-Seite).
- `@RequestMapping("/api/v1/stations")`: gemeinsamer Pfad der Klasse
- `@GetMapping`, `@PostMapping`, `@DeleteMapping`: Methode und Pfad
- `@PathVariable`: Wert aus dem Pfad (`{stationId}`)
- `@RequestParam(required = false)`: optionaler Query-Parameter
- `@RequestBody`: liest den Body und deserialisiert ihn
- `ResponseEntity`: Antwort mit selbst gewähltem Statuscode und Headern

### Umsetzung

Die Controller sind absichtlich **dünn**: Parameter annehmen, Service aufrufen, Ergebnis zurückgeben.

```java
@RestController
@RequestMapping(value = "/api/v1/stations",
        produces = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
public class StationController {
    @GetMapping
    public StationListResponse getStations(@RequestParam(required = false) String river,
                                           @RequestParam(required = false) Boolean isActive,
                                           @RequestParam(required = false) WarningLevel warningLevel) {
        return StationListResponse.of(stationService.findStations(river, isActive, warningLevel));
    }
}
```

- `produces = {JSON, XML}` legt fest, welche Formate dieser Endpunkt liefern kann.
- `@RequestParam WarningLevel` und `@RequestParam Instant`: Spring wandelt die Strings automatisch um. Schlägt das fehl, wirft Spring eine `MethodArgumentTypeMismatchException`, aus der der Exception-Handler eine 400-Antwort macht.
- Die Validierung von Zeitraum (`from` nach `to`) und `limit` (1 bis 1000) liegt im `MeasurementService`, weil sie zur Geschäftslogik gehört.
- `POST /stations` gibt `201 Created` mit `Location`-Header zurück, also die URL der neuen Ressource. `DELETE` gibt `204 No Content` zurück.
- Die Historie ist **neueste zuerst** sortiert, und `limit` begrenzt die Anzahl. So bekommt man mit `limit=10` die zehn aktuellsten Werte.

| Endpunkt | Controller-Methode | Service |
|---|---|---|
| `GET /stations` | `StationController.getStations` | `StationService.findStations` |
| `GET /stations/{id}` | `StationController.getStation` | `StationService.getStation` |
| `POST /stations` | `StationController.createStation` | `StationService.createStation` |
| `DELETE /stations/{id}` | `StationController.deleteStation` | `StationService.deleteStation` |
| `GET /stations/{id}/measurements/latest` | `MeasurementController.getLatest` | `MeasurementService.getLatest` |
| `GET /stations/{id}/measurements` | `MeasurementController.getHistory` | `MeasurementService.getHistory` |
| `GET /stations/{id}/statistics` | `MeasurementController.getStatistics` | `MeasurementService.getStatistics` |
| `GET /alerts` | `AlertController.getAlerts` | `AlertService.getCurrentAlerts` |

---

## Schritt 7 – Content Negotiation (JSON und XML)

### Hintergrund

- **Ressource vs. Repräsentation:** Die Ressource „Station ST-001“ ist ein abstraktes Ding. Was übertragen wird, ist eine **Repräsentation** davon, z. B. als JSON oder als XML. Dieselbe Ressource kann mehrere Repräsentationen haben.
- **Content Negotiation** heißt: Client und Server „verhandeln“, welche Repräsentation geliefert wird.
  - `Accept` (Anfrage): Welche Formate der Client verstehen möchte, optional mit Gewichtung, z. B. `Accept: application/xml;q=0.9, */*;q=0.8` (q = Priorität von 0 bis 1).
  - `Content-Type` (Antwort): Welches Format tatsächlich geliefert wird.
  - `Content-Type` (Anfrage mit Body): Welches Format der Client *sendet*.
- **Medientypen (MIME-Types)** haben die Form `typ/subtyp`: `application/json`, `application/xml`, `text/html`.
- **HttpMessageConverter:** In Spring wandelt ein Konverter Java-Objekte in den Body um (und zurück). Jackson bringt einen für JSON und einen für XML mit.
- **JSON vs. XML** (Details in `FRAGEN.md`): JSON ist kompakter und in JavaScript direkt nutzbar. XML hat Wurzelelement, Tags, Attribute und Schemas und wird viel in älteren bzw. Enterprise-Systemen verwendet.

### Umsetzung

1. Der Client schickt `Accept: application/json` oder `Accept: application/xml`.
2. Spring vergleicht den Header mit `produces` des Endpunkts und wählt den passenden **HttpMessageConverter**: Jackson-JSON oder Jackson-XML.
3. Ohne `Accept` oder mit `*/*` wird JSON geliefert (`WebConfig.configureContentNegotiation`: `defaultContentType(JSON, ALL)`).
4. Passt kein Format (z. B. `text/csv`), wirft Spring eine `HttpMediaTypeNotAcceptableException`, die Antwort ist **406**.

Weil JSON und XML aus **demselben Java-Objekt** erzeugt werden, enthalten beide genau dieselben Informationen. Für die Zeile `<?xml version='1.0' encoding='UTF-8'?>` sorgt `spring.jackson.xml.write.write-xml-declaration=true`.

Ruft man die API direkt im **Browser** auf, kommt XML zurück. Der Browser schickt `Accept: text/html,…,application/xml;q=0.9,*/*;q=0.8`, und XML ist dort höher gewichtet als `*/*`. Das ist korrektes Verhalten.

---

## Schritt 8 – Fehlerbehandlung (`exception/`)

### Hintergrund

- **Exceptions** in Java unterbrechen den normalen Ablauf, wenn etwas schiefgeht. Unbehandelt würde Spring eine Standard-Fehlerseite liefern, im schlimmsten Fall mit **Stacktrace**. Ein Stacktrace verrät interne Details wie Klassennamen, Bibliotheksversionen und Pfade, und Angreifer können das ausnutzen.
- **Zentrale Fehlerbehandlung:** Statt in jedem Controller `try/catch` zu schreiben, fängt eine Klasse mit `@RestControllerAdvice` alle Exceptions ab. Für jeden Exception-Typ gibt es eine Methode mit `@ExceptionHandler(...)`, die eine passende Antwort baut.
- **Einheitliches Fehlerformat:** Alle Fehler haben dieselbe Struktur. Ein Client kann so immer gleich reagieren, etwa `message` anzeigen.
- **Unchecked Exceptions** (`RuntimeException`) muss man nicht mit `throws` deklarieren. Sie eignen sich für „fachliche“ Fehler, die bis zum Handler durchlaufen sollen.

### Umsetzung

- `ApiException` ist eine eigene Exception mit HTTP-Status. Unterklassen: `BadRequestException` (400), `UnauthorizedException` (401), `ForbiddenException` (403), `NotFoundException` (404), `ConflictException` (409).
- Der Service wirft z. B. `new NotFoundException("Station ST-999 wurde nicht gefunden")`. Der Controller muss davon nichts wissen.
- `GlobalExceptionHandler` (`@RestControllerAdvice`) fängt **alle** Exceptions und baut daraus ein `ApiError` mit timestamp, status, error, message und path. Auch Springs eigene Exceptions sind abgedeckt:
  - `MethodArgumentTypeMismatchException` → 400 (falsches Datum, falsche Warnstufe, keine Zahl)
  - `MethodArgumentNotValidException` → 400 (Body-Validierung)
  - `HttpMediaTypeNotAcceptableException` → 406
  - `HttpMediaTypeNotSupportedException` → 415
  - `HttpRequestMethodNotSupportedException` → 405
  - `NoResourceFoundException` → 404 (unbekannter Pfad)
  - alles andere → 500
- Das Format folgt dem `Accept`-Header. Der Content-Type wird explizit gesetzt: Bei einer 406 kann Spring den Body nicht im gewünschten Format schreiben, deshalb kommt er dann als JSON.
- Unerwartete Fehler werden **geloggt** (mit Stacktrace), der Client bekommt aber nur „Interner Serverfehler“. Zusätzlich gilt `server.error.include-stacktrace=never`.

---

## Schritt 9 – Sicherheit (`config/ApiKeyInterceptor`)

### Hintergrund

- **Authentifizierung vs. Autorisierung:**
  - *Authentifizierung:* **Wer** bist du? Fehlt sie, kommt **401 Unauthorized** (der Name ist historisch irreführend, gemeint ist „nicht authentifiziert“).
  - *Autorisierung:* **Darfst** du das? Wenn nicht, kommt **403 Forbidden**.
- **API-Key:** ein geheimer Schlüssel, den der Client in einem Header mitschickt. Das ist einfacher als Benutzerkonten mit Passwort oder OAuth und reicht für Maschine-zu-Maschine-Kommunikation. In Produktion muss man ihn über **HTTPS** senden, sonst kann ihn jemand mitlesen.
- **Interceptor:** Code, der in Spring MVC **vor** dem Controller läuft (`preHandle`). Er kann eine Anfrage prüfen und abbrechen. Das ist ideal für Querschnittsthemen wie Sicherheit, die viele Endpunkte betreffen.
- **Timing-Angriff:** Ein normaler String-Vergleich bricht beim ersten falschen Zeichen ab. Ein Angreifer könnte an der Antwortzeit messen, wie viele Zeichen schon stimmen. `MessageDigest.isEqual` vergleicht immer alle Zeichen.
- **Geheimnisse gehören nicht in den Code:** Sonst stehen sie in Git und jeder mit Zugriff aufs Repository kennt sie. Deshalb kommt der Key aus einer Umgebungsvariable.
- **Weitere Grundmaßnahmen:** Eingaben validieren (nie dem Client vertrauen), Ausgabemengen begrenzen (Schutz vor Überlastung) und keine internen Details in Fehlermeldungen ausgeben.

### Umsetzung

- GET-Anfragen sind öffentlich. POST, PUT, PATCH und DELETE brauchen den Header `X-API-Key`.
- Fehlt der Header → **401**. Ist er falsch → **403**.
- Der Key kommt aus der Umgebungsvariable `FLOODMONITOR_API_KEY` (`api.key=${FLOODMONITOR_API_KEY:local-dev-key}`, der Wert nach dem Doppelpunkt ist der Standard für die lokale Entwicklung).
- Der Vergleich läuft mit `MessageDigest.isEqual` in konstanter Zeit.
- Der Interceptor wird in `WebConfig` nur für `/api/**` registriert.
- Weitere Schutzmaßnahmen: Bean Validation für Request-Bodies, maximales `limit`, begrenzter Speicher pro Station und keine Stacktraces in den Antworten.

---

## Schritt 10 – Webclient (`src/main/resources/static/`)

### Hintergrund

- **HTML** beschreibt Struktur und Inhalt einer Seite, **CSS** das Aussehen (Farben, Layout), **JavaScript** das Verhalten (auf Klicks reagieren, Daten laden).
- **DOM (Document Object Model):** Der Browser macht aus dem HTML einen Baum von Objekten, den JavaScript lesen und verändern kann, z. B. Tabellenzeilen einfügen.
- **jQuery** ist eine JavaScript-Bibliothek, die DOM-Zugriff und AJAX vereinfacht:
  - `$('#historyBody')`: Element mit der id `historyBody` auswählen
  - `$(...).on('click', handler)`: auf Ereignisse reagieren
  - `$(...).text(...)`, `.html(...)`, `.append(...)`: Inhalt ändern
  - `$(function () { … })`: Code ausführen, sobald die Seite geladen ist
- **AJAX (Asynchronous JavaScript and XML):** JavaScript schickt im Hintergrund HTTP-Anfragen, ohne die Seite neu zu laden. **Asynchron** heißt, dass der Code nicht wartet, sondern eine Callback-Funktion aufgerufen wird, sobald die Antwort da ist. jQuery verwendet dafür **Promises/Deferreds** (`.done()`, `.fail()`, `.then()`, `$.when(a, b)` wartet auf mehrere Anfragen).
- **Same-Origin-Policy / CORS:** Browser erlauben AJAX standardmäßig nur zum selben Server (gleiche Origin: Protokoll, Host, Port), von dem die Seite kommt. Weil Spring Boot den Client selbst ausliefert, braucht es kein CORS.
- **XSS (Cross-Site-Scripting):** Wird ein Text aus der API ungeprüft als HTML eingefügt, könnte er `<script>` enthalten. Deshalb wird jeder Text vorher **escaped**.
- **Polling:** Der Client fragt regelmäßig nach neuen Daten (`setInterval`). Das ist die einfachste Form von „Live-Aktualisierung“. Alternativen wären WebSockets oder Server-Sent Events.

### Umsetzung

Spring Boot liefert alles unter `static/` automatisch aus. Der Client ist unter http://localhost:8080/ erreichbar.

So funktioniert der JSON/XML-Umschalter in `js/app.js`:

```javascript
$.ajax({
    url: API + path,
    dataType: 'text',                              // Rohtext holen
    headers: {Accept: format === 'xml' ? 'application/xml' : 'application/json'}
});
// danach:
if (format === 'json') data = JSON.parse(text);
else data = $($.parseXML(text).documentElement).children('measurement').map(...)
```

Beide Parser liefern **dieselben JavaScript-Objekte**, die Anzeige (`renderHistory`, `renderLatest` …) ist also für beide Formate gleich. XML wird mit `$.parseXML` in ein XML-DOM umgewandelt und dann mit jQuery durchsucht (`children('waterLevel').text()`).

Weitere Funktionen:

- **Filter:** Das Eingabefeld `datetime-local` liefert lokale Zeit. `new Date(wert).toISOString()` macht daraus ISO-8601 in UTC, wie es die API erwartet.
- **automatische Aktualisierung** mit `setInterval` (5/10/30 s, abschaltbar)
- **Ladeanzeige** über einen Zähler offener Requests (`state.pending`). Der Spinner verschwindet erst, wenn alle Anfragen fertig sind.
- **Fehlermeldungen:** Der Client liest `message` aus dem `ApiError` (JSON oder XML) und zeigt sie an, z. B. „Fehler 400: Ungültiger Zeitraum …“. Bei Status 0 ist der Server nicht erreichbar.
- **Farben** je Warnstufe über CSS-Klassen (`.badge.NORMAL` grün, `.WARNING` orange, `.CRITICAL` rot, `.UNKNOWN` grau)
- **Layout** mit CSS Grid. Unter 1100 px Breite wird es einspaltig.
- `esc()` escaped alle Texte, damit kein HTML eingeschleust werden kann.
- „Letzte Rohantwort“ zeigt das Original-JSON bzw. -XML, praktisch zum Vorführen.

---

## Schritt 11 – Tests (`src/test/java`)

### Hintergrund

- **Automatisierte Tests** prüfen bei jeder Änderung, ob noch alles funktioniert (*Regressionstests*). `./gradlew test` führt alle aus.
- **JUnit 5** ist das Test-Framework: `@Test` markiert eine Testmethode, `@BeforeEach` läuft vor jedem Test, `@Nested` gruppiert Tests.
- **AssertJ** liefert lesbare Prüfungen: `assertThat(wert).isBetween(0, 100)`.
- **Unit-Test:** testet eine einzelne Klasse isoliert, ohne Spring, und ist sehr schnell (`WarningLevelCalculatorTest`, `MeasurementSimulatorTest`).
- **Integrationstest:** testet das Zusammenspiel mehrerer Teile, hier die ganze Anwendung von HTTP bis Repository (`FloodMonitorApiTest`).
- **MockMvc** simuliert HTTP-Anfragen an Spring MVC, ohne einen echten Server zu starten. Man prüft Status, Header und Body:
  - `jsonPath("$.stations[0].id")` greift in JSON zu
  - `xpath("/stations/station[1]/id")` greift in XML zu
- **Determinismus:** Ein Test muss bei jedem Lauf dasselbe Ergebnis liefern. Zufall und aktuelle Uhrzeit machen Tests unzuverlässig (*flaky*). Deshalb gibt es einen festen Seed, die Simulation ist abgeschaltet, und es gibt feste Testdaten.
- **Grenzwerte testen:** Fehler passieren oft genau an der Grenze. Deshalb werden z. B. 379,9 / 380 / 479,9 / 480 cm und `limit` 1000 / 1001 geprüft.

### Umsetzung

- `@SpringBootTest(properties = "simulation.enabled=false")` + `@AutoConfigureMockMvc`: Die ganze Anwendung läuft, aber **ohne Simulation**. Jeder Test legt in `@BeforeEach` frische Daten an und schreibt seine eigenen festen Messwerte.
- Die Simulator-Tests verwenden `new Random(42)`, damit jeder Lauf exakt gleich ist und kein Test zufällig fehlschlägt.
- Abgedeckt sind alle geforderten Fälle: alle Stationen als JSON und XML, existierende und unbekannte Station, aktuellster Messwert, Filterung nach Zeitraum, ungültiger Zeitraum, Warnstufe NORMAL, WARNING und CRITICAL, nicht unterstütztes Format, maximales Limit. Dazu kommen Sicherheit (401, 403), 201, 204, 409 und 415.

```bash
./gradlew test       # 44 Tests
```

Den Bericht findest du unter `build/reports/tests/test/index.html`.

---

## Schritt 12 – OpenAPI-Dokumentation

### Hintergrund

- **OpenAPI** ist ein Standard, um REST-APIs **maschinenlesbar** in JSON oder YAML zu beschreiben: Pfade, Methoden, Parameter, Datenstrukturen, Statuscodes und Authentifizierung.
- Aus so einer Beschreibung kann man interaktive Dokumentation (Swagger UI), Client-Code (Codegen) und Tests erzeugen.
- **Code-first vs. API-first:** Hier wird *code-first* gearbeitet. Die Doku wird aus dem Java-Code und seinen Annotationen erzeugt und ist dadurch immer aktuell. Bei *API-first* schreibt man zuerst die OpenAPI-Datei und erzeugt daraus den Code.
- **springdoc-openapi** ist die Bibliothek, die Spring-Controller analysiert und daraus das OpenAPI-Dokument baut. Swagger UI zeigt es an. Der Unterschied zwischen OpenAPI und Swagger ist in `FRAGEN.md` erklärt.

### Umsetzung

- springdoc liest die Controller und die Annotationen:
  - `@Tag`: Gruppe in Swagger UI
  - `@Operation(summary = …)`: Beschreibung des Endpunkts
  - `@Parameter(description = …, example = …)`: Query- und Path-Parameter
  - `@ApiResponse(responseCode = "404", content = @Content(schema = @Schema(implementation = ApiError.class)))`: Statuscodes und Fehlerantworten
  - `@Schema` auf DTOs: Beschreibungen und Beispielwerte der Felder
- `OpenApiConfig`: allgemeine Beschreibung (Formate, Fehler, Authentifizierung) und das Security-Schema `ApiKeyAuth` (Header `X-API-Key`)
- Ansehen unter http://localhost:8080/swagger-ui.html. Dort kann man über „Authorize“ auch den Key eingeben und POST/DELETE ausprobieren.
- Eine exportierte Kopie liegt unter `docs/openapi.json` und `docs/openapi.yaml`.

---

## Schritt 13 – Konfiguration

### Hintergrund

- **Externe Konfiguration:** Werte, die sich je nach Umgebung ändern (Intervall, Grenzwerte, Schlüssel), gehören nicht fest in den Code, sondern in Konfigurationsdateien oder Umgebungsvariablen. So kann man das Verhalten ändern, ohne neu zu kompilieren.
- Spring Boot liest `application.properties` automatisch. Ein Platzhalter wie `${FLOODMONITOR_API_KEY:local-dev-key}` liest eine Umgebungsvariable und verwendet sonst den Standardwert.
- **`@ConfigurationProperties`** bindet alle Properties mit gleichem Präfix typsicher an ein Java-Objekt. Aus `simulation.interval=10000` wird `SimulationProperties.interval()`. Tippfehler und falsche Typen fallen so schon beim Start auf.
- **Profile** (`--spring.profiles.active=local`) laden zusätzlich `application-local.properties`, z. B. für Entwicklung vs. Produktion.

### Umsetzung

- `application.properties` enthält alle Einstellungen mit Kommentaren.
- `SimulationProperties`, `WarningProperties` und `ApiProperties` (Records mit `@DefaultValue`) bilden die drei Bereiche ab.
- `config/application.example.properties` ist das Konfigurationsbeispiel **ohne Geheimnisse** für die Abgabe.
- `application-local.properties` steht in `.gitignore`, damit lokale Geheimnisse nie in Git landen.
