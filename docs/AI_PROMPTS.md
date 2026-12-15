# Dokumentation der AI-Prompts

Laut Aufgabenstellung müssen verwendete AI-Prompts dokumentiert werden. Hier stehen die Prompts, die zur Lösung beigetragen haben. Rein organisatorische Nachrichten, etwa zu Git, sind weggelassen.

**Werkzeug:** Claude Code (Anthropic) in der Claude-Desktop-App, Modell Claude Opus 5.5
**Datum:** 15.12.2026

## Prompt 1 – Umsetzung

Angehängt waren das Starter-ZIP `DEZSYS_GK71_FLOODMONITOR_REST_INCOMPLETE-main.zip` und der vollständige Aufgabentext aus Moodle („MidEng GK7.1 REST, OpenAPI and Data Formats (Grundlagen)“, siehe `TASK.md`).

> mache diese aufgabe bitte schritt für schritt und mit erklärungen im 4Dhit/syt ordner

## Prompt 2 – Testen

> kannst du die application bitte starten und testen

Die AI hat die App gestartet, 36 API-Aufrufe mit curl geprüft und den Webclient im Browser durchgeklickt. Dabei fiel auf, dass die simulierte Temperatur immer weiter sinkt. Die AI fragte, ob sie das anpassen soll.

## Prompt 3 – Korrektur der Temperatur

> Ja, anpassen

Die Temperatur kehrt jetzt zur Basistemperatur zurück, dazu kam ein zusätzlicher Test.

## Prompt 4 – Erklärungen erweitern

> schreibe zusätzlich ins schritt fuer schritt dokument erklärungen für jeden schritt und jedes thema dazu

`docs/SCHRITT_FUER_SCHRITT.md` wurde um Hintergrund-Erklärungen zu jedem Thema erweitert (z. B. Spring Boot, Dependency Injection, HTTP, Content Negotiation, Jackson, AJAX, Tests).

## Was die AI gemacht hat

- Das Starterprojekt entpackt und auf Gradle 9.7.1 und Spring Boot 4.1 aktualisiert (Java 25 ist installiert).
- Model, Repository, Service (Simulation, Warnstufen), Controller, Fehlerbehandlung, Sicherheit und OpenAPI implementiert.
- Den Webclient (HTML/CSS/jQuery) erstellt.
- 44 automatisierte Tests geschrieben und ausgeführt.
- Die Endpunkte mit curl und den Webclient im Browser geprüft. Die Screenshots wurden mit Microsoft Edge im Headless-Modus aufgenommen.
- README, Schritt-für-Schritt-Erklärung, Antworten auf die Fragestellungen mit Quellen und diese Datei geschrieben.

## Eigene Überprüfung

*Hier selbst ergänzen: Was hast du nachvollzogen, getestet oder geändert? Welche Teile kannst du im Abgabegespräch erklären?*
