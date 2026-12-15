# Fragestellungen

Nach jeder Antwort stehen die verwendeten Quellen. Die Links wurden zuletzt im Dezember 2026 aufgerufen.

---

## 1. Was sind die Hauptmerkmale von JSON?

- **JavaScript Object Notation**: textbasiertes, leichtgewichtiges Datenaustauschformat, das von der JavaScript-Objektsyntax abgeleitet, aber sprachunabhängig ist.
- Nur **zwei Strukturen**: Objekte (`{ "key": value }`, ungeordnete Name/Wert-Paare) und Arrays (`[ … ]`, geordnete Listen).
- **Datentypen:** String (immer in doppelten Anführungszeichen), Number, `true`/`false`, `null`, Objekt, Array. Es gibt keinen eigenen Datumstyp, Datumswerte werden als String übertragen (hier ISO-8601).
- Kodierung laut RFC 8259 **UTF-8**. Keine Kommentare.
- Kompakt, für Menschen gut lesbar und in JavaScript direkt verwendbar (`JSON.parse`). Deshalb ist JSON das Standardformat für Web-APIs.
- Ein Schema ist optional (JSON Schema), aber nicht Teil des Formats.

Quellen: IETF RFC 8259 „The JavaScript Object Notation (JSON) Data Interchange Format“, https://www.rfc-editor.org/rfc/rfc8259 · https://www.json.org/

## 2. Was sind die Hauptmerkmale von XML?

- **Extensible Markup Language**: textbasierte Auszeichnungssprache des W3C für hierarchisch strukturierte Daten.
- Daten stehen in **Elementen** mit Start- und End-Tag (`<waterLevel>318.4</waterLevel>`), zusätzlich gibt es **Attribute** (`<station id="ST-001">`).
- Ein Dokument muss **wohlgeformt** sein: genau ein Wurzelelement, korrekt verschachtelte und geschlossene Tags, Groß-/Kleinschreibung zählt.
- Optionale **XML-Deklaration** `<?xml version="1.0" encoding="UTF-8"?>`.
- **Gültig (valid)** ist ein Dokument, wenn es zusätzlich einer DTD oder einem XML-Schema (XSD) entspricht. Damit lassen sich Datentypen und Struktur streng prüfen.
- **Namespaces** vermeiden Namenskonflikte. Es gibt viele Werkzeuge dazu: XPath, XSLT, XQuery.
- Ausführlicher („geschwätziger“) als JSON, kennt Kommentare und gemischten Inhalt. Wird viel in Enterprise-Systemen, SOAP und bei Dokumentformaten (Office, SVG) eingesetzt.

Quellen: W3C „Extensible Markup Language (XML) 1.0 (Fifth Edition)“, https://www.w3.org/TR/xml/ · W3C „Namespaces in XML 1.0“, https://www.w3.org/TR/xml-names/

## 3. Wie unterscheidet die Applikation, ob JSON oder XML zurückgegeben wird?

Über **Content Negotiation** mit dem HTTP-Header **`Accept`**:

1. Der Client sendet `Accept: application/json` oder `Accept: application/xml`.
2. Die Controller deklarieren `produces = {APPLICATION_JSON_VALUE, APPLICATION_XML_VALUE}`.
3. Spring MVC (`ContentNegotiationManager`) vergleicht die akzeptierten mit den möglichen Medientypen und wählt den passenden **`HttpMessageConverter`**: den Jackson-JSON-Konverter oder den Jackson-XML-Konverter. Den XML-Konverter registriert Spring automatisch, weil `jackson-dataformat-xml` am Classpath ist.
4. Fehlt der Header (oder steht `*/*` drin), wird JSON geliefert. Das ist in `WebConfig` mit `defaultContentType(APPLICATION_JSON, ALL)` eingestellt. Ein Format-Parameter in der URL ist bewusst deaktiviert (`favorParameter(false)`).
5. Gibt es keinen passenden Typ (z. B. `Accept: text/csv`), antwortet der Server mit **406 Not Acceptable**.
6. Die Antwort enthält den gewählten Typ im Header `Content-Type`.

Für **Request-Bodies** (POST) entscheidet der Header **`Content-Type`**, welcher Konverter den Body liest. Ein nicht unterstützter Typ führt zu **415 Unsupported Media Type**.

Quellen: IETF RFC 9110 „HTTP Semantics“, Kap. 12 Content Negotiation und 12.5.1 Accept, https://www.rfc-editor.org/rfc/rfc9110#section-12 · Spring Framework Reference „Content Types“, https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-config/content-negotiation.html · Spring Framework Reference „Message Converters“, https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-config/message-converters.html

## 4. Was zeichnet ein REST-Interface aus und warum wird es so oft verwendet?

**REST (Representational State Transfer)** ist ein Architekturstil, den Roy Fielding 2000 in seiner Dissertation beschrieben hat. Die wichtigsten Eigenschaften (Constraints):

- **Client-Server:** Oberfläche und Datenhaltung sind getrennt.
- **Zustandslos (stateless):** Jede Anfrage enthält alle nötigen Informationen, der Server speichert keinen Sitzungszustand zwischen den Anfragen.
- **Cachebar:** Antworten geben an, ob sie zwischengespeichert werden dürfen.
- **Einheitliche Schnittstelle (uniform interface):**
  - **Ressourcen** werden über **URIs** identifiziert (`/api/v1/stations/ST-001`).
  - Man arbeitet mit **Repräsentationen** einer Ressource (JSON, XML).
  - Nachrichten sind selbstbeschreibend (HTTP-Methode, Statuscode, `Content-Type`).
  - HATEOAS: Links in Antworten führen zu weiteren Aktionen (in der Praxis oft weggelassen).
- **Schichtenarchitektur:** Proxies, Gateways und Load Balancer können dazwischengeschaltet werden.

**Warum so verbreitet?**

- REST baut auf **HTTP** auf, und das gibt es überall: jede Programmiersprache, jeder Browser, jede Firewall.
- Einfach und leichtgewichtig im Vergleich zu SOAP/WS-*.
- Formatunabhängig (meist JSON).
- Durch die Zustandslosigkeit gut **skalierbar**, und dank HTTP-Caching performant.
- Viele Werkzeuge (OpenAPI/Swagger, Postman, curl) und eine bekannte Semantik von Methoden und Statuscodes.

Quellen: R. T. Fielding, „Architectural Styles and the Design of Network-based Software Architectures“, Kap. 5, 2000, https://ics.uci.edu/~fielding/pubs/dissertation/rest_arch_style.htm · Spring Guide „Building a RESTful Web Service“, https://spring.io/guides/gs/rest-service

## 5. Unterschied zwischen GET, POST, PUT und PATCH

| Methode | Zweck | safe | idempotent | Body | typische Antwort |
|---|---|---|---|---|---|
| **GET** | Ressource **lesen** | ja | ja | nein | 200 |
| **POST** | neue Ressource **anlegen** bzw. Daten zur Verarbeitung senden; der Server vergibt oft die URI | nein | **nein** (zweimal senden → zwei Ressourcen) | ja | 201 + `Location` |
| **PUT** | Ressource an einer bekannten URI **vollständig ersetzen** (oder anlegen) | nein | **ja** (mehrmals senden → gleicher Zustand) | ja (die ganze Ressource) | 200 / 204 / 201 |
| **PATCH** | Ressource **teilweise ändern** (nur die übergebenen Felder) | nein | nicht garantiert | ja (nur die Änderungen) | 200 / 204 |

- **safe:** Die Methode verändert keinen Zustand am Server.
- **idempotent:** Mehrfaches Ausführen hat dieselbe Wirkung wie einmaliges.

Beispiel: `PUT /stations/ST-001` mit allen Feldern ersetzt die Station komplett. `PATCH /stations/ST-001` mit `{"isActive": false}` ändert nur dieses eine Feld.

Quellen: IETF RFC 9110, Kap. 9.2.1 (safe), 9.2.2 (idempotent) und 9.3 (GET, POST, PUT), https://www.rfc-editor.org/rfc/rfc9110#section-9 · IETF RFC 5789 „PATCH Method for HTTP“, https://www.rfc-editor.org/rfc/rfc5789

## 6. Welche Stellen muss ich ändern, um eine neue Methode bzw. einen neuen Pfad anzubieten?

Am Beispiel eines neuen Endpunkts `PATCH /api/v1/stations/{id}` (Station aktivieren/deaktivieren):

1. **DTO** (`dto/`): Request-Objekt anlegen, z. B. `StationUpdateRequest(Boolean isActive)` mit Validierungs- und `@Schema`-Annotationen. Bei Bedarf auch ein neues Response-DTO.
2. **Repository** (`repository/`): nur ändern, wenn neue Zugriffe nötig sind (z. B. neue Suche).
3. **Service** (`service/StationService`): Geschäftslogik als neue Methode, z. B. `updateStation(id, request)`, inklusive Prüfungen und passender Exceptions (404, 400, 409).
4. **Controller** (`controller/StationController`): neue Methode mit `@PatchMapping("/{stationId}")`, `@PathVariable`, `@Valid @RequestBody`. Sie ruft nur den Service auf und gibt den passenden Status zurück.
5. **Fehlerbehandlung** (`exception/GlobalExceptionHandler`): nur ergänzen, wenn ein neuer Exception-Typ dazukommt.
6. **Sicherheit** (`config/ApiKeyInterceptor`/`WebConfig`): prüfen, ob der neue Pfad bzw. die Methode geschützt sein muss. Schreibende Methoden sind hier automatisch geschützt.
7. **OpenAPI** (Controller-Annotationen): `@Operation`, `@Parameter`, `@ApiResponse` für alle Statuscodes und `@SecurityRequirement`.
8. **Tests** (`src/test/...`): MockMvc-Tests für den Erfolgsfall und alle Fehlerfälle.
9. **Client** (`static/js/app.js`): neuen Aufruf einbauen, falls der Webclient ihn verwenden soll.
10. **Dokumentation:** README (Endpunkt-Tabelle, Beispiele) und `docs/openapi.*` neu exportieren.

Quellen: Spring Framework Reference „Annotated Controllers – Request Mapping“, https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-requestmapping.html · springdoc-openapi Dokumentation, https://springdoc.org/

## 7. Kann man OpenAPI und Swagger vergleichen?

**Nur eingeschränkt**, denn die beiden Begriffe meinen nicht dieselbe Art von Sache, obwohl sie eng zusammenhängen:

- **OpenAPI** ist eine **Spezifikation**, also ein Standard. Sie legt fest, wie man eine REST-API maschinenlesbar in JSON oder YAML beschreibt: Pfade, Methoden, Parameter, Schemas, Antworten, Security. Gepflegt wird sie von der **OpenAPI Initiative** (Linux Foundation). Aktuelle Versionen sind 3.0 und 3.1.
- **Swagger** war ursprünglich der Name dieser Spezifikation (Swagger 2.0). 2015 hat SmartBear sie an die OpenAPI Initiative übergeben, und seit Version 3.0 heißt sie „OpenAPI Specification“. Heute ist **Swagger** der Name einer **Werkzeug-Familie** von SmartBear, die mit OpenAPI-Dokumenten arbeitet:
  - **Swagger UI**: interaktive HTML-Dokumentation, in der man Endpunkte direkt ausprobieren kann
  - **Swagger Editor**: Editor für OpenAPI-Dateien
  - **Swagger Codegen**: erzeugt Client- und Server-Code aus der Spezifikation

| | OpenAPI | Swagger |
|---|---|---|
| Was? | Standard/Spezifikation (Format) | Werkzeuge (Implementierungen) |
| Von wem? | OpenAPI Initiative | SmartBear |
| Beispiel hier | `/v3/api-docs` bzw. `docs/openapi.json` | `/swagger-ui.html` |

Das Verhältnis ist etwa wie zwischen HTML (Standard) und einem Browser (Werkzeug). Im Projekt erzeugt **springdoc** aus den Annotationen das **OpenAPI**-Dokument, und **Swagger UI** stellt es dar.

Quellen: OpenAPI Specification, https://spec.openapis.org/oas/latest.html · OpenAPI Initiative „About“, https://www.openapis.org/about · SmartBear, „What Is the Difference Between Swagger and OpenAPI?“, https://swagger.io/blog/api-strategy/difference-between-swagger-and-openapi/

## 8. Wo liegt der Fehler im Code-Snippet?

```java
@GetMapping("/stations/add")
public String createStation(@RequestParam String name, @RequestParam double warning) {
    stationService.save(new Station(name, warning));
    return "Station successfully created!";
}
```

**Hauptfehler: Eine Ressource wird mit `GET` angelegt.** GET muss laut HTTP-Spezifikation **safe** sein, darf also keinen Zustand am Server ändern. Folgen:

- Browser, Suchmaschinen-Crawler, Link-Prefetching oder ein Neuladen der Seite können ungewollt Stationen anlegen.
- GET-Antworten dürfen von Caches und Proxies zwischengespeichert werden. Die Anfrage erreicht den Server dann womöglich gar nicht.
- Die Daten stehen in der URL und landen damit in Browser-Historie, Server-Logs und Proxy-Logs.

**Weitere Probleme:**

- **Verb im Pfad** (`/add`): In REST beschreibt die URI die Ressource (`/stations`), die Aktion ergibt sich aus der HTTP-Methode.
- **Rückgabe:** Statt eines Textes sollte die angelegte Ressource zurückkommen, mit **201 Created** und `Location`-Header (hier kommt 200 mit einem String).
- **Keine Validierung:** Name leer, Warnwert negativ, doppelte Station (sollte **409 Conflict** sein) – nichts davon wird geprüft. Außerdem fehlen Pflichtfelder wie id, river, location und die übrigen Grenzwerte.
- **Keine Authentifizierung:** Jeder kann Stationen anlegen.

**Korrekt (wie im Projekt umgesetzt):**

```java
@PostMapping(value = "/stations", consumes = {APPLICATION_JSON_VALUE, APPLICATION_XML_VALUE})
public ResponseEntity<StationResponse> createStation(@Valid @RequestBody StationCreateRequest request) {
    StationResponse created = stationService.createStation(request);   // 409 bei Duplikat
    URI location = ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}").buildAndExpand(created.id()).toUri();
    return ResponseEntity.created(location).body(created);              // 201 + Location
}
```

Quellen: IETF RFC 9110, Kap. 9.2.1 „Safe Methods“ und 9.3.3 „POST“, https://www.rfc-editor.org/rfc/rfc9110#section-9.2.1 · R. T. Fielding, Dissertation Kap. 5.2.1 (Ressourcen und Identifikatoren), https://ics.uci.edu/~fielding/pubs/dissertation/rest_arch_style.htm
