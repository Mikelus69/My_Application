# TouchGrass – Übergabe

Stand: 22.12.2026. Diese Datei fasst zusammen, was jemand braucht, um in einem neuen Chat oder als neue Person nahtlos weiterzumachen. Sie wird bei jedem größeren Schritt aktualisiert.

**Für einen neuen Chat:** „Wir arbeiten an TouchGrass weiter. Lies zuerst `CLAUDE.md` und `docs/uebergabe.md`, dann machen wir mit dem ersten Punkt unter ‚Nächste Schritte‘ weiter.“

## Ziel

TouchGrass ist das IT-Projekt von Nils Appel und Michael Lafutkin für die Berufsschule. Es besteht aus einer Android-App, mit der man Sport erfasst, und einem eigenen Backend in der Cloud:

- Aktivitäten per Timer oder von Hand nachtragen, mit geschätzten kcal und Punkten
- Karte mit eigenen, Freunde- und öffentlichen Aktivitäten
- Achievements, Wochenziel, Serie, Leaderboard und Statistiken mit Diagrammen
- Freunde per Benutzername, Sichtbarkeit privat, Freunde oder öffentlich
- Ein Foto pro Aktivität aus Galerie oder Kamera, sichtbar für alle, die die Aktivität sehen dürfen
- Strecke per GPS und Schritte per Schrittzähler je nach Sportart, auch bei ausgeschaltetem Bildschirm, mit Kilometern und Schritten pro Woche und vier Achievements

Abzugeben sind die laufende App, eine Projektdokumentation und eine Präsentation.

## Stand in Kürze

- **Fertig und auf zwei Handys getestet:** das MVP aus Konten, Aktivitäten, Timer und Karte, Erfolgen, Statistik und Betrieb in der Cloud, dazu die Erweiterungen Freunde und Fotos.
- **Gebaut, erst kurz auf einem Handy getestet:** Strecke und Schritte (M9), zusammengeführt mit Michaels Änderung vom 01.12.: Screens laden ihre Daten gleichzeitig, die Sportarten einmal pro Start.
- **Gebaut, noch nicht auf den Handys getestet:** als Nachtrag zu M9 ein Hinweis im Timer, wenn der Energiesparmodus den Standort einschränkt, seit dem 22.12. als Popup. Laut einer Messung am 09.12. auf dem A34 war der Energiesparmodus die Ursache der ungenauen Strecke.
- **Gebaut, im Emulator geprüft:** Die Einstellungen sind eine Übersicht mit Unterseiten für Wochenziel, Körpergewicht und Passwort.
- **Gebaut, im Emulator geprüft:** Der Verlauf liegt seit dem 22.12. im Tab „➕ Aktivität“ statt im Profil und lässt sich dort über einen Griff mit Pfeil hochziehen.
- **Zwischen Freunden und Fotos dazugekommen:** Sportart-Auswahl mit Live-Suche, 25 Sportarten, Health-Check mit laufendem Commit, Tests der Wochengrenzen, App-Farben aus dem Logo. Michaels Speichern einer Aktivität in einer Transaktion vom 24.11. ist seit dem 08.12. per Pull Request in `master`.
- **Begonnen:** die Projektdokumentation für die Berufsschule und die Präsentation, deren Konzept und Folien stehen.
- **Tests:** 161 im Backend und 230 in der App, alle grün.

## Erledigt

| Meilenstein | Datum | Inhalt | Plan |
|---|---|---|---|
| M0 Grundgerüst | 20.10. | Ktor-Backend mit eingebettetem PostgreSQL, Flyway, Health-Endpunkt, App mit Navigation und Retrofit | `plans/2026-10-20-m0-grundgeruest.md` |
| M1 Konten | 20.10. | Registrieren, Login, Logout, Profil, Passwort ändern, Konto löschen, Login per JWT | `plans/2026-10-20-m1-konten.md` |
| M2 Aktivitäten | 21.10. | Sportarten, Formular, kcal und Punkte, Wochenziel-Bonus, Verlauf mit Filtern, Details, Löschen | `plans/2026-10-21-m2-aktivitaeten.md` |
| M3 Timer und Karte | 21.10. | Timer mit Pausen, Ortswahl, Karten-Tab mit Markern | `plans/2026-10-21-m3-timer-karte.md` |
| M4 Erfolge | 26.10. | Achievements, Wochenziel, Serie, Leaderboard | `plans/2026-10-26-m4-erfolge.md` |
| M5 Statistik und Feinschliff | 27.10. | Diagramme, leere und Fehlerzustände, Doku, Testcheckliste | `plans/2026-10-27-m5-statistik-feinschliff.md` |
| M6 Ab in die Cloud | 27.10. bis 02.11. | Backend als Docker-Dienst bei Render, Datenbank bei Neon, Hinweis beim Aufwachen des Servers | `plans/2026-10-27-m6-cloud.md` |
| M7 Freunde | 02.11. bis 03.11. | Anfragen per Benutzername, Sichtbarkeit Freunde, Leaderboard unter Freunden | `plans/2026-11-02-m7-freunde.md` |
| Sportart-Auswahl | 03.11. | Dropdown mit Live-Suche, Sportarten als Migration V7 | – |
| Health-Check | 03.11. | `/api/health` nennt den laufenden Commit | – |
| Zeitgrenzen | 04.11. | Tests für Zeitumstellung im März und Neujahr | – |
| Farben | 18.11. | eigenes Farbschema aus dem Logo statt Vorlagen-Lila | – |
| Entwurf Fotos | 18.11. | Entwurf fertig und abgestimmt | `specs/2026-11-18-fotos-design.md` |
| M8 Fotos | 18.11. bis 30.11. | Ein Foto pro Aktivität aus Galerie oder Kamera, verkleinert auf höchstens 512 Pixel, in der Datenbank, sichtbar in Details, Verlauf und Karte; nach der Gesamtprüfung nachgebessert, ein Foto wartet nach Netz- oder Serverfehlern auf „Foto erneut hochladen“ | `plans/2026-11-18-m8-fotos.md`, `plans/2026-11-25-m8-nachbesserung.md` |
| Transaktion beim Speichern | 23.11. (Commit 24.11., in `master` seit 08.12.) | Anlegen einer Aktivität als eine Transaktion mit Sperre auf die Person: Scheitert ein Schritt, bleibt nichts gespeichert, und kein Bonus wird doppelt vergeben | – |
| M9 Strecke und Schritte | 01.12. bis 02.12. | Strecke per GPS und Schritte per Schrittzähler je nach Sportart in einem Hintergrunddienst mit Benachrichtigung, Migration V9, Distanz und Schritte in Timer, Formular, Details, Karte und Statistik, die Distanz auch im Verlauf, vier neue Achievements; ohne eigenen Entwurf, die Entscheidungen stehen im Plan; nach der Gesamtprüfung nachgebessert: Karten-Fenster gibt die Karte frei, ein verspäteter Start des Dienstes zeichnet nicht weiter, Tests geschärft | `plans/2026-12-01-m9-strecke-schritte.md`, `plans/2026-12-02-m9-nachbesserung.md` |
| Hinweis zum Energiesparmodus | 09.12. bis 14.12. | Nachtrag zu M9 nach der Messung vom 09.12.: Schränkt der Energiesparmodus den Standort ein, zeigt der Timer bei einer Aufzeichnung mit Strecke „Im Energiesparmodus wird die Strecke ungenau, solange der Bildschirm aus ist.“ Beim Umschalten des Energiesparmodus erscheint und verschwindet der Hinweis sofort, solange der Timer zu sehen ist; Backend und API bleiben unverändert. Seit dem 22.12. ist der Hinweis ein Popup mit „OK“ statt einer Zeile unter km und Schritten | `specs/2026-12-09-hinweis-energiesparmodus-design.md`, `plans/2026-12-09-m9-hinweis-energiesparmodus.md` |
| Einstellungen mit Unterseiten | 15.12. | Übersicht mit den gespeicherten Werten in den Abschnitten Training und Konto, eigene Unterseiten für Wochenziel, Körpergewicht und Passwort, keine Emojis | `plans/2026-12-15-einstellungen-unterseiten.md` |

Die Pläne liegen unter `docs/superpowers/plans/`, die Entwürfe unter `docs/superpowers/specs/`.

## Architektur

- **App:** Kotlin mit Jetpack Compose und Material 3, Paket `de.touchgrass`. Retrofit und OkHttp für die API, DataStore für Token und Timer, MapLibre Compose für die Karte, Vico für die Diagramme, Coil für die Fotos. Strecke und Schritte zeichnet ein Foreground Service mit dem Standortdienst und dem Schrittzähler von Android auf und puffert sie in `track.json`.
- **Backend:** Kotlin mit Ktor 3.6, Exposed 1.6 und Flyway auf PostgreSQL, Login per JWT, als Docker-Image gebaut.
- **Betrieb:** Render (Dienst `touchgrass-backend`, Gratis-Tarif) und Neon (PostgreSQL, Gratis-Tarif), beide in Frankfurt. Die App spricht `https://touchgrass-backend-pfz7.onrender.com/api/` an. Lokal läuft das Backend mit eingebettetem PostgreSQL.
- **Vertrag:** `docs/api.md` beschreibt jeden Aufruf zwischen App und Backend.

## Entscheidungen und Begründungen

| Entscheidung | Begründung |
|---|---|
| Das Backend rechnet kcal, Punkte, Achievements, Serie und Leaderboard. | Eine Wahrheit für alle Geräte, die App bleibt schlank. |
| kcal und Punkte werden beim Anlegen gespeichert. | Ändert jemand später sein Gewicht, bleiben alte Werte richtig. |
| Den Wochenziel-Bonus bekommt die Aktivität, mit der das Ziel erreicht wird. Wird sie gelöscht, ist der Bonus dieser Woche meist weg. | Punkte werden beim Anlegen vergeben und nicht nachträglich neu verteilt. So entschieden am 01.12.2026. |
| Sportarten und Achievements stehen in der Datenbank. | Neue Sportarten kommen per Migration ohne App-Update. Bestehende Migrationen werden nie geändert, sonst startet das Backend wegen der Prüfsumme von Flyway nicht. |
| Alle Tages-, Wochen- und Monatsgrenzen gelten in Europe/Berlin, die Woche läuft von Montag bis Sonntag, eine Aktivität zählt an ihrem Starttag. | Schule und Nutzer sind in Deutschland. Zeitumstellung und Jahreswechsel sind getestet. |
| JWT gilt 30 Tage, ohne Refresh. 401 nur bei fehlendem oder ungültigem Token und beim falschen Login, Eingabefehler 400 mit Feldname, nur ein zu großes Foto 413 mit Feld `photo`. | Die App meldet bei 401 ab, ein Tippfehler darf das nicht auslösen. |
| Sichtbarkeit privat, Freunde oder öffentlich; die Regel steht nur an einer Stelle (`ActivityRepository`). | Karte, Details, Fotos und Strecken können nicht voneinander abweichen. |
| Eine Freundschaft ist eine Zeile pro Paar mit eindeutigem Index. | Doppelte oder gleichzeitige Anfragen sind ausgeschlossen. |
| Das Anlegen einer Aktivität ist eine Transaktion, die zuerst die Zeile der Person sperrt (READ COMMITTED). | Scheitert ein Schritt, bleibt nichts gespeichert. Ein gleichzeitiges zweites Anlegen wartet und vergibt keinen Bonus doppelt. |
| Render und Neon im Gratis-Tarif, Region Frankfurt. | Kostenlos und in Deutschland. Der Server schläft nach 15 Minuten ein, deshalb wartet die App bis zu zwei Minuten und zeigt einen Hinweis. |
| Geheimnisse (`DB_URL`, `JWT_SECRET`) nur bei Render, nie im Git. | Das Repository ist für mehrere Personen zugänglich. |
| `/api/health` nennt den laufenden Commit. | Damit lässt sich prüfen, ob Render den gepushten Stand wirklich gebaut hat. |
| Die App bleibt bei Kotlin 2.2.10, Bibliotheken werden passend festgelegt (Vico 2.3.6, MapLibre Compose 0.12.1, Coil 3.3.0). | Das Android Gradle Plugin 9.2.1 gibt Kotlin 2.2.10 vor, neuere Bibliotheksversionen brauchen ein neueres Kotlin. |
| Sportart-Auswahl als Dropdown mit Live-Suche, deutsche Sortierung, Umlaute und ß egal. | 25 Sportarten passen nicht mehr in eine einfache Liste. |
| Eigenes Material-3-Farbschema („Tonal Spot“) aus dem Limettengrün `#ADF224` des Logos, keine Farben vom Hintergrundbild. | Die App sieht auf jedem Handy gleich aus und passt zum Logo. Alle Texte haben mindestens 6:1 Kontrast. |
| Fotos: in der Datenbank statt im Ordner, höchstens 512 Pixel und 200 KB, ein Foto pro Aktivität. | Render löscht Dateien bei jedem Neustart. Neon hat 1 GB, das reicht für über 5.000 Fotos. |
| Fotos lädt Coil über den OkHttp-Client der App mit eigener Warteschlange, die Adresse endet auf `?v=` mit der `photoVersion`. | Das Login geht mit. Der Client hängt das Token an jede Anfrage und meldet bei jedem 401 ab, deshalb lädt Coil nur Adressen des eigenen Servers. Coil prüft gespeicherte Bilder nie neu, deshalb bekommt jedes neue Foto eine neue Adresse. Abmelden leert den Bildzwischenspeicher. |
| Ein Foto, das nach dem Anlegen der Aktivität nicht hochgeladen werden konnte, wartet auf „Foto erneut hochladen“: nach Netz- und Serverfehlern und nach einem abgebrochenen Hochladen, nicht nach einer Ablehnung durch den Server. Abmelden löscht es. | Ein Foto aus der Kamera liegt sonst nirgends. Lehnt der Server ein Foto ab, hilft ein neuer Versuch nicht. |
| Fotos behalten ihr Seitenverhältnis. Details, Karte und Formular zeigen das ganze Foto im Rahmen 4:3, nur das Vorschaubild im Verlauf ist quadratisch beschnitten. | Vom Foto geht nichts verloren. Am 01.12. bestätigt, nachdem ein Foto im Format von etwa 16:9 im Test nicht quadratisch wurde. |
| Unter Android 8.0 und 8.1 liest die App Fotos über `BitmapFactory` und dreht sie selbst nach der EXIF-Angabe. Diesen Weg hat niemand auf einem Gerät geprüft. | Diese rund neun Jahre alten Versionen hält das Team für kaum noch verbreitet, ein eigener Test lohnt den Aufwand nicht (Entscheidung vom 01.12.). |
| Strecke und Schritte zeichnet ein Foreground Service mit dauerhafter Benachrichtigung auf, auch bei ausgeschaltetem Bildschirm. Den Timer selbst rechnet die App weiter ohne Dienst aus den gespeicherten Zeitpunkten. | Ohne Dienst bekommt eine App im Hintergrund nur wenige Standorte pro Stunde, und der Schrittzähler zählt nur, solange eine App bei ihm angemeldet ist. |
| Standort über den `LocationManager` von Android, Schritte über `Sensor.TYPE_STEP_COUNTER`, ohne Google-Play-Dienste, ohne Health Connect und ohne neue Bibliothek. | Keine weitere Abhängigkeit, und die Bibliotheken bleiben passend zu Kotlin 2.2.10. |
| Welche Sportart Strecke und Schritte aufzeichnet, steht per Migration in `sport_types`: Gehen, Joggen, Wandern und Golf beides, Radfahren, Reiten, Rudern und Skifahren nur die Strecke. Es gibt keine Schalter, nachgetragene Aktivitäten haben nie Strecke oder Schritte. | Eine andere Zuordnung braucht nur eine neue Migration, kein App-Update. |
| Die Strecke geht mit `POST /api/activities` mit. Das Backend prüft sie, rechnet die Distanz und speichert sie als JSON-Text in `activity_routes`, eine Zeile je Aktivität. Danach lässt sie sich nicht mehr ändern. | Rund fünfmal kleiner als eine Zeile je Punkt, ein Lesezugriff je Aktivität, die Statistik nutzt `distance_m`. Aktivitäten bleiben unveränderlich. |
| Punkte, kcal, Wochenziel und Leaderboard zählen weiter nur die Dauer. Strecke und Schritte zählen für „Kilometer pro Woche“, „Schritte pro Woche“ und vier Achievements. | So entschieden am 01.12.2026. Die Wertung bleibt für Sportarten ohne Aufzeichnung gleich. |
| Während der Aufzeichnung puffert die App Punkte und Schritte in `noBackupFilesDir/track.json`. Gelöscht wird die Datei nach erfolgreichem Speichern, bei „Verwerfen“ und beim Abmelden. | Die Aufzeichnung übersteht App-Ende und Prozess-Tod, und ein gescheitertes Speichern verliert nichts, außer ein 401 meldet die App dabei ab. |
| Punkte der Strecke mit mehr als 10 m Ungenauigkeit verwirft die App, ebenso Punkte weniger als 5 m neben dem letzten behaltenen. | Beim ersten Test am 02.12. wich die Strecke mit der anfänglichen Grenze von 25 m stellenweise deutlich vom Weg ab. Entscheidung des Teams vom 02.12.2026. |
| Schaltet der Energiesparmodus den Standort bei ausgeschaltetem Bildschirm ab oder drosselt ihn, zeigt der Timer bei einer Aufzeichnung mit Strecke einen Hinweis, unter Android 8 bei jedem Energiesparmodus. Der Filter der Strecke bleibt. | Laut der Messung vom 09.12. lag die ungenaue Strecke am Energiesparmodus: Mit ihm war das GPS bei ausgeschaltetem Bildschirm aus, ohne ihn folgte die Strecke mit dem bisherigen Filter dem Weg. Nimmt der Energiesparmodus nur Apps im Hintergrund den Standort, trifft das die Aufzeichnung nicht, sie läuft als Foreground Service. Unter Android 8 gibt es die Abfrage des Modus nicht. |
| Für M9 kommt erst das Backend in die Cloud, dann die App auf die Handys. | Mit einem alten Backend fehlen in `/sports` die Kennzeichen, und die neue App zeichnet weder Strecke noch Schritte auf; neue Felder würde es mit 400 „Ungültige Anfrage.“ ablehnen. Alte Apps laufen mit dem neuen Backend weiter. |
| M9 hat keinen eigenen Entwurf. Alle Entscheidungen stehen im Plan `plans/2026-12-01-m9-strecke-schritte.md`, den Stand beschreibt der Hauptentwurf. | Wunsch des Teams vom 01.12.2026. |
| Arbeitsweise: Entwurf, Plan, Umsetzung mit Tests zuerst, ein Commit pro Aufgabe, alles direkt auf `master`. Gepusht wird von Hand. | Kleine, nachvollziehbare Schritte. Jeder Push mit Änderungen unter `backend/` löst einen Deploy aus, das soll bewusst geschehen. |

## Offene Punkte

- **Projektdokumentation:** Markdown unter `docs/projektdoku/`. Kapitel 1 bis 7 sind geschrieben, gegen die Quellen geprüft und auf rund 5.000 Wörter gekürzt; Projekttagebuch und Vorgaben der Berufsschule Lauingen liegen daneben. Offen sind die Platzhalter in eckigen Klammern (Lehrkraft, Termine, Screenshots, Kosten, Arbeitsstunden, Gründe für einige Technikentscheidungen, Testprotokoll), die Klärung mit der Lehrkraft, wie der KI-Einsatz anzugeben ist, und die Übertragung nach Word und PDF mit den Diagrammen als Bilder.
- **Strecke und Schritte (M9):** gebaut, automatisch getestet und am 02.12.2026 bis `97b241c` gepusht. Seitdem führt Render das neue Backend aus, inzwischen mit `278784c` (siehe „Änderungen von Michael“), und Flyway hat V9 bei Neon eingespielt. Jetzt auf dem A34 die Messdatei löschen (siehe „Nächste Schritte“), dann die neue App auf beide Handys bringen und danach den Abschnitt „9. Strecke und Schritte“ der Testcheckliste mit zwei Handys durchgehen, darin auch den neuen Prüfpunkt zum Energiesparmodus, denn den Empfänger für Umstellungen des Energiesparmodus und die Abfrage des `PowerManager` prüft kein automatischer Test. Beim ersten kurzen Test am 02.12. mit zwei Strecken auf dem A34 wirkte der Schrittzähler ziemlich genau, die Benachrichtigung erschien, und das Karten-Fenster zeigte die Strecke; die Strecke wich aber stellenweise deutlich vom Weg ab, deshalb wurde die Grenze für ungenaue Punkte auf 10 m gesenkt. Als Ursache fand eine Messung am 09.12. auf demselben Handy den Energiesparmodus: Er schaltete das GPS ab, solange der Bildschirm aus war, und die App bekam nur Punkte aus WLAN und Mobilfunk, im Median 30 m ungenau. Ohne Energiesparmodus folgte die Strecke dem Weg. Die Messdaten enthalten echte Orte und liegen nur lokal, nicht im Repo. Schränkt der Energiesparmodus den Standort ein, zeigt der Timer jetzt einen Hinweis, bei Akku „Eingeschränkt“ und bei ausgeschaltetem Standort weiterhin keinen. Zwei Ungenauigkeiten bleiben: Am Start kann die Strecke einen kurzen falschen Strich haben; beim Gang draußen ohne Energiesparmodus lagen die ersten drei Punkte, die der Filter behielt, 20 bis 29 m neben dem GPS, ab etwa 30 Sekunden nach dem Start waren es weniger als 2 m. Langes Stehen erhöht die Distanz, weil die Punkte um einige Meter wandern und jeder Sprung über 5 m zählt; bei diesem Gang speicherte die App 306 m, laut dem Tempo des GPS waren es etwa 160 m. Beim vollständigen Test mit ausgeschaltetem Energiesparmodus darauf achten, ob die Strecke dem Weg folgt und ob unter Bäumen oder zwischen Häusern Lücken entstehen. Ein seltener Randfall bleibt: Endet die App genau beim Pausieren oder Stoppen, kann nach dem nächsten Öffnen der Timer laufen, ohne dass etwas aufgezeichnet wird; „⏸ Pause“ und „▶ Weiter“ beheben das. Außerdem einmal von Hand prüfen und im Projekttagebuch festhalten, was weder Tests noch Testcheckliste abdecken:
  - Neustart des Handys während der Aufzeichnung: Nach dem Öffnen von TouchGrass ist die Benachrichtigung wieder da, die Strecke hat eine Lücke, und die Schritte zählen ab dem neuen Stand weiter.
  - Samsung mit Akku „Eingeschränkt“ (Einstellungen → Apps → TouchGrass → Akku), Energiesparmodus aus: zehn Minuten mit ausgeschaltetem Bildschirm gehen und notieren, ob die Strecke Lücken hat. Dann mit „Nicht eingeschränkt“ wiederholen.
  - Standort am Handy ausgeschaltet: „🚶 Gehen“ starten → kein Absturz, der Timer läuft, die Schritte zählen, eine Strecke entsteht nicht.
  - Weiter und Stopp: In der Pause „▶ Weiter“ und „⏹ Stopp“ mit zwei Fingern fast gleichzeitig tippen, einmal mit „▶ Weiter“ zuerst und einmal mit „⏹ Stopp“ zuerst. Danach steht keine Benachrichtigung mehr da, und die gespeicherte Strecke endet am Stopp-Punkt. Ebenso „▶ Weiter“ und gleich danach „⏸ Pause“, sobald der Knopf wechselt: Die Benachrichtigung verschwindet.
  - TouchGrass während der Aufzeichnung aus den letzten Apps wischen und über die Benachrichtigung wieder öffnen: Der Timer erscheint und läuft, es gibt genau eine Benachrichtigung, Distanz und Schritte steigen weiter. Danach TouchGrass mit „Zurück“ verlassen und über „Zuletzt verwendet“ öffnen: Jetzt erscheint die Karte, nicht der Timer. Am deutlichsten zeigt das ein Emulator mit Android 11.
  - Fenster der Karte ohne Netz: 🗺️ Karte öffnen, dann den Flugmodus einschalten und einen Marker mit Strecke antippen → statt der Karte steht „Strecke konnte nicht geladen werden.“ in roter Schrift, die Angaben darunter stehen trotzdem da. Danach den Flugmodus ausschalten.
  - Karten-Fenster: Denselben Marker mit Strecke fünfmal öffnen und schließen, einmal davon schon, solange die graue Fläche steht. Im Profiler von Android Studio (Threads) bleibt höchstens ein Thread „TextureViewRenderer“. Die Karte im Formular (`LocationPicker`, TextureView) und vermutlich die Hauptkarte geben ihre MapView beim Verlassen nach demselben Muster nicht frei; das liegt außerhalb von M9.
  - Langsames Netz: Die Details einer langen Strecke öffnen (im Emulator unter **⋮ (Extended Controls) → Cellular** das Netz „EDGE“ wählen). Die Karte zeigt zuerst den Start bei Zoom 14 und nach dem Laden die ganze Strecke. Nur notieren, ob das stört.
  - Während der Aufzeichnung liegt im Device Explorer von Android Studio `/data/data/de.touchgrass/no_backup/track.json`. Nach „Speichern“, nach „Verwerfen“ und nach „Abmelden“ fehlt die Datei.
  - Einstellungen des Handys → Apps → TouchGrass → Benachrichtigungen: Der Kanal heißt „Aufzeichnung“, die Benachrichtigung kommt ohne Ton.
  - Hat eines der Handys keinen Schrittzähler, zeigt der Timer bei „🚶 Gehen“ „Dieses Handy hat keinen Schrittzähler.“, und die App fragt nicht nach „Körperliche Aktivität“.
  - Android 10 bis 13: Falls ein solches Handy da ist, „🚶 Gehen“ nur mit „Körperliche Aktivität“ und ohne genauen Standort starten. Die Benachrichtigung erscheint, und die Schritte zählen.
- **Präsentation:** Das Konzept steht in `docs/projektdoku/praesentation.md`: 20 Minuten, das Team stellt TouchGrass einer Familie oder einem Freundeskreis vor, die Redezeit ist etwa hälftig, die Vorführung läuft live mit zwei Handys, und ein eigener Teil stellt den Einsatz von KI dar. Die Folien liegen als `docs/projektdoku/praesentation.pptx` mit Sprechernotizen und als PDF im Repo, gebaut aus `docs/projektdoku/folien/folien.md`, mit Inhaltsverzeichnis und einer Leiste, die auf jeder Folie den laufenden Teil zeigt. Offen sind die Punkte unter „Vor der Präsentation zu klären“, darunter die Aufteilung von Doku und Präsentation in Doku 4.4 (die Anteile an Commits und Code stehen dort schon in Tab. 7), die Platzhalter in den Folien, die Generalprobe und das Video für Plan B.
- **Änderungen von Michael:** `Mic-JoinedTransaction`, `Mic-TabTransition` und `Mic-TimeWheel` kamen am 08.12. per Pull Request in `master` (Speichern in einer Transaktion, Screens ohne Überblendung, Uhrzeit mit Scrollrädern). Am 09.12. folgten zwei Commits: Material 3 steht fest auf Deutsch, und die Maßstabsleiste der Karte zeigt immer Kilometer. Am 15.12. kamen die Einstellungen als Übersicht mit Unterseiten dazu (Entwurf, Plan und vier Aufgaben). Render läuft mit `278784c`, das Backend ist seit `ac3f453` unverändert.

## Nächste Schritte

1. Auf dem A34 zuerst die Messdatei löschen, sie enthält echte Orte: mit dem A34 als einzigem Gerät am USB-Kabel in PowerShell `& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" shell run-as de.touchgrass rm files/track-diag.csv` ausführen. Dann beide Handys mit der neuen App aktualisieren, auf dem A34 ersetzt sie die Messversion (das Backend mit M9 läuft seit dem Push vom 02.12., für den Hinweis zum Energiesparmodus bleibt es unverändert). Danach den neuen Prüfpunkt zum Energiesparmodus, den übrigen Abschnitt „9. Strecke und Schritte“ der Testcheckliste mit beiden Handys sowie die Prüfungen von Hand unter „Offene Punkte“ durchgehen. Erst danach die Angaben zur Strecke in Doku Tab. 1 und 7.1 und auf den Folien 7 und 13 mit dem Ergebnis nachziehen, dabei auch diese Punkte aus der Prüfung vom 14.12.2026:
   - Die Aussage „im Energiesparmodus wird die Strecke ungenau“ steht ohne Einschränkung in Doku Tab. 1, im Konzept (Soll-Ist und Fazit), auf Folie 7 (Titel und Notizen) und in den Notizen von Folie 13. Genauer ist „kann … ungenau werden“: Ab Android 9 behält die Aufzeichnung als Vordergrunddienst den Standort, wenn der Energiesparmodus ihn nur Apps im Hintergrund nimmt. Im Fazit „nur“ durch „vor allem“ ersetzen, denn der Strich am Start und langes Stehen bleiben auch ohne Energiesparmodus.
   - Abb. 3 der Doku und der Zeitraum „vom 20.10. bis 02.12.“ im Konzept (Vorgehen), in den Notizen von Folie 8 und im Titel der Reservefolie R5 zeigen den Nachtrag zu M9 vom 09. bis 14.12. und die Einstellungen mit Unterseiten vom 15.12. noch nicht.
   - Die Einstellungen mit Unterseiten sind nur im Emulator geprüft, das Gewicht dort nicht gespeichert: Abschnitt 1 und 10 der Testcheckliste auf beiden Handys durchgehen.
   - Den ersten Test vom 02.12. und die Messung vom 09.12. als Testläufe in Doku 5.4 beschreiben und in 7.1 nur das Ergebnis nennen (Vorgaben: Testläufe unter Durchführung, Fazit ohne Wiederholung). Neue Zeilen in der Doku verschieben Quellen der Folien: danach `folien.md` nachziehen und `bauen.ps1` und `pruefen.ps1 -MitDeck` nacheinander laufen lassen.
   - Punkt 1 unter „Vor der Präsentation zu klären“ im Konzept nennt dafür bisher nur die Teile 6 und 7.
2. Präsentation: die Punkte unter „Vor der Präsentation zu klären“ im Konzept `docs/projektdoku/praesentation.md` abarbeiten, dabei die Platzhalter der Folien füllen, und die Generalprobe machen.
3. Projektdokumentation bis zur Abgabe ausbauen (laut Teams voraussichtlich am 22.01.2027): Platzhalter füllen, mit der Lehrkraft den KI-Einsatz klären, nach Word und PDF übertragen.

## Relevante Dateien

| Datei | Inhalt |
|---|---|
| `CLAUDE.md` | Arbeitsregeln für Claude in diesem Repository |
| `docs/superpowers/specs/2026-10-20-touchgrass-design.md` | Hauptentwurf, beschreibt immer den aktuellen Stand |
| `docs/superpowers/specs/2026-11-02-freunde-design.md` | Entwurf Freunde |
| `docs/superpowers/specs/2026-11-18-fotos-design.md` | Entwurf Fotos |
| `docs/superpowers/specs/2026-12-09-hinweis-energiesparmodus-design.md` | Entwurf Hinweis zum Energiesparmodus, Nachtrag zu M9, mit dem Befund der Messung vom 09.12. |
| `docs/superpowers/specs/2026-12-15-einstellungen-unterseiten-design.md` | Entwurf Einstellungen mit Unterseiten |
| `docs/superpowers/plans/` | Umsetzungspläne M0 bis M9 |
| `docs/superpowers/plans/2026-12-01-m9-strecke-schritte.md` | Plan M9 Strecke und Schritte mit allen Entscheidungen dazu, einen eigenen Entwurf gibt es nicht |
| `docs/superpowers/plans/2026-12-02-m9-nachbesserung.md` | Plan der Nachbesserung M9 nach der Gesamtprüfung |
| `docs/superpowers/plans/2026-12-08-folien.md` | Plan für die Folien der Präsentation |
| `docs/superpowers/plans/2026-12-09-m9-hinweis-energiesparmodus.md` | Plan Hinweis zum Energiesparmodus, Nachtrag zu M9 |
| `docs/superpowers/plans/2026-12-15-einstellungen-unterseiten.md` | Plan Einstellungen mit Unterseiten |
| `docs/api.md` | API-Vertrag zwischen App und Backend |
| `docs/testcheckliste.md` | Test von Hand mit zwei Handys |
| `docs/projektdoku/dokumentation.md` | Projektdokumentation für die Berufsschule, gegliedert nach dem Leitfaden |
| `docs/projektdoku/vorgaben.md` | Vorgaben der Schule: Termine, Umfang, Aufbau, Zitate, Formatierung, Sprache, Bewertung |
| `docs/projektdoku/projekttagebuch.md` | Projekttagebuch für die Berufsschul-Doku, ein Eintrag pro Arbeitstag |
| `docs/projektdoku/praesentation.md` | Konzept der Präsentation: Ablauf, Vorführung, Vorbereitung und Plan B |
| `docs/projektdoku/praesentation.pptx`, `docs/projektdoku/praesentation.pdf` | Folien der Präsentation mit Sprechernotizen, gebaut aus `docs/projektdoku/folien/` |
| `docs/projektdoku/folien/` | `folien.md` mit Inhalt und Notizen jeder Folie, dazu die Skripte `lesen.ps1`, `pruefen.ps1`, `gestalten.ps1` und `bauen.ps1` |
| `README.md` | Starten, Cloud, App auf andere Handys bringen, Datenschutz, Berechtigungen, Bewusste Grenzen |
| `backend/src/main/kotlin/de/touchgrass/` | Backend: `Application.kt`, `routes/`, je Bereich ein Paket, Rechenregeln in `logic/` |
| `backend/src/main/resources/db/migration/` | Flyway-Migrationen V1 bis V9 |
| `backend/Dockerfile`, `render.yaml` | Bau und Betrieb bei Render |
| `app/src/main/java/de/touchgrass/` | App: `data/` (API, Login, Timer, wartende Fotos, Aufzeichnung), `recording/` (Hintergrunddienst für Strecke und Schritte), `ui/` (Screens), `ui/photo/` (Fotos auswählen und verkleinern), `ui/theme/` (Farben) |
| `gradle/libs.versions.toml`, `backend/gradle/libs.versions.toml` | Versionen der Bibliotheken |
| `docs/logo.webp` | Logo |

## Abläufe

- **Tests:** im Ordner `backend` `.\gradlew.bat test`, im Wurzelordner `.\gradlew.bat testDebugUnitTest` für die App.
- **Backend lokal und App gegen das lokale Backend:** siehe README, Abschnitte „Backend lokal starten“ und „App starten“.
- **Auslieferung:** Push auf `master`. Ändert der Push etwas unter `backend/`, baut Render von selbst neu, das klappt seit dem 04.11. Danach `https://touchgrass-backend-pfz7.onrender.com/api/health` aufrufen: `commit` muss der gepushte sein, sonst bei Render „Manual Deploy → Deploy latest commit“. Bringt ein Meilenstein neue Felder der API, kommt die neue App erst danach auf die Handys, weil ein altes Backend unbekannte Felder mit 400 ablehnt.
- **App auf andere Handys:** README, Abschnitt „App auf andere Handys bringen“.
- **Fehler bei Fotos suchen:** Warum ein Foto nicht lesbar war oder das Leeren des Bildzwischenspeichers scheiterte, schreibt die App mit dem Tag `TouchGrass` ins Log von Android, in Android Studio im Fenster Logcat.
- **Fehler bei der Aufzeichnung suchen:** Kann Android den Hintergrunddienst nicht starten oder die App `track.json` nicht schreiben, steht das ebenfalls mit dem Tag `TouchGrass` im Log. Die laufende Aufzeichnung liegt im Device Explorer von Android Studio unter `/data/data/de.touchgrass/no_backup/track.json`.
- **Auf Nils’ Rechner:** Gradle läuft dort nur im Terminal-Panel der Claude-App, der Emulator ist unzuverlässig, getestet wird auf einem Samsung Galaxy A34.
- **Folien der Präsentation:** nach einer Änderung an `docs/projektdoku/folien/folien.md` im Wurzelordner `powershell -NoProfile -ExecutionPolicy Bypass -File docs\projektdoku\folien\bauen.ps1` und danach `powershell -NoProfile -ExecutionPolicy Bypass -File docs\projektdoku\folien\pruefen.ps1 -MitDeck` ausführen, siehe Konzept, Abschnitt „Folien“. Beide Skripte brauchen das installierte PowerPoint, `pruefen.ps1` öffnet die PPTX, sobald sie existiert.
- **Wissensgraph:** `graphify-out/` ist ein lokaler Wissensgraph des Codes, nicht im Git. Neu erzeugen mit `/graphify --update`.
