# M9 Strecke und Schritte – Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Der Timer zeichnet je nach Sportart die Strecke per GPS und die Schritte per Schrittzähler auf, auch bei ausgeschaltetem Bildschirm, und schickt beides beim Speichern mit. Die Strecke ist sichtbar wie die Aktivität, in den eigenen Details und im Karten-Fenster. Distanz und Schritte stehen in Timer, Formular, Details, Karten-Fenster, Verlauf und Statistik und zählen für vier neue Achievements. Punkte, kcal, Wochenziel und Leaderboard bleiben bei der Dauer.

**Architecture:** Die Migration V9 bringt die Kennzeichen `sport_types.tracks_route` und `counts_steps`, die Spalten `activities.distance_m` und `activities.steps`, die Tabelle `activity_routes` (Strecke als JSON-Text) und vier Achievements mit den neuen Regeltypen `TOTAL_DISTANCE_KM` und `TOTAL_STEPS`. `POST /api/activities` nimmt `route` und `steps` an, prüft sie, rechnet die Distanz nach Haversine und speichert Aktivität und Strecke in einer Transaktion; danach vergibt `AchievementService` wie bisher die Achievements. `GET /api/activities/{id}/route` liefert die Strecke über die vorhandene Bedingung `visibleTo`, `GET /api/stats` zusätzlich Meter und Schritte pro Woche. In der App rechnet die reine Klasse `Track` (Filter, Abschnitte, Pause, Schritte, Distanz), `TrackStore` hält sie in `noBackupFilesDir/track.json`. Der Foreground Service `RecordingService` (Typ `location|health`) liest den Standort über `LocationManagerCompat` und die Schritte über `Sensor.TYPE_STEP_COUNTER` und schreibt in den `TrackStore`. `TimerViewModel` steuert ihn über das Interface `Recorder` (Android: `AndroidRecorder`), `RecordViewModel` schickt `route` und `steps` beim Speichern mit. Details und Karten-Fenster laden die Strecke nach und zeigen sie mit `RouteSection` (MapLibre `LineLayer`).

**Tech Stack:** Ktor 3.6, Exposed 1.6, Flyway, PostgreSQL, kotlinx.serialization; Jetpack Compose, Retrofit, androidx.core 1.19.0 (`ServiceCompat`, `LocationManagerCompat`, `LocationRequestCompat`, `NotificationCompat`, `NotificationManagerCompat`), `SensorManager`, MapLibre Compose 0.12.1 (`LineLayer`, `CircleLayer`, `CameraState.animateTo(BoundingBox)`, `GestureOptions.AllDisabled`), spatialk geojson 0.6.1, Vico 2.3.6. Keine neue Bibliothek.

**Grundlage:** die Entscheidungen des Users vom 01.12.2026, vollständig im Abschnitt „Entscheidungen“. Einen eigenen Entwurf unter `docs/superpowers/specs/` gibt es auf Wunsch des Users nicht, dieser Plan ist verbindlich. Task 11 überträgt den Stand in den Hauptentwurf.

## Global Constraints

- Alle Commits direkt auf `master`, keine Branches, nicht pushen. Gepusht wird nur vom User, erst nach Task 11.
- Commit-Nachrichten auf Deutsch, als zweites `-m "Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"`, `git add` mit der Liste aller Dateien der Aufgabe.
- Jede Aufgabe ergänzt im selben Commit genau einen Punkt im Projekttagebuch `docs/projektdoku/projekttagebuch.md`, Text wörtlich aus der Aufgabe, als letzte Zeile unter dem Abschnitt des Arbeitstags.
- Kein Entwurf unter `docs/superpowers/specs/`. Dieser Plan enthält alle Entscheidungen, Task 11 schreibt sie in den Hauptentwurf.
- `docs/api.md` wird vor jeder Änderung an der API angepasst, für ganz M9 in Task 1.
- Bestehende Migrationen `V1__` bis `V8__` werden nie geändert. Neu ist nur `backend/src/main/resources/db/migration/V9__strecke_schritte.sql`, eine Migration für ganz M9.
- Fehler: Eingabefehler 400 `VALIDATION_ERROR` mit `field` `route` bzw. `steps`. 401 nur bei fehlendem oder ungültigem Token und beim falschen Login. 413 nur für ein zu großes Foto. Eine Strecke, die man nicht sehen darf, ergibt 404 `NOT_FOUND` „Strecke nicht gefunden.“, nie 401.
- Die Sichtbarkeitsregel steht nur in `visibleTo` im `ActivityRepository`. Die Strecke folgt der Sichtbarkeit ihrer Aktivität (privat, Freunde, öffentlich).
- Alle Wochengrenzen der Statistik in Europe/Berlin über `BerlinTime`, eine Aktivität zählt an ihrem Starttag.
- Punkte, kcal, Wochenziel, Serie und Leaderboard rechnen weiter nur mit der Dauer.
- Grenzen der Strecke: höchstens 20.000 Punkte (`20_000`), jeder Abschnitt mindestens 2 Punkte, Breite −90…90, Länge −180…180. Schritte 0…300.000 (`300_000`).
- Messung: Standort alle 5 Sekunden (`5_000L` ms). Verworfen werden Punkte mit mehr als 25 m Ungenauigkeit (`25f`) und Punkte weniger als 5 m (`5.0`) neben dem letzten behaltenen.
- Distanz: Haversine mit Erdradius 6.371.000 m (`6_371_000.0`), Abschnitte nicht verbunden, mit `Math.round` auf ganze Meter gerundet, höchstens `Int.MAX_VALUE`. Backend und App rechnen mit derselben Formel: Beide begrenzen `sqrt(a)` auf höchstens 1 und kappen die Summe vor `toInt()` mit `coerceAtMost(Int.MAX_VALUE.toLong())`, sonst ergäbe eine manipulierte Strecke eine negative oder falsche Distanz; bei echten Aufzeichnungen ändert beides nichts. Summen über mehrere Aktivitäten (Achievements, Statistik) laufen als `Long` und werden ebenfalls bei `Int.MAX_VALUE` gekappt.
- Keine neue Bibliothek, keine Google-Play-Dienste, kein Health Connect. Die App bleibt bei Kotlin 2.2.10, MapLibre Compose 0.12.1, spatialk geojson 0.6.1, Vico 2.3.6, Coil 3.3.0, androidx.core 1.19.0, minSdk 26, targetSdk 36, compileSdk 37.1.
- Neue Berechtigungen nur `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_LOCATION`, `FOREGROUND_SERVICE_HEALTH`, `ACTIVITY_RECOGNITION` und `POST_NOTIFICATIONS`. Kein `ACCESS_BACKGROUND_LOCATION`, kein `WAKE_LOCK`, kein `HIGH_SAMPLING_RATE_SENSORS`.
- Logging (`android.util.Log`, Tag `TouchGrass`) nur in Klassen, die in keinem JVM-Test laufen.
- In Code, den JVM-Tests laden, kein `Build.VERSION.SDK_INT` (im Test 0) und kein `CartesianValueFormatter` von Vico (sein Companion legt einen `android.util.LruCache` an).
- Testnamen deutsch in Backticks, Code englisch, UI-Texte deutsch und wörtlich wie im Schnittstellenvertrag, wenig Kommentare: eine Begründung an genau einer Stelle.
- Testzahlen beim Schreiben des Plans: Backend 140, App 152. Nach Task 10: Backend 159, App 196. Danach kamen ein Test aus der Nachbesserung M9 und acht aus Michaels parallelem Laden dazu. Vor und nach Task 11: Backend 159, App 205.

## Entscheidungen

Alles aus den Entscheidungen des Users vom 01.12.2026, dazu die Festlegungen dieses Plans. Festlegungen, die nicht vom User stammen, tragen den Vermerk **Festlegung im Plan**.

### Grundsätze

- **Zuschnitt:** ein Meilenstein M9 für GPS-Tracking und Schrittzähler, ein Plan. Erst das Fundament und die Strecke, die Schritte sind kleinere Ergänzungen.
- **Hintergrund:** Ein Foreground Service zeichnet auf, auch bei ausgeschaltetem Bildschirm, mit dauerhafter Benachrichtigung. Die bisherige Festlegung „Timer ohne Foreground Service“ entfällt.
- **Datenquellen, Bordmittel von Android:** Standort über `android.location.LocationManager` (über `LocationManagerCompat`), ab API 31 `FUSED_PROVIDER`, sonst `GPS_PROVIDER`. Schritte über `Sensor.TYPE_STEP_COUNTER`. Keine Google-Play-Dienste, keine neue Bibliothek. Hat ein Handy keinen Schrittzähler, gibt es dort keine Schritte. **Festlegung im Plan:** `FUSED_PROVIDER` nimmt der Dienst nur, wenn `LocationManagerCompat.hasProvider` ihn meldet, sonst auch ab API 31 `GPS_PROVIDER`.
- **Sichtbarkeit:** Die Strecke sieht, wer die Aktivität sehen darf (privat, Freunde, öffentlich). Es gilt dieselbe Bedingung `visibleTo` im `ActivityRepository`.
- **Anzeige:** eigene Details und das Karten-Fenster (Bottom Sheet eines angetippten Markers auf der Hauptkarte). Der Verlauf zeigt die Distanz.
- **Wertung:** Punkte, kcal, Wochenziel und Leaderboard zählen weiter nur die Dauer. Neu sind „Kilometer pro Woche“ und „Schritte pro Woche“ in der Statistik und vier Achievements.
- **Wann aufgezeichnet wird:** automatisch je Sportart, mit fester Zuordnung per Migration. Es gibt keine Schalter. Nachgetragene Aktivitäten haben nie Strecke oder Schritte.
- **Live im Timer:** Zeit, Distanz und Schritte.
- **Ansatz:** Alles geht beim Speichern mit `POST /api/activities`. Während der Aufzeichnung puffert die App in einer Datei auf dem Handy. Das Backend rechnet die Distanz aus den Punkten und vergibt Achievements beim Anlegen. Aktivitäten bleiben unveränderlich, die Strecke lässt sich nach dem Speichern nicht mehr ändern.

### Sportarten und Achievements

Zuordnung der 25 Sportarten in V9 (später per weiterer Migration änderbar):

| Aufzeichnung | `tracks_route` | `counts_steps` | Sportarten (Code) |
|---|---|---|---|
| Strecke und Schritte | TRUE | TRUE | WALKING (🚶 Gehen), RUNNING (🏃 Joggen), HIKING (🥾 Wandern), GOLFING (⛳ Golf) |
| nur Strecke | TRUE | FALSE | CYCLING (🚴 Radfahren), HORSE_RIDING (🏇 Reiten), ROWING (🚣 Rudern), SKIING (⛷️ Skifahren) |
| nichts | FALSE | FALSE | die übrigen 17: SWIMMING, FOOTBALL, BASKETBALL, STRENGTH, BADMINTON, HOCKEY, BASEBALL, BOXING, CLIMBING, DIVING, FISHING, MARTIAL_ARTS, SURFING, TABLE_TENNIS, TENNIS, VOLLEYBALL, YOGA |

Vier neue Achievements, Summe über alle Aktivitäten:

| Code | Emoji | Name | Beschreibung | Regeltyp | Schwelle |
|---|---|---|---|---|---|
| `DISTANCE_10` | 🗺️ | Unterwegs | 10 km mit aufgezeichneter Strecke | `TOTAL_DISTANCE_KM` | 10 |
| `DISTANCE_100` | 🛣️ | Hundert Kilometer | 100 km mit aufgezeichneter Strecke | `TOTAL_DISTANCE_KM` | 100 |
| `STEPS_10000` | 👟 | Zehntausend Schritte | 10.000 Schritte gezählt | `TOTAL_STEPS` | 10000 |
| `STEPS_100000` | 🦶 | Hunderttausend Schritte | 100.000 Schritte gezählt | `TOTAL_STEPS` | 100000 |

- `TOTAL_DISTANCE_KM` ist die Summe von `distance_m` aller Aktivitäten geteilt durch 1000, abgerundet (ganze Kilometer). `TOTAL_STEPS` ist die Summe von `steps`. Aktivitäten ohne Strecke oder Schritte zählen 0. Freigeschaltete Achievements bleiben wie bisher, auch wenn Aktivitäten gelöscht werden.
- Die Erfolge zeigen zehn Achievement-Karten statt sechs, sortiert wie bisher nach Schwelle, bei gleicher Schwelle nach Code: `FIRST_ACTIVITY`, `STREAK_7`, `DISTANCE_10`, `RUNNER_10`, `DISTANCE_100`, `MINUTES_500`, `KCAL_1000`, `MARATHON`, `STEPS_10000`, `STEPS_100000`.

### Regeln

- In Pausen entstehen weder Punkte noch Schritte. Die Strecke besteht dann aus Abschnitten, die nicht verbunden werden.
- Die Strecke ist sichtbar wie die Aktivität.
- Punkte, kcal, Wochenziel und Leaderboard bleiben unverändert und zählen nur die Dauer.
- **Nicht geplant:** Tempo (min/km), Höhenmeter, Navigation, Strecke nachträglich hinzufügen, kürzen oder bearbeiten, GPX-Import, Health Connect, Play-Dienste, Live-Karte, Akku-Hinweise in der App.
- **Festlegung im Plan:** Das Backend prüft nicht, ob die Sportart Strecke oder Schritte aufzeichnet. Das entscheidet die App beim Start; so bleibt eine spätere Änderung der Zuordnung für ältere Apps unschädlich.

### Aufzeichnung in der App

- **Start:** Zeichnet die Sportart etwas auf, fragt die App beim Tippen auf „▶ Start“ nur nach dem Nötigen:
  - genauer Standort für die Strecke (`ACCESS_FINE_LOCATION` zusammen mit `ACCESS_COARSE_LOCATION` in einer Anfrage),
  - „Körperliche Aktivität“ (`ACTIVITY_RECOGNITION`) für Schritte, ab Android 10 (API 29), und nur, wenn das Handy einen Schrittzähler hat,
  - Benachrichtigungen (`POST_NOTIFICATIONS`), ab Android 13 (API 33), nur wenn Strecke oder Schritte möglich sind.
  Zeichnet die Sportart nichts auf, fragt die App nichts, und der Timer startet wie bisher ohne Dienst.
- **Der Timer startet in jedem Fall.** Fehlt etwas, entfällt nur der betroffene Teil, und unter dem Timer steht ein Hinweis. Nur ungefährer Standort heißt keine Strecke. Die Hinweise wörtlich und ihre Bedingungen stehen im Schnittstellenvertrag (Abschnitt 9). „Ohne genauen Standort keine Strecke.“ und „Dieses Handy hat keinen Schrittzähler.“ stammen vom User. **Festlegung im Plan:** „Ohne „Körperliche Aktivität“ keine Schritte.“ und „Ohne Benachrichtigungen siehst du die Aufzeichnung nicht in der Statusleiste.“ Die App prüft die Berechtigungen beim Öffnen des Timers, bei jeder Rückkehr in den Timer (etwa aus den Einstellungen), beim Start und bei „Weiter“.
- **Festlegung im Plan, was aufgezeichnet wird:** Beim Start legt die App den Zwischenspeicher mit den Kennzeichen der Sportart an. Bei jedem Start des Dienstes gilt: Strecke, wenn die Sportart sie aufzeichnet und der genaue Standort erlaubt ist; Schritte, wenn die Sportart sie zählt, „Körperliche Aktivität“ erlaubt ist (unter Android 10 immer) und das Handy einen Schrittzähler hat. Ist beides nicht möglich, startet kein Dienst.
- **Hintergrunddienst:** Er läuft, solange der Timer läuft und nicht pausiert ist. Die Benachrichtigung zeigt „TouchGrass zeichnet auf“, die Sportart und die laufende Zeit. Ein Tipp darauf öffnet den Timer. **Festlegung im Plan:** Sportart mit Emoji („🏃 Joggen“), die Zeit als Chronometer ab `startedAt + pausedTotal` des Timers, Kanal `recording` mit dem Namen „Aufzeichnung“ und Wichtigkeit niedrig (kein Ton), Kategorie `workout`, sofort sichtbar (`FOREGROUND_SERVICE_IMMEDIATE`). Der Tipp wechselt wie ein Tipp auf den Reiter „➕ Aktivität“ und nimmt darin alles über dem Timer vom Stapel, etwa ein offenes „Ohne Timer nachtragen“. Dienst-Typ `location` für die Strecke, `health` für die Schritte, `START_NOT_STICKY`, kein WakeLock.
- **Messen:**
  - Der Standort kommt alle 5 Sekunden (`LocationRequestCompat`, Qualität `QUALITY_HIGH_ACCURACY`). Punkte mit mehr als 25 m Ungenauigkeit werden verworfen, ebenso Punkte weniger als 5 m neben dem letzten behaltenen.
  - **Festlegung im Plan:** Ein Punkt ohne Angabe der Genauigkeit wird behalten. „Der letzte behaltene“ ist der letzte Punkt des laufenden Abschnitts; der erste Punkt eines neuen Abschnitts wird immer behalten. Breite und Länge rundet die App auf 6 Nachkommastellen (etwa 11 cm), damit ein Punkt rund 20 Byte JSON braucht. Mehr als 20.000 Punkte nimmt der Zwischenspeicher nicht auf.
  - Schritte liefert der Schrittzähler, als Differenz zum Wert beim Start bzw. beim „Weiter“. **Festlegung im Plan:** Der erste Wert nach Start, „Weiter“ oder einem Neustart des Zählers ist der Ausgangswert. Die App meldet den Schrittzähler mit `SENSOR_DELAY_NORMAL` und höchstens 5 Sekunden Verzögerung (`5_000_000` µs) an. Bis zum ersten Wert hat die Aufzeichnung keine Schritte; gesendet werden höchstens 300.000.
  - Live unter der Zeit stehen „📍 2,43 km“ und „👟 3.120 Schritte“.
- **Zwischenspeicher:** Punkte und Schritte landen laufend in einer Datei unter `noBackupFilesDir`, wie die wartenden Fotos. Sie übersteht App-Ende und Prozess-Tod. Gelöscht wird sie nach erfolgreichem Speichern, bei „Verwerfen“ und beim Abmelden. Abmelden beendet auch eine laufende Aufzeichnung, der Timer bleibt wie bisher erhalten. **Festlegung im Plan:** Datei `noBackupFilesDir/track.json` als JSON, geschrieben über `track.json.tmp` und `Files.move(…, ATOMIC_MOVE)`. Ein Schreibfehler beendet die Aufzeichnung nicht, sie läuft im Speicher weiter; die App schreibt ihn mit dem Tag `TouchGrass` ins Log. Eine kaputte Datei gilt als keine Aufzeichnung.
- **Pause und Weiter:** „Pause“ beendet den Dienst, die Benachrichtigung verschwindet. „Weiter“ startet ihn neu, und es beginnt ein neuer Abschnitt. **Festlegung im Plan:** Die Pause steht auch im Zwischenspeicher (`paused`), Punkte und Schritte, die nach „Pause“ noch eintreffen, verwirft die App. Jeder Start des Dienstes beginnt einen neuen Abschnitt, die Pause hebt nur „▶ Weiter“ auf. Findet der Dienst beim Start keine laufende, nicht pausierte Aufzeichnung, beendet er sich gleich wieder.
- **Unterbrechungen:** Beendet Android den Dienst, etwa nach einem Neustart des Handys oder bei Samsung mit Akku „Eingeschränkt“, startet die App ihn beim nächsten Öffnen neu, solange der Timer läuft und nicht pausiert ist. Die Strecke hat dann eine Lücke, gezählte Schritte bleiben. Springt der Schrittzähler nach einem Neustart zurück, zählt die App ab dem neuen Wert weiter. **Festlegung im Plan:** Neu gestartet wird in `MainActivity.onResume`, nur mit Anmeldung. Ohne Neustart des Handys bleibt der letzte Zählerstand gültig, Schritte während der Lücke zählen also mit, soweit das Handy sie gezählt hat.
- **Stopp und Formular:**
  - „Stopp“ beendet die Aufzeichnung. Das Formular zeigt Distanz und Schritte als feste Werte.
  - Der Ort ist mit dem Startpunkt der Strecke vorbelegt und bleibt änderbar. **Festlegung im Plan:** Startpunkt ist der erste Punkt der Strecke, die gesendet wird (erster Abschnitt mit mindestens 2 Punkten). Die Vorbelegung geschieht beim Öffnen des Formulars sofort, damit die Karte des Formulars auf ihm startet.
  - „Speichern“ schickt alles mit. Scheitert es, bleibt alles für den nächsten Versuch. „Verwerfen“ löscht die Aufzeichnung mit dem Timer.
  - **Festlegung im Plan:** Das Formular zeigt „📍 Strecke: …“ nur, wenn eine Strecke gesendet wird, und „👟 Schritte: …“ nur, wenn Schritte gesendet werden. Feldfehler des Servers zu `route` und `steps` stehen direkt darunter. Die Rückfrage „Aktivität verwerfen?“ bleibt wörtlich wie bisher.
- **Festlegung im Plan:** Ist der Standort am Handy ausgeschaltet, entsteht keine Strecke; einen eigenen Hinweis dafür gibt es nicht (Bewusste Grenze in Task 11). Ebenso ohne Strecke und ohne Hinweis bleibt ein Gerät, das weder `FUSED_PROVIDER` noch `GPS_PROVIDER` hat: Der Dienst meldet dann keinen Standort an, statt abzustürzen.

### Backend und API

- **Migration V9** (eine für ganz M9), SQL vollständig im Schnittstellenvertrag:
  - `sport_types`: neue Spalten `tracks_route` und `counts_steps` (`BOOLEAN NOT NULL DEFAULT FALSE`), gefüllt nach der Zuordnung oben.
  - `activities`: neue Spalten `distance_m` und `steps` (`INT`, `NULL` ohne Strecke bzw. Schritte).
  - neue Tabelle `activity_routes`: `activity_id BIGINT PRIMARY KEY REFERENCES activities (id) ON DELETE CASCADE`, `segments TEXT NOT NULL` als JSON `[[[lat, lon], …], …]`, rund 20 Byte pro Punkt. Sie ersetzt die im Hauptentwurf vorgeplante Tabelle `gps_points`. Begründung: rund fünfmal kleiner, ein Lesezugriff je Aktivität, die Statistik nutzt `distance_m`.
  - die vier Achievements mit den Regeltypen `TOTAL_DISTANCE_KM` und `TOTAL_STEPS`.
- **API**, vor jeder Änderung zuerst in `docs/api.md` (Task 1):
  - `POST /api/activities`: optionale Felder `route` (Liste von Abschnitten aus `[latitude, longitude]`-Paaren) und `steps`.
  - Prüfungen: höchstens 20.000 Punkte, gültige Koordinaten, jeder Abschnitt mindestens 2 Punkte, Schritte 0 bis 300.000. **Festlegung im Plan:** Eine leere Liste `route: []` ist ebenfalls ungültig; die Meldungen stehen im Schnittstellenvertrag.
  - Fehler: 400 mit Feld `route` bzw. `steps`. Die Regel „413 nur für ein zu großes Foto“ bleibt.
  - Die Distanz rechnet das Backend: Haversine, Abschnitte nicht verbunden, gerundet auf Meter.
  - `ActivityDto` (Verlauf, Details, Karte): neu `distanceM`, `steps`, `hasRoute`. **Festlegung im Plan:** `hasRoute` ist genau dann `true`, wenn `distance_m` nicht `NULL` ist; Verlauf und Karte laden die Punkte nie.
  - Neu `GET /api/activities/{id}/route` liefert `{"segments": …}`, nur für Personen, die die Aktivität sehen dürfen (`visibleTo`), sonst 404 wie beim Foto. **Festlegung im Plan:** Meldung „Strecke nicht gefunden.“, auch ohne Strecke und bei einer Id wie `abc`. Die App lädt die Strecke nur in Details und Karten-Fenster.
  - `GET /api/sports`: neu `tracksRoute` und `countsSteps`.
  - Statistik: Kilometer und Schritte pro Woche, für dieselben 8 Wochen wie die Minuten, Europe/Berlin über `BerlinTime`. **Festlegung im Plan:** Das Backend liefert ganze Meter (`metersPerWeek`) und Schritte (`stepsPerWeek`), die App rechnet in Kilometer um.
  - Löschen der Aktivität oder des Kontos löscht die Strecke per Kaskade.
- **Auslieferung:** erst das Backend, dann die App. Ein altes Backend lehnt die neuen Felder ab (400 „Ungültige Anfrage.“, weil das Backend-JSON unbekannte Felder nicht ignoriert). Alte Apps laufen mit dem neuen Backend weiter (die App ignoriert unbekannte Felder).

### Anzeige

- **Timer:**
  - Nach Wahl der Sportart steht vor dem Start, was aufgezeichnet wird: „📍 Strecke und 👟 Schritte werden aufgezeichnet“. **Festlegung im Plan:** für nur Strecke „📍 Strecke wird aufgezeichnet“, für nur Schritte „👟 Schritte werden aufgezeichnet“, sonst nichts.
  - Während der Aufzeichnung stehen unter der Zeit „📍 2,43 km“ und „👟 3.120 Schritte“. In der Pause stehen sie still. Darunter erscheinen bei Bedarf die Hinweise. **Festlegung im Plan:** Die Zeile für die Strecke steht nur, wenn die Strecke aufgezeichnet wird, die für Schritte nur, wenn Schritte gezählt werden; vor dem ersten Wert „📍 0,00 km“ bzw. „👟 0 Schritte“.
- **Formular nach „Stopp“:** Unter der Dauer stehen „📍 Strecke: 2,43 km“ und „👟 Schritte: 3.120“, nicht änderbar. Die Karte für den Ort zeigt den vorbelegten Startpunkt.
- **Details (eigene Aktivitäten):**
  - Unter dem Foto steht eine Karte mit der Strecke über die volle Breite. Die Linie ist 4 dp breit, in der Hauptfarbe der App (`MaterialTheme.colorScheme.primary`). Start und Ziel sind als Punkte markiert, der Ausschnitt zeigt die ganze Strecke.
  - Die Karte ist starr, also ohne Wischen und Zoomen.
  - Darunter stehen die Werte wie bisher, ergänzt um „2,43 km“ und „3.120 Schritte“.
  - Während des Ladens steht ein grauer Platzhalter da. Scheitert das Laden, steht dort „Strecke konnte nicht geladen werden.“
  - **Festlegung im Plan:** Karte im Rahmen 4:3 wie die Fotos, `RenderMode.TextureView` (Scroll-Spalte), `GestureOptions.AllDisabled`. Über der Karte liegen durchsichtige Flächen, die alle Berührungen annehmen, ohne sie zu verbrauchen: Wischen über der Karte scrollt die Details bzw. zieht das Karten-Fenster, die Karte selbst bekommt keine Berührung. Frei bleibt nur die Ecke unten rechts (48 dp) mit dem „i“, das weiter die Quellenangabe der Kartendaten öffnet; Logo und Maßstab bleiben sichtbar. Die Karte läuft unter einem eigenen LifecycleOwner, der dem umgebenden folgt und endet, sobald die Karte verschwindet; so ruft MapLibre Compose auch im Fenster `onDestroy` der MapView auf. Linie mit runden Enden und Ecken. Start: weißer Punkt, Radius 6 dp, Rand 3 dp in der Hauptfarbe; Ziel: Punkt in der Hauptfarbe, Radius 6 dp, weißer Rand 2 dp. Den Ausschnitt setzt die Karte nach dem Laden (`onMapLoadFinished`) mit `animateTo(boundingBox, padding = 24 dp)`. Platzhalter: Fläche in `surfaceVariant` im selben Rahmen. Fehlertext in `colorScheme.error` statt der Karte, ohne „Erneut versuchen“. Distanz und Schritte stehen direkt nach „… Minuten“.
- **Karten-Fenster** (für alle, die die Aktivität sehen dürfen): Foto, dann dieselbe starre Karte mit Strecke, dann die Angaben mit „45 Minuten · 2,43 km · 3.120 Schritte · ~480 kcal“. **Festlegung im Plan:** Fehlende Teile fallen weg („45 Minuten · ~480 kcal“ wie bisher). Platzhalter und Fehlertext wie in den Details.
- **Verlauf:** Die Zusammenfassung bekommt die Distanz, etwa „45 min · 2,4 km · ~480 kcal · 75 Punkte“, nur wenn es eine gibt. Ohne Schritte.
- **Statistik:** Unter den drei bisherigen Diagrammen kommen „Kilometer pro Woche“ (eine Nachkommastelle) und „Schritte pro Woche“, für dieselben Wochen wie „Minuten pro Woche“ (Beschriftung „KW nn“). Ohne Daten stehen dort „Noch keine Strecken.“ bzw. „Noch keine Schritte.“ **Festlegung im Plan:** Die Achse für Kilometer zeigt eine Nachkommastelle mit Komma („2,0“), die für Schritte Tausenderpunkte („15.000“). Die Achsenschritte sind runde Werte (1, 2, 5 × 10ⁿ); bei Kilometern auch 0,1, 0,2 oder 0,5, damit die Achse unter 1 km nicht nur „0,0“ zeigt.
- **Erfolge:** zehn Achievement-Karten statt sechs. **Festlegung im Plan:** Der Fortschritt „x / y“ zeigt Zahlen ab 1000 mit Tausenderpunkt, für alle Achievements („3.120 / 10.000“, „561 / 1.000“).
- **Zahlenformat:** Kilometer mit Komma, zwei Nachkommastellen in Timer, Formular, Details und Fenster, eine in Verlauf und Statistik. Schritte mit Tausenderpunkt. **Festlegung im Plan:** kaufmännisch gerundet (`RoundingMode.HALF_UP`), Kilometer ohne Tausenderpunkt; „1 Schritt“ in der Einzahl.

### Datenschutz, Tests, Doku und Auslieferung

- **Datenschutz:**
  - Neue Zeilen in der Datenschutz-Tabelle für Strecke, Schritte und den Zwischenspeicher. Die Strecke ist sichtbar wie die Aktivität und wird mit Aktivität bzw. Konto gelöscht.
  - Ein deutlicher Hinweis, dass bei öffentlichen Aktivitäten jeder die Strecke sieht. Start und Ziel liegen oft an der Wohnung. Wer das nicht will, wählt „Privat“ oder „Freunde“. **Festlegung im Plan:** Der Hinweis steht in README, Hauptentwurf und Projektdoku; die App zeigt keinen eigenen.
  - Die Berechtigungen stehen mit Zweck in den Unterlagen.
  - Neue Bewusste Grenzen: Lücken nach Neustart oder bei Akku „Eingeschränkt“ (mit Samsung-Tipp: Einstellungen → Apps → TouchGrass → Akku → „Nicht eingeschränkt“), ohne genauen Standort keine Strecke, ohne Sensor keine Schritte, höchstens 20.000 Punkte. **Festlegung im Plan:** dazu „ausgeschalteter Standort ergibt keine Strecke, ohne Hinweis“.
- **Tests:**
  - **Backend, automatisch, Tests zuerst:** Prüfregeln für `route` und `steps`, Distanzrechnung, Speichern und Abruf der Strecke samt Sichtbarkeit (privat, Freunde, öffentlich, 404), Löschen mit Kaskade, neue Achievement-Regeln, Kilometer und Schritte pro Woche über die Wochengrenzen, Kennzeichen der Sportarten nach V9.
  - **App, automatisch:** die Logik der Aufzeichnung ohne Android (Filter für Genauigkeit und Mindestabstand, Abschnitte bei Pause, Schrittdifferenz auch nach einem Neustart des Zählers, Live-Distanz), die Datei des Zwischenspeichers, Timer und Formular (was je Sportart und Berechtigung aufgezeichnet wird, Hinweise, vorbelegter Ort, Speichern mit Strecke, Datei nach Erfolg weg und nach Fehler noch da), Laden der Strecke in Details und Fenster, Formate für km und Schritte.
  - **Von Hand:** Dienst, Sensoren, Berechtigungen und Benachrichtigung. Dafür gibt es einen neuen Abschnitt „9. Strecke und Schritte“ in der Testcheckliste, vor „Passwort, Abmelden, Konto löschen“, mit etwa zwölf Prüfpunkten: kurzer Spaziergang mit Pause, Anzeige auf dem zweiten Handy je nach Sichtbarkeit, Statistik und Achievements, Abmelden während der Aufzeichnung. Die Strecke lässt sich auch am Emulator mit abgespielter Route testen (Extended Controls → Location → Routes), die Schritte nur am Handy.
- **Doku (Task 11):** Hauptentwurf, README, Testcheckliste, Projektdoku und Übergabe auf den Stand bringen. Im Hauptentwurf ersetzt der Hintergrunddienst die alte Festlegung, `activity_routes` ersetzt `gps_points`. In der Projektdoku gilt GPS als umgesetzt, der Schrittzähler kommt neu dazu; Datenmodell, Testzahlen und Gantt werden aktualisiert, die Doku bleibt bei rund 5.000 Wörtern.
- **Auslieferung:** erst das Backend (mit Blick auf `/api/health`, `commit` muss der gepushte sein), dann die App auf die Handys.

## Ausführungshinweise

- Vor Gradle: `$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'`. Backend-Befehle im Ordner `backend`, App-Befehle im Wurzelordner.
- **Für Claude:** Gradle nur im Terminal-Panel (`run_in_terminal`), in einem eigenen Tab, nie zwei Läufe gleichzeitig. Jeder Lauf ist eine einzige ASCII-Zeile ohne Pipes und ohne eigene Variablen. Backend: `$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'; Set-Location 'C:\Users\nils.appel\StudioProjects\My_Application\backend'; <Befehl>`, App: dieselbe Zeile mit `Set-Location 'C:\Users\nils.appel\StudioProjects\My_Application'`. In `--tests` stehen nur Klassennamen, nie Testnamen mit Umlauten.
- Backend: `.\gradlew.bat --no-daemon -q test --tests 'de.touchgrass.RouteRoutesTest'`, alle Tests: `.\gradlew.bat --no-daemon -q test`.
- App: `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest --tests 'de.touchgrass.data.TrackTest'`, alle Tests: `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest`, Build und Lint: `.\gradlew.bat --no-daemon -q assembleDebug :app:lintDebug`.
- Mit `-q` heißt keine Ausgabe Erfolg. Die Zahlen stehen in `backend\build\test-results\test\TEST-<Klasse>.xml` und `app\build\test-results\testDebugUnitTest\TEST-<Klasse>.xml` (Attribute `tests`, `failures`, `errors`); Klassen in einer gemeinsamen Datei wie `AchievementRulesTest` in `ProgressLogicTest.kt` haben einen eigenen Bericht. Lint schreibt nach `app\build\reports\lint-results-debug.html`.
- „Rot“ heißt oft „kompiliert nicht“, weil der neue Test Klassen oder Funktionen nutzt, die es noch nicht gibt. Das zählt als roter Schritt. Bei angepassten bestehenden Tests ist der rote Lauf der Lauf gegen den alten Code (z. B. sechs statt zehn Achievements).
- Build und Lint laufen am Ende von Task 6 bis 10 vor dem Commit. Erwartet: Build erfolgreich, Lint ohne Fehler (Stand vor M9: 0 Fehler, 24 Warnungen). Neue Warnungen wie `InlinedApi` für `ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH`, `Manifest.permission.ACTIVITY_RECOGNITION` oder `POST_NOTIFICATIONS` sind erlaubt, Fehler nicht.
- Git läuft in der Shell, nicht im Terminal-Panel. `git add` nennt jede Datei einzeln.
- Testzahlen: Start Backend 140, App 152. Backend 142 nach Task 1, 152 nach Task 2, 159 nach Task 3. App 157 nach Task 4, 168 nach Task 5, 171 nach Task 6, 179 nach Task 7, 185 nach Task 8, 193 nach Task 9, 196 nach Task 10. Danach kamen 1 Test aus der Nachbesserung M9 (`RecordViewModelTest`, App 197) und 8 aus Michaels parallelem Laden dazu (`CachingSportApiTest` 3, je 1 in `ActivityDetailViewModelTest`, `MapViewModelTest`, `HistoryViewModelTest`, `ProfileViewModelTest` und `StatsViewModelTest`). Vor und nach Task 11: Backend 159, App 205.
- Nicht in JVM-Tests prüfbar sind `RecordingService`, `AndroidRecorder`, `recordingNotification`, `AppContainer`, `MainActivity`, `RouteSection` und alle Screens. Für sie gibt es Build, Lint und den Abschnitt „9. Strecke und Schritte“ der Testcheckliste aus Task 11.
- Schritte „Prüfung von Hand“ führt bei der Umsetzung niemand aus, auch nicht mit einem lokalen Backend. Sie sind die Vorlage für die Testcheckliste aus Task 11, geprüft wird nach der Auslieferung (Backend zuerst).
- Reihenfolge: Task 1 bis 11 nacheinander. Jede Aufgabe baut auf dem Stand nach der vorigen auf; Dateien, die mehrere Aufgaben ändern, und ihre Einfügestellen stehen im Schnittstellenvertrag (Abschnitt 11). Zwischen Task 10 und Task 11 liegen die Nachbesserung M9 (Plan `docs/superpowers/plans/2026-12-02-m9-nachbesserung.md`, Task 1 bis 4) und die Zusammenführung mit Michaels parallelem Laden (Merge `f3f2a36`).
- Projekttagebuch: Der Punkt einer Aufgabe kommt als letzte Zeile ans Ende des Abschnitts des Arbeitstags (`## TT.MM.JJJJ – …`). Nennt die Überschrift dieses Abschnitts M9 noch nicht, `, M9 Strecke und Schritte` anhängen, am 01.12.2026 also `## 01.12.2026 – Test der Fotos, Nachträge zur Doku, Reiter unter Erfolge, M9 Strecke und Schritte`. Gibt es für den Arbeitstag noch keinen Abschnitt, zuerst am Dateiende nach einer Leerzeile `## [Datum des Arbeitstags] – M9 Strecke und Schritte` anlegen (Datum als `TT.MM.JJJJ`) und den Punkt darunter setzen. Seit der Zusammenführung folgt auf den Abschnitt vom 01.12.2026 Michaels Abschnitt `## 01.12.2026 – Schnelleres Laden der Screens`, danach kommt `## 02.12.2026 – M9 Strecke und Schritte`, heute der letzte Abschnitt der Datei.
- Gepusht wird erst nach Task 11. Weil das Team von Hand pusht, prüft Task 11 in Step 1 den tatsächlichen Stand. Render baut nach dem Push das Backend neu, Flyway spielt V9 bei Neon ein. Erst wenn `https://touchgrass-backend-pfz7.onrender.com/api/health` unter `commit` den gepushten Commit nennt, kommt die neue App auf die Handys; sonst bei Render „Manual Deploy → Deploy latest commit“. Zwischen Push und dem neuen Commit unter `/api/health` die App auf keinem Handy benutzen: Sobald die neue Version Flyway V9 eingespielt hat, beantwortet bis zur Umschaltung noch die alte Version die Anfragen. Sie kann die Achievements mit den neuen Regeltypen nicht lesen und antwortet bei „Erfolge“ und beim Speichern mit 500; die Aktivität ist dann trotzdem gespeichert, ein zweiter Versuch legt sie doppelt an.
- Dieser Plan liegt wie M0 bis M8 in einem eigenen Commit unter `docs/superpowers/plans/2026-12-01-m9-strecke-schritte.md`. Derselbe Commit setzt im Projekttagebuch nach der Regel zum Projekttagebuch oben (Überschrift um `, M9 Strecke und Schritte` ergänzen) diesen Punkt:
  ```markdown
  - **M9 Strecke und Schritte, Entscheidungen und Plan:** Ohne eigenen Entwurf entschieden: Ein Hintergrunddienst mit Benachrichtigung zeichnet je nach Sportart Strecke und Schritte auf, mit Bordmitteln von Android ohne Google-Play-Dienste. Die Strecke geht beim Speichern mit, liegt als JSON in `activity_routes` und ist sichtbar wie die Aktivität. Punkte, kcal, Wochenziel und Leaderboard zählen weiter nur die Dauer, neu sind Kilometer und Schritte pro Woche und vier Achievements. Umsetzungsplan mit elf Aufgaben geschrieben, aus mehreren Blickwinkeln geprüft und die gegengeprüften Befunde eingearbeitet.
  ```
  Task 11 zählt den Plan in Tab. 5 der Projektdoku mit und verlinkt ihn in der Übergabe.
- **Für Claude, Fortschritt mit subagent-driven-development:** Im Ledger `.superpowers/sdd/progress.md` vor Task 1 die Zeile `# Fortschritt M9 Strecke und Schritte (Plan docs/superpowers/plans/2026-12-01-m9-strecke-schritte.md, Start <HEAD>)` anhängen und jede Aufgabe als `M9 Task N: complete (commits …, review clean)` eintragen. Den Kopf dieses Plans (alles vor `### Task 1`) als `.superpowers/sdd/m9-plan-kopf.md` ablegen, Briefs als `m9-task-N-brief.md`, Berichte als `m9-task-N-report.md`. `plan-kopf.md` und `nachbesserung-plan-kopf.md` gehören zu M8 und gehen an keinen Subagenten.
- Stand beim Schreiben: Code, Anker und Testzahlen sind gegen `HEAD` `086d8b6` abgeglichen (Backend 140, App 152 laut `@Test` je Klasse). Die verwendeten APIs sind in den Quellen im Gradle-Cache und in `android.jar` 37.1 nachgesehen: MapLibre Compose 0.12.1 (`LineLayer`, `CircleLayer`, `GeoJsonData.Features`, `rememberGeoJsonSource`, `CameraState.animateTo(boundingBox, bearing, tilt, padding, duration)` über `newLatLngBounds`, `MapOptions`, `GestureOptions.AllDisabled`, `RenderOptions.RenderMode.TextureView`, `MaplibreMap(onMapLoadFinished = …)`), spatialk 0.6.1 (`LineString` ab 2 Positionen, `Feature`, `FeatureCollection`, `BoundingBox(west, south, east, north)` mit `equals`, `Position(longitude, latitude)` mit `equals`), androidx.core 1.19.0 (`ServiceCompat.startForeground(service, id, notification, type)` maskiert unter API 34 nicht erlaubte Typen, `ServiceCompat.stopForeground(service, STOP_FOREGROUND_REMOVE)`, `LocationManagerCompat.requestLocationUpdates(manager, provider, request, executor, listener)`, `removeUpdates`, `hasProvider`, `LocationRequestCompat.Builder(long).setQuality(QUALITY_HIGH_ACCURACY)`, `LocationListenerCompat` als SAM, `NotificationCompat.Builder.setUsesChronometer`, `setForegroundServiceBehavior(FOREGROUND_SERVICE_IMMEDIATE)`, `CATEGORY_WORKOUT`, `NotificationChannelCompat.Builder(id, IMPORTANCE_LOW)`, `NotificationManagerCompat.areNotificationsEnabled()`, `ContextCompat.startForegroundService`, `getMainExecutor`), activity 1.13.0 (`override fun onNewIntent(intent: Intent)`), `android.jar` 37.1 (`ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION = 8`, `FOREGROUND_SERVICE_TYPE_HEALTH = 256`, `LocationManager.FUSED_PROVIDER = "fused"`, `SensorEventListener` ohne Nullability-Annotationen), lifecycle 2.11.0 (`LifecycleEventEffect` und `LocalLifecycleOwner` aus `androidx.lifecycle.compose`, dasselbe `LocalLifecycleOwner` liest MapLibre Compose; `LifecycleRegistry`). Material 3 1.4.0 braucht keine neue API. Task 4 und 5 sind in einer Kopie mit dem Kotlin-Compiler 2.2.10 übersetzt und getestet, für die übrigen Aufgaben steht ein Durchlauf aus. Task 11 ist nach Gesamtprüfung, Nachbesserung und Zusammenführung gegen `HEAD` `f3f2a36` abgeglichen: die Testzahlen laut `@Test` je Klasse (Backend 159, App 205), alle Ersetzungen von Task 11 in ihrer Reihenfolge an Kopien der fünf Dateien durchgespielt.

## Dateistruktur

Backend (`backend/src/main/kotlin/de/touchgrass/…`, Tests unter `backend/src/test/kotlin/de/touchgrass/…`):

| Datei | Aufgabe | Verantwortung |
|---|---|---|
| `docs/api.md` | 1 | Vertrag aller API-Änderungen von M9 |
| `backend/src/main/resources/db/migration/V9__strecke_schritte.sql` (neu) | 1 | Kennzeichen der Sportarten, `distance_m`, `steps`, `activity_routes`, vier Achievements |
| `sports/SportRepository.kt` | 1 | Spalten `tracks_route`, `counts_steps`; `SportDto.tracksRoute`, `countsSteps` |
| `logic/UserStats.kt` | 1 | Regeltypen `TOTAL_DISTANCE_KM`, `TOTAL_STEPS`; `UserStats.distanceKm`, `steps` |
| `logic/RouteDistance.kt` (neu) | 2 | Distanz einer Strecke nach Haversine |
| `activities/ActivityValidation.kt` | 2 | Prüfregeln `route` und `steps`, Grenzen als Konstanten |
| `activities/ActivityDtos.kt` | 2, 3 | `CreateActivityRequest.route/steps`, `ActivityDto.distanceM/steps/hasRoute` (2); `RouteDto` (3) |
| `activities/ActivityRepository.kt` | 2, 3 | Spalten, `ActivityRoutesTable`, Strecke beim Anlegen in einer Transaktion (2); `findVisibleRoute` über `visibleTo` (3) |
| `activities/ActivityService.kt` | 2, 3 | Prüfen, Distanz, Speichern, DTO (2); `route()` mit 404 (3) |
| `achievements/AchievementService.kt` | 2 | Summen von Distanz und Schritten für die Achievements |
| `routes/ActivityRoutes.kt` | 3 | `GET /activities/{id}/route` |
| `logic/Statistics.kt` | 3 | `ActivityFact.distanceM/steps`, `metersPerWeek`, `stepsPerWeek` |
| `stats/StatsDtos.kt`, `stats/StatsService.kt` | 3 | `WeekMetersDto`, `WeekStepsDto`, neue Felder in `StatsDto` |
| `SportRoutesTest.kt`, `logic/ProgressLogicTest.kt` (`AchievementRulesTest`), `AchievementRoutesTest.kt` | 1 | Kennzeichen, Regeltypen, zehn Achievements |
| `TestApp.kt` | 2 | `activity(…, route, steps)` |
| `activities/ActivityValidationTest.kt`, `logic/RouteDistanceTest.kt` (neu), `RouteRoutesTest.kt` (neu) | 2 | Prüfregeln, Distanz, Anlegen, Achievements, Kaskade |
| `RouteAccessTest.kt` (neu), `logic/StatisticsTest.kt`, `StatsRoutesTest.kt` | 3 | Abruf und Sichtbarkeit, Wochenwerte |

App (`app/src/main/java/de/touchgrass/…`, Tests unter `app/src/test/java/de/touchgrass/…`):

| Datei | Aufgabe | Verantwortung |
|---|---|---|
| `data/dto/ActivityDtos.kt` | 4 | `SportDto`-Kennzeichen, `CreateActivityRequest.route/steps`, `ActivityDto.distanceM/steps/hasRoute`, `RouteDto` |
| `data/dto/StatsDtos.kt` | 4 | `WeekMetersDto`, `WeekStepsDto`, neue Felder in `StatsDto` |
| `data/SportApi.kt` | 4 | `route(id)` |
| `ui/activities/ActivityFormat.kt` | 4, 10 | `formatKm`, `formatCount`, `stepsLabel` (4); Distanz in `summary()` (10) |
| `data/Track.kt` (neu) | 5 | reine Logik der Aufzeichnung, serialisierbar |
| `data/TrackStore.kt` (neu) | 5 | Zwischenspeicher `noBackupFilesDir/track.json` als `StateFlow` |
| `recording/Recorder.kt` (neu) | 6 | `Recorder`, `RecordingAccess`, `RecordingParts`, `recordingParts`, `serviceTypes`, `recordingPermissions` |
| `recording/AndroidRecorder.kt` (neu) | 6 | Berechtigungen und Sensor prüfen, Dienst starten und beenden |
| `recording/RecordingService.kt` (neu) | 6 | Foreground Service mit Standort- und Schrittquelle |
| `recording/RecordingNotification.kt` (neu) | 6 | Kanal und Benachrichtigung, Tipp öffnet den Timer |
| `app/src/main/res/drawable/ic_recording.xml` (neu) | 6 | Symbol der Benachrichtigung |
| `app/src/main/AndroidManifest.xml` | 6 | neue Berechtigungen, Dienst |
| `AppContainer.kt` | 6 | `trackStore`, `recorder`, Abmelden beendet die Aufzeichnung, `restartRecording()` |
| `MainActivity.kt` | 6 | Neustart beim Öffnen, Tipp auf die Benachrichtigung |
| `ui/TouchGrassRoot.kt` | 6 | reicht `openTimer` und `onTimerOpened` weiter |
| `ui/Navigation.kt` | 6, 7, 8 | Reiter „➕ Aktivität“ öffnen (6), `TimerViewModel` (7), `RecordViewModel` (8) |
| `ui/record/RecordingFormat.kt` (neu) | 7 | Vorschau vor dem Start, Hinweise |
| `ui/record/TimerViewModel.kt`, `ui/record/TimerScreen.kt` | 7 | Aufzeichnung steuern, Berechtigungen, Live-Werte, Hinweise |
| `ui/record/RecordViewModel.kt`, `ui/record/RecordScreen.kt` | 8 | feste Werte, Startpunkt, Speichern mit Strecke, Zwischenspeicher löschen |
| `ui/map/RouteMap.kt` (neu) | 9 | `routeState`, Geometrie, `RouteSection` mit starrer Karte |
| `ui/map/Markers.kt` | 9 | `sheetFacts()` |
| `ui/map/MapViewModel.kt`, `ui/map/MapScreen.kt` | 9 | Strecke im Karten-Fenster |
| `ui/activities/ActivityDetailViewModel.kt`, `ui/activities/ActivityDetailScreen.kt` | 9 | Strecke und Werte in den Details |
| `ui/stats/StatsFormat.kt`, `ui/stats/ColumnChart.kt`, `ui/stats/StatsScreen.kt` | 10 | Kilometer und Schritte pro Woche |
| `ui/achievements/AchievementsFormat.kt` | 10 | Fortschritt mit Tausenderpunkt |
| `testing/Fakes.kt` | 4, 6, 7, 9 | `FakeSportApi.route` (4), `recordingSports` (6), `FakeRecorder` (7), `testRoute` (9) |
| `data/SportApiTest.kt`, `ui/activities/ActivityFormatTest.kt` | 4 (ActivityFormatTest auch 10) | Schnittstelle, Formate |
| `data/TrackTest.kt` (neu), `data/TrackStoreTest.kt` (neu) | 5 | Aufzeichnungslogik, Datei |
| `recording/RecorderTest.kt` (neu) | 6 | reine Funktionen des Dienstes |
| `ui/record/TimerViewModelTest.kt`, `ui/record/RecordingFormatTest.kt` (neu) | 7 | Timer |
| `ui/record/RecordViewModelTest.kt` | 8 | Formular |
| `ui/map/RouteDataTest.kt` (neu), `ui/activities/ActivityDetailViewModelTest.kt`, `ui/map/MapViewModelTest.kt`, `ui/map/MapDataTest.kt` | 9 | Strecke laden und anzeigen |
| `ui/stats/StatsFormatTest.kt`, `ui/achievements/AchievementsFormatTest.kt` | 10 | Statistik, Erfolge |

Doku: `README.md`, `docs/testcheckliste.md`, `docs/superpowers/specs/2026-10-20-touchgrass-design.md`, `docs/projektdoku/dokumentation.md`, `docs/uebergabe.md` (Task 11); `docs/projektdoku/projekttagebuch.md` (jede Aufgabe).

## Aufgaben im Überblick

| Nr | Titel | Bereich | Inhalt | abhängig von | neue Tests je Testklasse | danach |
|---|---|---|---|---|---|---|
| 1 | Backend – API-Doku, Migration V9, Kennzeichen und Regeltypen | backend | `docs/api.md` für alle API-Änderungen von M9; `V9__strecke_schritte.sql`; `SportDto.tracksRoute/countsSteps`; `Requirement.TOTAL_DISTANCE_KM/TOTAL_STEPS`, `UserStats.distanceKm/steps`; Achievement-Tests auf zehn Achievements | – | SportRoutesTest +1, AchievementRulesTest +1; AchievementRoutesTest 2 Tests angepasst | Backend 142, App 152 |
| 2 | Backend – Strecke und Schritte beim Anlegen | backend | `route`/`steps` im Request, Prüfregeln, `RouteDistance`, `activity_routes` in einer Transaktion, `distanceM/steps/hasRoute` im DTO, Achievements aus Distanz und Schritten, Kaskade | 1 | ActivityValidationTest +2, RouteDistanceTest +3 (neu), RouteRoutesTest +5 (neu) | Backend 152, App 152 |
| 3 | Backend – Strecke abrufen, Kilometer und Schritte pro Woche | backend | `GET /api/activities/{id}/route` über `visibleTo`, `RouteDto`; `metersPerWeek`, `stepsPerWeek` in `/stats` | 2 | RouteAccessTest +4 (neu), StatisticsTest +2, StatsRoutesTest +1 | Backend 159, App 152 |
| 4 | App – Schnittstelle und Zahlenformate | app-logik | neue DTO-Felder, `RouteDto`, `SportApi.route`, Stats-DTOs, `formatKm`, `formatCount`, `stepsLabel`, `FakeSportApi.route` | 1–3 | SportApiTest +3, ActivityFormatTest +2 | Backend 159, App 157 |
| 5 | App – Aufzeichnung ohne Android und Zwischenspeicher | app-logik | `Track` (Filter, Abschnitte, Pause, Schritte, Distanz, Grenzen), `TrackStore` | 4 | TrackTest +6 (neu), TrackStoreTest +5 (neu) | Backend 159, App 168 |
| 6 | App – Hintergrunddienst, Benachrichtigung und Verdrahtung | app-dienst | `Recorder.kt`, `AndroidRecorder`, `RecordingService`, Benachrichtigung, Symbol, Manifest, `AppContainer` (Zwischenspeicher, Abmelden, Neustart), `MainActivity`, Tipp öffnet den Timer; `recordingSports` | 5 | RecorderTest +3 (neu) | Backend 159, App 171 |
| 7 | App – Timer mit Aufzeichnung, Berechtigungen und Hinweisen | app-dienst | `TimerViewModel` steuert Dienst und Zwischenspeicher, `TimerScreen` fragt beim Start nach Berechtigungen und zeigt Vorschau, Live-Werte und Hinweise; `RecordingFormat.kt`; `FakeRecorder` | 6 | TimerViewModelTest +6, RecordingFormatTest +2 (neu) | Backend 159, App 179 |
| 8 | App – Formular mit Distanz, Schritten und Startpunkt | app-dienst | `RecordViewModel`/`RecordScreen`: feste Werte, vorbelegter Ort, Speichern mit `route`/`steps`, Zwischenspeicher nach Erfolg und bei „Verwerfen“ löschen, Feldfehler | 7 | RecordViewModelTest +6 | Backend 159, App 185 |
| 9 | App – Strecke in Details und Karten-Fenster | app-anzeige | `RouteMap.kt` (`routeState`, Geometrie, `RouteSection`), Details und Fenster laden die Strecke, Werte in Details und Fenster, `testRoute` | 4 | RouteDataTest +2 (neu), ActivityDetailViewModelTest +3, MapViewModelTest +2, MapDataTest +1 | Backend 159, App 193 |
| 10 | App – Verlauf, Statistik und Erfolge | app-anzeige | Distanz im Verlauf, „Kilometer pro Woche“ und „Schritte pro Woche“, `ColumnChart` mit Kommazahlen und eigenem Achsenformat, Fortschritt mit Tausenderpunkt | 4 | ActivityFormatTest +1, StatsFormatTest +1, AchievementsFormatTest +1 | Backend 159, App 196 |
| 11 | Doku und Abschluss | doku | README (Datenschutz, Berechtigungen, Bewusste Grenzen), Testcheckliste mit neuem Abschnitt „9. Strecke und Schritte“, Hauptentwurf als Basisversion, Projektdoku, Übergabe, Gesamtlauf beider Testsuiten | 1–10, Nachbesserung M9 | – | Backend 159, App 205 |

Hinweise für Task 11 (Inhalt, nicht Wortlaut): Testcheckliste – Einleitungssatz auf „Abschnitte 1 bis 10“ und „Abschnitt 11 gehört nicht dazu“, alte Abschnitte 9 und 10 werden 10 und 11; Abschnitt 2 startet heute „🏃 Joggen“, das jetzt Berechtigungen abfragt; Abschnitt 4 „📍 Mein Standort“ fragt danach nicht mehr nach der Berechtigung; Abschnitt 5 „darunter zehn Karten“; der Abschnitt mit den leeren Zuständen nennt zusätzlich „Noch keine Strecken.“ und „Noch keine Schritte.“; Vorbereitung um die Route im Emulator und um den vorher draußen aufgezeichneten, öffentlichen Spaziergang von `lisa_k` ergänzen; der neue Abschnitt 9 beginnt mit einem Satz für die Vorführung (im Raum nur kurz der Start mit Benachrichtigung, danach Details, Karten-Fenster, Statistik und Erfolge des vorher aufgezeichneten Spaziergangs). Hauptentwurf – Stretch Goal „GPS-Tracking“ wird „Erweiterung Strecke und Schritte (Plan `plans/2026-12-01-m9-strecke-schritte.md`)“, Meilenstein M9 statt „danach | Stretch Goals“, „Timer ohne Foreground Service“ und „DataStore nur für Token und Timer“ werden ersetzt, `gps_points` fällt weg, Datenmodell (`activity_routes`, `distance_m`, `steps`, Kennzeichen), Achievements, API-Tabelle, Prüfregeln, Berechtigungen mit Zweck, Datenschutz-Tabelle und Hinweis zu öffentlichen Strecken, Paket `recording/`, Bewusste Grenzen. Übergabe – Stand, Erledigt-Zeile M9, Entscheidungen (Hintergrunddienst, Bordmittel, Strecke als JSON, Wertung nur Dauer, Auslieferung Backend zuerst), Tests 159/205, Offene Punkte mit dem Test von Hand.

## Schnittstellenvertrag

Verbindlich für alle Aufgaben. Namen, Signaturen, JSON und Texte gelten wörtlich. Wo eine Aufgabe eine Datei einer früheren ändert, gelten die Einfügestellen in Abschnitt 11. Die Abschnitte 4 bis 8 beschreiben den Code nach Task 1 bis 10. Danach hat die Nachbesserung M9 unter anderem `Track.newSegment()`, `TimerViewModel.start()` und `resume()`, `AndroidRecorder.start`, `RecordingService`, `MainActivity` und `MapViewModel.clearRoute()` geändert bzw. ergänzt, Michaels paralleles Laden `CachingSportApi` und das Laden in fünf ViewModels; dort gilt der Code im Stand `f3f2a36`.

### 1. Datenbank: `V9__strecke_schritte.sql` (Task 1, vollständig)

```sql
ALTER TABLE sport_types ADD COLUMN tracks_route BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE sport_types ADD COLUMN counts_steps BOOLEAN NOT NULL DEFAULT FALSE;

UPDATE sport_types SET tracks_route = TRUE, counts_steps = TRUE
WHERE code IN ('WALKING', 'RUNNING', 'HIKING', 'GOLFING');

UPDATE sport_types SET tracks_route = TRUE
WHERE code IN ('CYCLING', 'HORSE_RIDING', 'ROWING', 'SKIING');

ALTER TABLE activities ADD COLUMN distance_m INT;
ALTER TABLE activities ADD COLUMN steps INT;

CREATE TABLE activity_routes (
    activity_id BIGINT PRIMARY KEY REFERENCES activities (id) ON DELETE CASCADE,
    segments    TEXT   NOT NULL
);

INSERT INTO achievements (code, name, description, emoji, requirement, threshold, sport_code) VALUES
    ('DISTANCE_10',  'Unterwegs',               '10 km mit aufgezeichneter Strecke',  '🗺️', 'TOTAL_DISTANCE_KM', 10,     NULL),
    ('DISTANCE_100', 'Hundert Kilometer',       '100 km mit aufgezeichneter Strecke', '🛣️', 'TOTAL_DISTANCE_KM', 100,    NULL),
    ('STEPS_10000',  'Zehntausend Schritte',    '10.000 Schritte gezählt',            '👟', 'TOTAL_STEPS',       10000,  NULL),
    ('STEPS_100000', 'Hunderttausend Schritte', '100.000 Schritte gezählt',           '🦶', 'TOTAL_STEPS',       100000, NULL);
```

`requirement` wird in Kotlin als Enum `Requirement` gelesen. Migration und Enum-Erweiterung gehören deshalb in dieselbe Aufgabe (Task 1), sonst scheitert jedes Lesen der Achievements. `TestDatabase.reset()` (`TRUNCATE users … CASCADE`) leert `activity_routes` über die Fremdschlüssel mit.

### 2. API (Task 1 schreibt sie in `docs/api.md`, Task 2 und 3 setzen sie um)

**Sport** (jede Antwort von `GET /api/sports` hat beide Felder, auch mit `false`):
```json
{ "code": "RUNNING", "name": "Joggen", "emoji": "🏃", "met": 8.0, "tracksRoute": true, "countsSteps": true }
```

**Activity**, neue Felder am Ende:
```json
{ "…": "wie bisher", "photoVersion": 7, "distanceM": 2430, "steps": 3120, "hasRoute": true }
```
`distanceM` fehlt ohne Strecke, `steps` ohne Schritte. `hasRoute` steht immer da und ist genau dann `true`, wenn es eine Strecke gibt (dann gibt es auch `distanceM`). Die Punkte liefert nur `GET /activities/{id}/route`.

**POST /api/activities**, neue optionale Felder am Ende:
```json
{
  "sportCode": "RUNNING",
  "startedAt": "2026-10-04T09:30:00+02:00",
  "durationMin": 48,
  "latitude": 48.1642,
  "longitude": 11.6056,
  "description": "Schöne Runde",
  "visibility": "PRIVATE",
  "route": [[[48.1642, 11.6056], [48.1651, 11.6071]], [[48.1702, 11.6123], [48.1710, 11.6140]]],
  "steps": 3120
}
```
`route` ist eine Liste von Abschnitten, jeder Abschnitt eine Liste von Punkten `[Breite, Länge]` (erst `latitude`, dann `longitude`, anders als in GeoJSON). Abschnitte entstehen durch Pausen und werden nicht verbunden. Das Backend rechnet daraus `distanceM`.

Fehler, Prüfreihenfolge nach den bisherigen Feldern (`sportCode`, `startedAt`, `durationMin`, `latitude`/`longitude`, `description`), dann:

| Prüfung (in dieser Reihenfolge) | Status | `error` | `field` | `message` |
|---|---|---|---|---|
| `route` ist `[]` | 400 | `VALIDATION_ERROR` | `route` | Die Strecke braucht mindestens einen Abschnitt. |
| mehr als 20.000 Punkte insgesamt | 400 | `VALIDATION_ERROR` | `route` | Die Strecke darf höchstens 20.000 Punkte haben. |
| ein Abschnitt mit weniger als 2 Punkten | 400 | `VALIDATION_ERROR` | `route` | Jeder Abschnitt der Strecke braucht mindestens 2 Punkte. |
| ein Punkt nicht genau 2 Zahlen, Breite außerhalb −90…90 oder Länge außerhalb −180…180 | 400 | `VALIDATION_ERROR` | `route` | Die Strecke enthält ungültige Koordinaten. |
| `steps` außerhalb 0…300.000 | 400 | `VALIDATION_ERROR` | `steps` | Die Schritte müssen zwischen 0 und 300.000 liegen. |

**GET /api/activities/{id}/route** (neu, Meilenstein M9 in der Endpunkt-Tabelle):
```json
{ "segments": [[[48.1642, 11.6056], [48.1651, 11.6071]], [[48.1702, 11.6123], [48.1710, 11.6140]]] }
```
`200`. Die Strecke sieht, wer die Aktivität sehen darf (wie `GET /activities/{id}`). Fehler: `404 NOT_FOUND` „Strecke nicht gefunden.“, wenn es die Aktivität nicht gibt, man sie nicht sehen darf, sie keine Strecke hat oder die Id keine Zahl ist. Ohne Token 401.

**GET /api/stats**, neue Felder am Ende:
```json
{ "…": "wie bisher", "metersPerWeek": [ { "weekStart": "2026-08-31", "meters": 2430 } ], "stepsPerWeek": [ { "weekStart": "2026-08-31", "steps": 3120 } ] }
```
Beide immer mit 8 Einträgen, dieselben Wochen wie `minutesPerWeek` (älteste zuerst, der letzte ist die laufende Woche), Aktivitäten ohne Strecke bzw. Schritte zählen 0.

**Weitere Textstellen in `docs/api.md` (Task 1):** Endpunkt-Tabelle neue letzte Zeile ``| GET | `/activities/{id}/route` | M9 |``; der Absatz unter der Fehlertabelle sagt, dass auch ein Foto und eine Strecke, die man nicht sehen darf, `404` und nie `401` liefern; `DELETE /me` löscht Aktivitäten „mit ihren Fotos und Strecken“; `DELETE /activities/{id}` löscht die Aktivität „mit ihrem Foto und ihrer Strecke“; die Fehlertabelle von `POST /activities` bekommt die Zeilen `route` und `steps`.

### 3. Backend-Code

Pakete unter `de.touchgrass`. Neue Felder stehen jeweils am Ende ihrer Klasse.

**Task 1**
```kotlin
// sports/SportRepository.kt
object SportTypesTable : Table("sport_types") {
    // … bisherige Spalten …
    val tracksRoute = bool("tracks_route")
    val countsSteps = bool("counts_steps")
}

@Serializable
data class SportDto(
    val code: String,
    val name: String,
    val emoji: String,
    val met: Double,
    val tracksRoute: Boolean = false,
    val countsSteps: Boolean = false,
)

// logic/UserStats.kt
enum class Requirement { TOTAL_ACTIVITIES, TOTAL_MINUTES, TOTAL_KCAL, SPORT_ACTIVITIES, STREAK_DAYS, TOTAL_DISTANCE_KM, TOTAL_STEPS }

data class UserStats(
    val activities: Int = 0,
    val minutes: Int = 0,
    val kcal: Int = 0,
    val activitiesPerSport: Map<String, Int> = emptyMap(),
    val longestStreak: Int = 0,
    val distanceKm: Int = 0,
    val steps: Int = 0,
)
// valueFor: TOTAL_DISTANCE_KM -> distanceKm, TOTAL_STEPS -> steps
```
In Task 1 bleibt `AchievementService.statsFor` unverändert (beide Werte 0), Task 2 füllt sie.

**Task 2**
```kotlin
// logic/RouteDistance.kt
object RouteDistance {
    fun meters(segments: List<List<List<Double>>>): Int
}
// Summe der Abstände aufeinanderfolgender Punkte je Abschnitt, Abschnitte nicht verbunden, Math.round(sum).coerceAtMost(Int.MAX_VALUE.toLong()).toInt().
// Abstand zweier Punkte [Breite, Länge] (private):
//   val dLat = Math.toRadians(to[0] - from[0]); val dLon = Math.toRadians(to[1] - from[1])
//   val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(from[0])) * cos(Math.toRadians(to[0])) * sin(dLon / 2).pow(2)
//   2 * 6_371_000.0 * asin(sqrt(a).coerceAtMost(1.0))

// activities/ActivityValidation.kt (im bestehenden object)
const val MAX_ROUTE_POINTS: Int = 20_000
const val MAX_STEPS: Int = 300_000
fun route(segments: List<List<List<Double>>>?)   // null: nichts zu prüfen; sonst Reihenfolge und Meldungen wie in Abschnitt 2
fun steps(value: Int?)                            // null: nichts zu prüfen

// activities/ActivityDtos.kt
@Serializable
data class CreateActivityRequest(
    // … bisherige Felder bis visibility …
    val route: List<List<List<Double>>>? = null,
    val steps: Int? = null,
)

@Serializable
data class ActivityDto(
    // … bisherige Felder bis photoVersion …
    val distanceM: Int? = null,
    val steps: Int? = null,
    val hasRoute: Boolean = false,
)

// activities/ActivityRepository.kt
object ActivitiesTable : LongIdTable("activities") {
    // … bisherige Spalten bis photoVersion …
    val distanceM = integer("distance_m").nullable()
    val steps = integer("steps").nullable()
}

object ActivityRoutesTable : Table("activity_routes") {
    val activityId = long("activity_id")
    val segments = text("segments")
    override val primaryKey = PrimaryKey(activityId)
}

data class NewActivity(
    // … bisherige Felder bis visibility …
    val distanceM: Int?,
    val steps: Int?,
    val route: List<List<List<Double>>>?,
)

data class ActivityRecord(
    // … bisherige Felder bis photoVersion …
    val distanceM: Int?,
    val steps: Int?,
)

class ActivityRepository(private val database: Database) {
    private val routeJson = Json                      // kotlinx.serialization.json.Json, Standardeinstellungen
    fun insert(activity: NewActivity): Long          // Aktivität und, wenn route != null, Zeile in activity_routes (routeJson.encodeToString) in einer Transaktion
}
```
`ActivityService.create` prüft nach `ActivityValidation.description` noch `ActivityValidation.route(request.route)` und `ActivityValidation.steps(request.steps)`, rechnet `val distanceM = request.route?.let(RouteDistance::meters)` und gibt `distanceM`, `request.steps` und `request.route` an `NewActivity`. `toDto` setzt `distanceM = distanceM`, `steps = steps`, `hasRoute = distanceM != null`. `AchievementService.statsFor` setzt `distanceKm = (all.sumOf { (it.distanceM ?: 0).toLong() } / 1000).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()` und `steps = all.sumOf { (it.steps ?: 0).toLong() }.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()`. Task 2 ändert `findVisiblePhoto`, `visibleTo` und deren Kommentar nicht.

**Task 3**
```kotlin
// activities/ActivityDtos.kt, nach CreateActivityResponse
@Serializable
data class RouteDto(val segments: List<List<List<Double>>>)

// activities/ActivityRepository.kt, nach findVisiblePhoto
fun findVisibleRoute(id: Long, viewerId: Long, friendIds: Set<Long>): List<List<List<Double>>>?
// ActivitiesTable INNER JOIN ActivityRoutesTable, select(ActivityRoutesTable.segments), where id und visibleTo, routeJson.decodeFromString
// Kommentar an visibleTo: „Die einzige Stelle, die festlegt, wer welche Aktivität sieht. Karte, Details, Fotos und Strecken nutzen diese Bedingung.“

// activities/ActivityService.kt, nach photo()
fun route(userId: Long, id: Long): RouteDto
// findVisibleRoute(id, userId, friendships.friendIds(userId))?.let(::RouteDto)
//   ?: throw ApiException(HttpStatusCode.NotFound, "NOT_FOUND", "Strecke nicht gefunden.")

// routes/ActivityRoutes.kt, in route("/activities")
get("/{id}/route") {
    call.respond(service.route(call.userId(), call.activityId("Strecke nicht gefunden.")))
}

// logic/Statistics.kt
data class ActivityFact(val date: LocalDate, val durationMin: Int, val kcal: Int, val sportCode: String, val distanceM: Int = 0, val steps: Int = 0)
object Statistics {
    fun minutesPerWeek(facts: List<ActivityFact>, today: LocalDate): List<WeekValue>   // unverändertes Ergebnis
    fun metersPerWeek(facts: List<ActivityFact>, today: LocalDate): List<WeekValue>
    fun stepsPerWeek(facts: List<ActivityFact>, today: LocalDate): List<WeekValue>
    // alle drei über eine private Funktion perWeek(facts, today, value: (ActivityFact) -> Int), Summe je Woche als Long, bei Int.MAX_VALUE gekappt
}

// stats/StatsDtos.kt
@Serializable data class WeekMetersDto(val weekStart: String, val meters: Int)
@Serializable data class WeekStepsDto(val weekStart: String, val steps: Int)
@Serializable
data class StatsDto(
    val thisWeek: WeekSummaryDto,
    val minutesPerWeek: List<WeekMinutesDto>,
    val activitiesPerSport: List<SportCountDto>,
    val kcalPerMonth: List<MonthKcalDto>,
    val metersPerWeek: List<WeekMetersDto>,
    val stepsPerWeek: List<WeekStepsDto>,
)
// StatsService: ActivityFact(…, it.distanceM ?: 0, it.steps ?: 0)
```

**Testhelfer `TestApp.kt` (Task 2)**
```kotlin
fun activity(
    sportCode: String = "RUNNING",
    startedAt: String = "2026-10-05T09:30:00+02:00",
    durationMin: Int = 48,
    visibility: Visibility = Visibility.PRIVATE,
    latitude: Double? = null,
    longitude: Double? = null,
    route: List<List<List<Double>>>? = null,
    steps: Int? = null,
): CreateActivityRequest
```

**Feste Testwerte im Backend** (Erdradius 6.371.000 m): `[[[0.0, 0.0], [1.0, 0.0]]]` = 111195 m; `[[[0.0, 0.0], [0.5, 0.0], [1.0, 0.0]]]` = 111195 m; `[[[0.0, 0.0], [1.0, 0.0], [0.0, 0.0]]]` = 222390 m; `[[[0.0, 0.0], [1.0, 0.0]], [[10.0, 0.0], [11.0, 0.0]]]` = 222390 m; 109 Punkte im Wechsel `[0.0, 0.0]`/`[0.0, 180.0]` in einem Abschnitt = `Int.MAX_VALUE` (gekappt, ungekappt 2.161.629.374 m). In `RouteRoutesTest`, `RouteAccessTest` und `StatsRoutesTest`: `twoSegments = [[[48.0, 11.0], [48.01, 11.0]], [[48.1, 11.0], [48.11, 11.0]]]` = 2224 m, `tenKm = [[[48.0, 11.0], [48.1, 11.0]]]` = 11119 m (11 km).

### 4. App: Daten und Schnittstelle (Task 4)

```kotlin
// data/dto/ActivityDtos.kt
@Serializable
data class SportDto(
    val code: String,
    val name: String,
    val emoji: String,
    val met: Double,
    val tracksRoute: Boolean = false,
    val countsSteps: Boolean = false,
)

@Serializable
data class CreateActivityRequest(
    // … bisherige Felder bis visibility …
    val route: List<List<List<Double>>>? = null,
    val steps: Int? = null,
)

@Serializable
data class ActivityDto(
    // … bisherige Felder bis photoVersion …
    val distanceM: Int? = null,
    val steps: Int? = null,
    val hasRoute: Boolean = false,
)

@Serializable
data class RouteDto(val segments: List<List<List<Double>>>)

// data/dto/StatsDtos.kt
@Serializable data class WeekMetersDto(val weekStart: String, val meters: Int)
@Serializable data class WeekStepsDto(val weekStart: String, val steps: Int)
@Serializable
data class StatsDto(
    val thisWeek: WeekSummaryDto,
    val minutesPerWeek: List<WeekMinutesDto>,
    val activitiesPerSport: List<SportCountDto>,
    val kcalPerMonth: List<MonthKcalDto>,
    val metersPerWeek: List<WeekMetersDto> = emptyList(),
    val stepsPerWeek: List<WeekStepsDto> = emptyList(),
)

// data/SportApi.kt, nach deletePhoto
@GET("activities/{id}/route")
suspend fun route(@Path("id") id: Long): RouteDto

// ui/activities/ActivityFormat.kt, am Dateiende
fun formatKm(meters: Int, decimals: Int): String =
    BigDecimal(meters).movePointLeft(3).setScale(decimals, RoundingMode.HALF_UP).toPlainString().replace('.', ',') + " km"
fun formatCount(value: Int): String = "%,d".format(Locale.GERMANY, value)
fun stepsLabel(steps: Int): String = if (steps == 1) "1 Schritt" else "${formatCount(steps)} Schritte"
```
Beispiele: `formatKm(2430, 2)` = „2,43 km“, `formatKm(2430, 1)` = „2,4 km“, `formatKm(0, 2)` = „0,00 km“, `formatKm(999, 2)` = „1,00 km“, `formatKm(12346, 1)` = „12,3 km“; `formatCount(3120)` = „3.120“, `formatCount(100000)` = „100.000“, `formatCount(999)` = „999“; `stepsLabel(3120)` = „3.120 Schritte“, `stepsLabel(1)` = „1 Schritt“, `stepsLabel(0)` = „0 Schritte“. Weil `apiJson` Standardwerte nicht schreibt, fehlen `route` und `steps` im Request, solange sie `null` sind; der bestehende Test `createActivity schickt Pflichtfelder und lässt Standardwerte weg` bleibt grün.

### 5. App: Aufzeichnung und Zwischenspeicher (Task 5)

```kotlin
// data/Track.kt
@Serializable
data class Track(
    val sportLabel: String,
    val tracksRoute: Boolean,
    val countsSteps: Boolean,
    val segments: List<List<List<Double>>> = emptyList(),
    val steps: Int? = null,
    val lastStepCounter: Float? = null,
    val paused: Boolean = false,
) {
    fun resume(): Track
    fun pause(): Track
    fun withLocation(latitude: Double, longitude: Double, accuracyM: Float?): Track
    fun withStepCounter(counter: Float): Track
    fun route(): List<List<List<Double>>>?
    fun distanceM(): Int
    fun startPoint(): List<Double>?
    fun stepsToSend(): Int?
}
```
- `resume()`: `paused = false`; hängt einen leeren Abschnitt an, außer der letzte Abschnitt ist schon leer. `lastStepCounter` bleibt.
- `pause()`: `paused = true`, `lastStepCounter = null`; ist die Aufzeichnung schon pausiert, `this`.
- `withLocation`: `this`, wenn `paused`, wenn `accuracyM != null && accuracyM > 25f` oder wenn schon 20.000 Punkte gespeichert sind (Summe über alle Abschnitte). Breite und Länge werden auf 6 Nachkommastellen gerundet (`Math.round(x * 1_000_000.0) / 1_000_000.0`). `this`, wenn der letzte Punkt des letzten Abschnitts weniger als 5,0 m entfernt ist. Sonst kommt `listOf(lat, lon)` ans Ende des letzten Abschnitts; gibt es keinen, entsteht der erste.
- `withStepCounter`: `this`, wenn `paused` oder wenn `counter` gleich `lastStepCounter` ist (dann ändert sich nichts, und `TrackStore.update` schreibt nicht). Ist `lastStepCounter` `null` oder `counter < lastStepCounter`, wird `counter` der neue Ausgangswert und `steps` wird `steps ?: 0`. Sonst `steps = (steps ?: 0) + (counter - lastStepCounter).toInt()` und `lastStepCounter = counter`.
- `route()`: alle Abschnitte mit mindestens 2 Punkten, `null`, wenn keiner bleibt.
- `distanceM()`: Haversine wie im Backend über alle Abschnitte, nicht verbunden, mit `sqrt(a)` höchstens 1 und `Math.round(sum).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()`.
- `startPoint()`: `route()?.first()?.first()` (`[Breite, Länge]`).
- `stepsToSend()`: `steps?.let { minOf(it, 300_000) }`.
- Haversine und die Grenzen (`25f`, `5.0`, `20_000`, `300_000`, `6_371_000.0`) sind `private` in `Track.kt`.

```kotlin
// data/TrackStore.kt
class TrackStore(private val file: File, private val onWriteError: (IOException) -> Unit = {}) {
    val track: StateFlow<Track?>
    @Synchronized fun start(track: Track)                 // ersetzt eine vorhandene Aufzeichnung, schreibt sofort
    @Synchronized fun update(change: (Track) -> Track)    // nur mit Aufzeichnung; liefert change dasselbe Objekt (===), wird nichts geschrieben
    @Synchronized fun clear()                             // löscht track.json und track.json.tmp, track = null
}
```
- Liest die Datei im Konstruktor. Fehlt sie oder ist sie kaputt (`IOException`, `IllegalArgumentException` einschließlich `SerializationException`): `null`.
- Schreiben: Zustand setzen, dann `File(file.path + ".tmp")` schreiben und `Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE)`. Eine `IOException` dabei fängt `TrackStore` ab und gibt sie an `onWriteError` weiter, die Aufzeichnung läuft im Speicher weiter (Begründung als Kommentar an dieser Stelle). `TrackStore` selbst schreibt kein Log, weil es in JVM-Tests läuft; ins Log schreibt den Fehler der `AppContainer` (Abschnitt 6).
- JSON mit eigenem `Json { ignoreUnknownKeys = true }` und `Track.serializer()`. Kein eigener Dispatcher, wie `PendingPhotos`; Aufrufer sind Hauptthread (Dienst, ViewModels) und der Abmelde-Collector im `AppContainer`.
- Dateiname im `AppContainer`: `File(context.noBackupFilesDir, "track.json")`, dazu `onWriteError` mit `Log.w` (Abschnitt 6). Beispiel des Inhalts (Standardwerte wie `paused = false` fehlen):
```json
{"sportLabel":"🏃 Joggen","tracksRoute":true,"countsSteps":true,"segments":[[[48.1642,11.6056],[48.1651,11.6071]],[]],"steps":3120,"lastStepCounter":15230.0}
```

### 6. App: Dienst, Benachrichtigung und Verdrahtung (Task 6)

```kotlin
// recording/Recorder.kt
package de.touchgrass.recording

data class RecordingAccess(
    val fineLocation: Boolean = false,
    val activityRecognition: Boolean = false,
    val notifications: Boolean = false,
    val stepCounter: Boolean = false,
)

data class RecordingParts(val route: Boolean, val steps: Boolean) {
    val any: Boolean get() = route || steps
}

interface Recorder {
    fun access(): RecordingAccess
    fun start(timer: TimerState)
    fun stop()
}

fun recordingParts(track: Track, access: RecordingAccess): RecordingParts =
    RecordingParts(
        route = track.tracksRoute && access.fineLocation,
        steps = track.countsSteps && access.activityRecognition && access.stepCounter,
    )

fun serviceTypes(parts: RecordingParts): Int   // LOCATION (8) für route, HEALTH (256) für steps, verodert; 0 ohne beides

fun recordingPermissions(sport: SportDto?, stepCounter: Boolean, sdkInt: Int): List<String>
// null oder Sportart ohne Aufzeichnung: leer. Sonst in dieser Reihenfolge:
//   tracksRoute: ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION
//   countsSteps && stepCounter && sdkInt >= 29: ACTIVITY_RECOGNITION
//   (tracksRoute || (countsSteps && stepCounter)) && sdkInt >= 33: POST_NOTIFICATIONS
```
Die Konstanten aus `android.Manifest.permission` und `android.content.pm.ServiceInfo` sind Konstanten zur Übersetzungszeit und laufen im JVM-Test; Tests vergleichen mit den Texten (`"android.permission.ACCESS_FINE_LOCATION"` …) und Zahlen.

```kotlin
// recording/AndroidRecorder.kt
class AndroidRecorder(private val context: Context, private val tracks: TrackStore) : Recorder
```
- `access()`: `fineLocation` = `ACCESS_FINE_LOCATION` erteilt; `activityRecognition` = `Build.VERSION.SDK_INT < Build.VERSION_CODES.Q` oder `ACTIVITY_RECOGNITION` erteilt; `notifications` = `NotificationManagerCompat.from(context).areNotificationsEnabled()`; `stepCounter` = `SensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null`. Prüfung über `ContextCompat.checkSelfPermission`.
- `start(timer)`: ohne Aufzeichnung im `TrackStore` nichts. Sonst `parts = recordingParts(track, access())`; ohne `parts.any` nichts. Sonst `ContextCompat.startForegroundService` mit `Intent(context, RecordingService::class.java)` und den Extras `EXTRA_ROUTE = parts.route`, `EXTRA_STEPS = parts.steps`, `EXTRA_STARTED_AT = timer.startedAt.plus(timer.pausedTotal).toEpochMilli()`. Eine `IllegalStateException` (Start aus dem Hintergrund) fängt die Klasse ab und schreibt sie mit `Log.w("TouchGrass", …)` ins Log.
- `stop()`: `context.stopService(Intent(context, RecordingService::class.java))`.

```kotlin
// recording/RecordingService.kt
const val EXTRA_ROUTE = "de.touchgrass.extra.ROUTE"
const val EXTRA_STEPS = "de.touchgrass.extra.STEPS"
const val EXTRA_STARTED_AT = "de.touchgrass.extra.STARTED_AT"

class RecordingService : Service()
```
- Zugriff auf `(application as TouchGrassApp).container.trackStore`.
- `onBind`: `null`. `onCreate`: `trackStore.update(Track::resume)` – jeder Start des Dienstes beginnt einen neuen Abschnitt (Begründung als Kommentar hier).
- `onStartCommand`: sofort `ServiceCompat.startForeground(this, RECORDING_NOTIFICATION_ID, recordingNotification(this, sportLabel, startedAt), serviceTypes(RecordingParts(route, steps)))` mit `sportLabel = trackStore.track.value?.sportLabel.orEmpty()` und den Extras; danach, falls noch nicht geschehen, Standort (`route`) und Schritte (`steps`) anmelden; Rückgabe `START_NOT_STICKY`.
- Standort: nur wenn `ACCESS_FINE_LOCATION` erteilt ist (Prüfung in derselben Funktion). Provider: `if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && LocationManagerCompat.hasProvider(manager, LocationManager.FUSED_PROVIDER)) LocationManager.FUSED_PROVIDER else LocationManager.GPS_PROVIDER`; gibt es den gewählten Anbieter nicht (`LocationManagerCompat.hasProvider`), meldet der Dienst keinen Standort an, es entsteht keine Strecke. Anfrage `LocationRequestCompat.Builder(5_000L).setQuality(LocationRequestCompat.QUALITY_HIGH_ACCURACY).build()`, Executor `ContextCompat.getMainExecutor(this)`, Listener `LocationListenerCompat { trackStore.update { t -> t.withLocation(it.latitude, it.longitude, if (it.hasAccuracy()) it.accuracy else null) } }`.
- Schritte: `SensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)`; fehlt er, nichts. `registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL, 5_000_000)`; `onSensorChanged(event: SensorEvent)` ruft `trackStore.update { it.withStepCounter(event.values[0]) }`, `onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit`.
- `onDestroy`: Standort abmelden (`LocationManagerCompat.removeUpdates` in einer Funktion mit `@SuppressLint("MissingPermission")`), Sensor abmelden, `ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)`. Den Zwischenspeicher fasst `onDestroy` nicht an.

```kotlin
// recording/RecordingNotification.kt
const val RECORDING_CHANNEL = "recording"
const val RECORDING_NOTIFICATION_ID = 1
const val EXTRA_OPEN_TIMER = "de.touchgrass.extra.OPEN_TIMER"

fun recordingNotification(context: Context, sportLabel: String, startedAt: Long): Notification
```
Legt den Kanal an (`NotificationChannelCompat.Builder(RECORDING_CHANNEL, NotificationManagerCompat.IMPORTANCE_LOW).setName("Aufzeichnung")`) und baut mit `NotificationCompat.Builder(context, RECORDING_CHANNEL)`: `setSmallIcon(R.drawable.ic_recording)`, `setContentTitle("TouchGrass zeichnet auf")`, `setContentText(sportLabel)`, `setUsesChronometer(true)`, `setWhen(startedAt)`, `setShowWhen(true)`, `setOngoing(true)`, `setOnlyAlertOnce(true)`, `setCategory(NotificationCompat.CATEGORY_WORKOUT)`, `setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)`, `setContentIntent(PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java).putExtra(EXTRA_OPEN_TIMER, true).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))`.

`app/src/main/res/drawable/ic_recording.xml` (ein weißer Punkt):
```xml
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="#FFFFFFFF"
        android:pathData="M12,4a8,8 0,1 1,0 16a8,8 0,1 1,0 -16z" />
</vector>
```

`AndroidManifest.xml`: nach `ACCESS_FINE_LOCATION` die Berechtigungen `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_LOCATION`, `FOREGROUND_SERVICE_HEALTH`, `ACTIVITY_RECOGNITION`, `POST_NOTIFICATIONS`; im `<application>` vor dem Eintrag `ModuleDependencies`:
```xml
        <service
            android:name=".recording.RecordingService"
            android:exported="false"
            android:foregroundServiceType="location|health" />
```

`AppContainer`:
```kotlin
val trackStore = TrackStore(File(context.noBackupFilesDir, "track.json"), onWriteError = { Log.w("TouchGrass", "track.json nicht geschrieben", it) })
val recorder: Recorder = AndroidRecorder(context, trackStore)
fun restartRecording()
```
- Der Abmelde-Collector (`AuthState.LoggedOut`) ruft zuerst `recorder.stop()` und `trackStore.clear()`, dann wie bisher die Caches und Foto-Ordner; der bestehende Kommentar dort nennt jetzt auch das Beenden der Aufzeichnung. Der `TimerStore` bleibt.
- `restartRecording()`: im `scope` des Containers: wartet mit `session.state.first { it != AuthState.Loading }` und bricht ohne `AuthState.LoggedIn` ab; liest `timerStore.state.first()`; läuft der Timer und ist nicht pausiert und gibt es `trackStore.track.value`, ruft es `recorder.start(timer)`. Kommentar: Android beendet den Dienst etwa nach einem Neustart des Handys oder bei Akku „Eingeschränkt“, beim nächsten Öffnen läuft er weiter.

`MainActivity`:
```kotlin
private var openTimer by mutableStateOf(false)
// onCreate: if (savedInstanceState == null && intent.getBooleanExtra(EXTRA_OPEN_TIMER, false)) openTimer = true
//           setContent { TouchGrassTheme { TouchGrassRoot(container, openTimer, onTimerOpened = { openTimer = false }) } }
override fun onNewIntent(intent: Intent)   // super, dann bei EXTRA_OPEN_TIMER openTimer = true
override fun onResume()                    // super, dann (application as TouchGrassApp).container.restartRecording()
```
`ui/TouchGrassRoot.kt`: `fun TouchGrassRoot(container: AppContainer, openTimer: Boolean = false, onTimerOpened: () -> Unit = {})`, reicht an `TouchGrassNavigation(container, openTimer, onTimerOpened)` weiter. `ui/Navigation.kt`: `fun TouchGrassNavigation(container: AppContainer, openTimer: Boolean = false, onTimerOpened: () -> Unit = {})` mit
```kotlin
LaunchedEffect(openTimer) {
    if (openTimer) {
        navController.navigate(RecordGraph) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
        navController.popBackStack<TimerRoute>(inclusive = false)
        onTimerOpened()
    }
}
```
`popBackStack<T>(inclusive, saveState = false)` gibt es in navigation-runtime 2.10.2 (nachgesehen). `onTimerOpened` setzt `openTimer` in der Activity zurück: Ein Tipp öffnet den Timer genau einmal, auch wenn `TouchGrassNavigation` nach Abmelden und Anmelden in derselben Activity neu entsteht.

### 7. App: Timer und Formular (Task 7 und 8)

**Task 7**
```kotlin
// ui/record/TimerViewModel.kt
data class TimerUiState(
    val sports: List<SportDto> = emptyList(),
    val sportsError: String? = null,
    val sportCode: String? = null,
    val timer: TimerState? = null,
    val error: String? = null,
    val openForm: Boolean = false,
    val track: Track? = null,
    val access: RecordingAccess = RecordingAccess(),
) {
    val recordingLabel: String? get() = if (timer != null) null else sports.firstOrNull { it.code == sportCode }?.recordingLabel()
    val parts: RecordingParts? get() = track?.let { recordingParts(it, access) }
    val hints: List<String> get() = track?.let { recordingHints(it, access) }.orEmpty()
}

class TimerViewModel(
    private val api: SportApi,
    private val timerStore: TimerStore,
    private val tracks: TrackStore,
    private val recorder: Recorder,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {
    fun loadSports()
    fun onSportChange(code: String)
    fun permissionsForStart(sdkInt: Int): List<String>   // recordingPermissions(gewählte Sportart, recorder.access().stepCounter, sdkInt)
    fun refreshAccess()                                  // access = recorder.access(), von TimerScreen bei ON_RESUME
    fun start()
    fun pause()
    fun resume()
    fun stop()
    fun onFormOpened()
}
```
- `init`: wie bisher, dazu `access = recorder.access()` und ein Collector auf `tracks.track` nach `state.track`.
- `refreshAccess()`: `access = recorder.access()`. Erteilt jemand in den Einstellungen eine Berechtigung und kehrt zurück, passen Hinweise und Live-Werte sofort. Den Dienst startet dann `MainActivity.onResume` über `restartRecording()` mit dem neuen Teil: `AndroidRecorder.start` rechnet die Teile mit frischem `access()`. Läuft der Dienst schon, ruft Android nur `onStartCommand` auf, nicht `onCreate`; es meldet die neue Quelle an, und es beginnt kein neuer Abschnitt (Abschnitt 6).
- `start()`: ohne Sportart wie bisher „Bitte eine Sportart wählen.“ Sonst `access = recorder.access()`; zeichnet die Sportart (aus `state.sports`) etwas auf, `tracks.start(Track(sportLabel = sport.label(), tracksRoute = sport.tracksRoute, countsSteps = sport.countsSteps))`, sonst `tracks.clear()`; dann in `viewModelScope` `timerStore.save(timer)` und, wenn es eine Aufzeichnung gibt, `recorder.start(timer)`.
- `pause()`: `recorder.stop()`, `tracks.update(Track::pause)`, Timer pausiert speichern.
- `resume()`: `access = recorder.access()`, Timer fortgesetzt speichern, mit Aufzeichnung `recorder.start(fortgesetzter Timer)`.
- `stop()`: `recorder.stop()`, `tracks.update(Track::pause)`, dann wie bisher pausiert speichern und `openForm = true`.
- `TimerScreen`: ruft oben `rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { viewModel.start() }` auf; „▶ Start“ holt `viewModel.permissionsForStart(Build.VERSION.SDK_INT)` und startet direkt, wenn die Liste leer ist, sonst über den Launcher. Bei `Lifecycle.Event.ON_RESUME` ruft er über `LifecycleEventEffect` `viewModel.refreshAccess()`. Unter der Sportart steht `state.recordingLabel`. Unter der Zeit, solange `state.timer` und `state.parts` da sind: `if (parts.route) „📍 ${formatKm(distance, 2)}“` mit `val distance = remember(track) { track.distanceM() }`, `if (parts.steps) „👟 ${stepsLabel(track.steps ?: 0)}“`, darunter jeder Hinweis aus `state.hints` (`bodySmall`, zentriert).

```kotlin
// ui/record/RecordingFormat.kt
const val NO_FINE_LOCATION = "Ohne genauen Standort keine Strecke."
const val NO_STEP_COUNTER = "Dieses Handy hat keinen Schrittzähler."
const val NO_ACTIVITY_RECOGNITION = "Ohne „Körperliche Aktivität“ keine Schritte."
const val NO_NOTIFICATIONS = "Ohne Benachrichtigungen siehst du die Aufzeichnung nicht in der Statusleiste."

fun SportDto.recordingLabel(): String?
// tracksRoute && countsSteps: „📍 Strecke und 👟 Schritte werden aufgezeichnet“; nur tracksRoute: „📍 Strecke wird aufgezeichnet“;
// nur countsSteps: „👟 Schritte werden aufgezeichnet“; sonst null

fun recordingHints(track: Track, access: RecordingAccess): List<String>
// in dieser Reihenfolge:
//   track.tracksRoute && !access.fineLocation                                  -> NO_FINE_LOCATION
//   track.countsSteps && !access.stepCounter                                    -> NO_STEP_COUNTER
//   track.countsSteps && access.stepCounter && !access.activityRecognition      -> NO_ACTIVITY_RECOGNITION
//   recordingParts(track, access).any && !access.notifications                  -> NO_NOTIFICATIONS
```

**Task 8**
```kotlin
// ui/record/RecordViewModel.kt
data class RecordUiState(
    // … bisherige Felder bis discarded …
    val distanceM: Int? = null,   // fest aus der Aufzeichnung, null ohne gesendete Strecke
    val steps: Int? = null,       // fest aus der Aufzeichnung, null ohne gesendete Schritte
)

class RecordViewModel(
    private val api: SportApi,
    private val timerStore: TimerStore,
    fromTimer: Boolean,
    private val photos: PhotoPreparer,
    private val pending: PendingPhotos,
    private val tracks: TrackStore,
    private val savedState: SavedStateHandle,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel()
```
- `init`: Gibt es kein gesichertes Formular und ist `fromTimer`, setzt das ViewModel `location = GeoPoint(start[0], start[1])` aus `tracks.track.value?.startPoint()` sofort (vor dem Lesen des Timers). Ist `fromTimer`, setzt es danach immer (auch bei gesichertem Formular) `distanceM = track?.route()?.let { track.distanceM() }` und `steps = track?.stepsToSend()`. `distanceM` und `steps` kommen nicht ins `SavedStateHandle`.
- `save()`: `val track = if (current.fromTimer) tracks.track.value else null`; Request mit `route = track?.route()` und `steps = track?.stepsToSend()`. Nach Erfolg mit `fromTimer`: `timerStore.clear()` und `tracks.clear()`. Nach Fehler bleibt der Zwischenspeicher.
- `discard()`: löscht wie bisher erst das Foto, dann sofort `tracks.clear()`, dann im `viewModelScope` `timerStore.clear()`.
- Nachtragen (`fromTimer = false`) liest und löscht den Zwischenspeicher nie.
- `RecordScreen`: direkt unter dem Feld „Dauer in Minuten“ `state.distanceM?.let { „📍 Strecke: ${formatKm(it, 2)}“ }`, darunter `state.fieldErrors["route"]` in `colorScheme.error`, dann `state.steps?.let { „👟 Schritte: ${formatCount(it)}“ }`, darunter `state.fieldErrors["steps"]`.

`ui/Navigation.kt`: `TimerViewModel(container.api, container.timerStore, container.trackStore, container.recorder)` (Task 7); `RecordViewModel(container.api, container.timerStore, fromTimer, container.photoPreparer, container.pendingPhotos, container.trackStore, createSavedStateHandle())` (Task 8).

### 8. App: Anzeige (Task 9 und 10)

**Task 9**
```kotlin
// ui/map/RouteMap.kt
const val ROUTE_FAILED = "Strecke konnte nicht geladen werden."

suspend fun SportApi.routeState(id: Long): UiState<RouteDto>   // UiState.Content(apiCall { route(id) }), bei ApiException UiState.Error(ROUTE_FAILED)
fun RouteDto.lines(): FeatureCollection<LineString, JsonObject?> // je Abschnitt mit mindestens 2 Punkten ein Feature, Position(longitude = p[1], latitude = p[0]), properties null
fun RouteDto.boundingBox(): BoundingBox?                         // BoundingBox(west = min Länge, south = min Breite, east = max Länge, north = max Breite); null ohne Punkte
fun RouteDto.startPoint(): GeoPoint?                             // erster Punkt des ersten nicht leeren Abschnitts
fun RouteDto.endPoint(): GeoPoint?                               // letzter Punkt des letzten nicht leeren Abschnitts

@Composable
fun RouteSection(route: UiState<RouteDto>?)
// null: nichts; Loading: Box(Modifier.fillMaxWidth().aspectRatio(4f / 3f).background(colorScheme.surfaceVariant));
// Error: Text(route.message, color = colorScheme.error); Content: starre Karte (private Composable RouteMap)
```
Starre Karte in `Box(Modifier.fillMaxWidth().aspectRatio(4f / 3f))`: `MaplibreMap(modifier = Modifier.matchParentSize(), baseStyle = BaseStyle.Uri(MAP_STYLE_URL), cameraState = rememberCameraState(firstPosition = CameraPosition(target = Start als Position, zoom = 14.0)), options = MapOptions(renderOptions = RenderOptions(renderMode = RenderOptions.RenderMode.TextureView), gestureOptions = GestureOptions.AllDisabled), onMapLoadFinished = { scope.launch { cameraState.animateTo(boundingBox = bounds, padding = PaddingValues(24.dp)) } })` mit `LineLayer(id = "route-line", source = rememberGeoJsonSource(GeoJsonData.Features(lines)), color = const(primary), width = const(4.dp), cap = const(LineCap.Round), join = const(LineJoin.Round))`, `CircleLayer(id = "route-start", …, color = const(Color.White), radius = const(6.dp), strokeColor = const(primary), strokeWidth = const(3.dp))` und `CircleLayer(id = "route-end", …, color = const(primary), radius = const(6.dp), strokeColor = const(Color.White), strokeWidth = const(2.dp))`; darüber `Box(Modifier.matchParentSize().padding(bottom = 48.dp).pointerInput(Unit) {})` und `Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(48.dp).padding(end = 48.dp).pointerInput(Unit) {})`, durchsichtige Flächen, die alle Berührungen annehmen, ohne sie zu verbrauchen; frei bleibt die Ecke unten rechts mit dem „i“ der Quellenangabe. Den Ausschnitt setzt die Karte erst in `onMapLoadFinished`, weil `newLatLngBounds` die Größe der Karte braucht. Die Karte läuft unter einem eigenen LifecycleOwner, der dem umgebenden folgt und endet, sobald die Karte verschwindet; so ruft MapLibre Compose auch im Fenster `onDestroy` der MapView auf. Dafür hat `RouteMap.kt` die private Klasse `MapLifecycle` (`LifecycleOwner` mit `LifecycleRegistry`), `RouteMap` gibt sie über `CompositionLocalProvider(LocalLifecycleOwner provides mapLifecycle)` an die Karte und setzt sie im letzten `DisposableEffect`, hinter der Karte, beim Verlassen auf `DESTROYED`.

```kotlin
// ui/activities/ActivityDetailViewModel.kt
data class ActivityDetailUiState(
    // … bisherige Felder bis error …
    val route: UiState<RouteDto>? = null,
)
// load(): mit dem Inhalt route = if (activity.hasRoute) UiState.Loading else null, danach bei hasRoute route = api.routeState(id).
// Ein Fehler beim Laden der Strecke ändert activity nicht. Fotowechsel lassen route stehen.

// ui/map/MapViewModel.kt
data class SheetRoute(val activityId: Long, val route: UiState<RouteDto>)
class MapViewModel(private val api: SportApi) : ViewModel() {
    val route: StateFlow<SheetRoute?>
    fun loadRoute(activityId: Long)   // sofort SheetRoute(id, Loading), dann das Ergebnis von api.routeState(id), aber nur, wenn noch dieselbe id gilt
}

// ui/map/Markers.kt
fun ActivityDto.sheetFacts(): String =
    listOfNotNull("$durationMin Minuten", distanceM?.let { formatKm(it, 2) }, steps?.let(::stepsLabel), "~$caloriesKcal kcal").joinToString(" · ")
```
- `ActivityDetailScreen` (Inhalt): `ActivityPhoto(activity)`, `RouteSection(state.route)`, Sportart, Startzeit, „… Minuten“, `activity.distanceM?.let { formatKm(it, 2) }`, `activity.steps?.let(::stepsLabel)`, „~… kcal (geschätzt)“, „… Punkte“, Sichtbarkeit, Beschreibung, wie bisher.
- `MapScreen`: sammelt `viewModel.route`; `ActivityMap(content, route, viewModel::loadRoute)`. Für `selected`: `LaunchedEffect(activity.id) { if (activity.hasRoute) onLoadRoute(activity.id) }`; Strecke des Fensters `if (activity.hasRoute) route?.takeIf { it.activityId == activity.id }?.route ?: UiState.Loading else null`. `ActivitySheet` zeigt `ActivityPhoto`, `RouteSection`, Sportart, `ownerLabel()`, `startedAtLabel()`, `sheetFacts()`, Beschreibung.

**Task 10**
```kotlin
// ui/activities/ActivityFormat.kt
fun ActivityDto.summary(): String =
    listOfNotNull("$durationMin min", distanceM?.let { formatKm(it, 1) }, "~$caloriesKcal kcal", "$points Punkte").joinToString(" · ")

// ui/stats/StatsFormat.kt
fun kmPerWeek(weeks: List<WeekMetersDto>): List<Double> = weeks.map { ((it.meters.toLong() + 50) / 100) / 10.0 }
fun axisStep(values: List<Number>, decimals: Int): Double   // axisStep(max: Int) auf das aufgerundete Maximum in 10^-decimals, durch 10^decimals

// ui/stats/ColumnChart.kt
@Composable
fun ColumnChart(
    values: List<Number>,
    labels: List<String>,
    modifier: Modifier = Modifier,
    valueFormatter: CartesianValueFormatter = CartesianValueFormatter.decimal(),
    decimals: Int = 0,
)
// Schritt der Achse: axisStep(values, decimals); valueFormatter an VerticalAxis.rememberStart

// ui/stats/StatsScreen.kt
@Composable
private fun ChartSection(
    title: String,
    values: List<Number>,
    labels: List<String>,
    empty: String = "Noch keine Daten. Trag eine Aktivität ein, dann erscheint hier ein Diagramm.",
    valueFormatter: CartesianValueFormatter = CartesianValueFormatter.decimal(),
    decimals: Int = 0,
)
// leer, wenn values.none { it.toDouble() > 0 }

// ui/achievements/AchievementsFormat.kt
fun AchievementDto.progressLabel(): String =
    unlockedAt?.let { "Freigeschaltet am ${formatDate(OffsetDateTime.parse(it).toLocalDate())}" } ?: "${formatCount(progress)} / ${formatCount(threshold)}"
```
`StatsCharts` hängt nach „kcal pro Monat (geschätzt)“ an: „Kilometer pro Woche“ mit `kmPerWeek(stats.metersPerWeek)`, `weekLabel`, `empty = "Noch keine Strecken."`, `valueFormatter = remember { CartesianValueFormatter.decimal(DecimalFormat("0.0", DecimalFormatSymbols(Locale.GERMANY))) }`, `decimals = 1`; „Schritte pro Woche“ mit `stats.stepsPerWeek.map { it.steps }`, `weekLabel`, `empty = "Noch keine Schritte."`, `valueFormatter = remember { CartesianValueFormatter.decimal(DecimalFormat("#,##0", DecimalFormatSymbols(Locale.GERMANY))) }`. Beide Formatierer nur in `StatsScreen.kt`, nie in `StatsFormat.kt`. Beispiele: `kmPerWeek` macht aus 2430, 2450, 0 und 12346 Metern 2.4, 2.5, 0.0 und 12.3; `axisStep(listOf(0.0, 0.4), 1)` ist 0.1, `axisStep(listOf(1.5), 1)` 0.5, `axisStep(listOf(0, 156), 0)` wie bisher 50.0.

### 9. UI-Texte wörtlich

| Stelle | Text |
|---|---|
| Timer vor dem Start | „📍 Strecke und 👟 Schritte werden aufgezeichnet“, „📍 Strecke wird aufgezeichnet“, „👟 Schritte werden aufgezeichnet“ |
| Timer live | „📍 2,43 km“, „👟 3.120 Schritte“ („👟 1 Schritt“) |
| Hinweise unter dem Timer | „Ohne genauen Standort keine Strecke.“, „Dieses Handy hat keinen Schrittzähler.“, „Ohne „Körperliche Aktivität“ keine Schritte.“, „Ohne Benachrichtigungen siehst du die Aufzeichnung nicht in der Statusleiste.“ |
| Benachrichtigung | Titel „TouchGrass zeichnet auf“, Text Sportart mit Emoji („🚶 Gehen“), laufende Zeit als Chronometer, Kanal „Aufzeichnung“ |
| Formular | „📍 Strecke: 2,43 km“, „👟 Schritte: 3.120“ |
| Details | „2,43 km“, „3.120 Schritte“; Fehler „Strecke konnte nicht geladen werden.“ |
| Karten-Fenster | „45 Minuten · 2,43 km · 3.120 Schritte · ~480 kcal“; Fehler „Strecke konnte nicht geladen werden.“ |
| Verlauf | „45 min · 2,4 km · ~480 kcal · 75 Punkte“ |
| Statistik | „Kilometer pro Woche“, „Schritte pro Woche“, „Noch keine Strecken.“, „Noch keine Schritte.“ |
| Erfolge | Namen und Beschreibungen aus V9; Fortschritt „3.120 / 10.000“ |
| Backend | „Die Strecke braucht mindestens einen Abschnitt.“, „Die Strecke darf höchstens 20.000 Punkte haben.“, „Jeder Abschnitt der Strecke braucht mindestens 2 Punkte.“, „Die Strecke enthält ungültige Koordinaten.“, „Die Schritte müssen zwischen 0 und 300.000 liegen.“, „Strecke nicht gefunden.“ |

Unverändert bleiben unter anderem „▶ Start“, „⏸ Pause“, „▶ Weiter“, „⏹ Stopp“, „Bitte eine Sportart wählen.“, „Aktivität verwerfen?“ mit „Der Timer wird zurückgesetzt, die gemessene Zeit geht verloren.“ und „Server nicht erreichbar“.

### 10. Test-Fixtures, Fakes und Testhelfer

`app/src/test/java/de/touchgrass/testing/Fakes.kt`:
```kotlin
// Task 4, in FakeSportApi
override suspend fun route(id: Long): RouteDto = notExpected("route")

// Task 6
val recordingSports = listOf(
    SportDto("CYCLING", "Radfahren", "🚴", 7.0, tracksRoute = true),
    SportDto("RUNNING", "Joggen", "🏃", 8.0, tracksRoute = true, countsSteps = true),
    SportDto("YOGA", "Yoga", "🧘", 2.5),
)

// Task 7
class FakeRecorder(
    var granted: RecordingAccess = RecordingAccess(fineLocation = true, activityRecognition = true, notifications = true, stepCounter = true),
) : Recorder {
    val started = mutableListOf<TimerState>()
    var stops = 0
    override fun access(): RecordingAccess = granted
    override fun start(timer: TimerState) { started += timer }
    override fun stop() { stops++ }
}

// Task 9
val testRoute = RouteDto(
    listOf(
        listOf(listOf(48.0, 11.0), listOf(48.01, 11.0)),
        listOf(listOf(48.1, 11.0), listOf(48.11, 11.02)),
    ),
)
```
`testSports` und `testActivity` bleiben unverändert (Sportarten ohne Kennzeichen, Aktivität ohne Strecke); Tests mit Strecke nehmen `testActivity(…).copy(distanceM = …, steps = …, hasRoute = true)`.

App-Tests mit Zwischenspeicher nutzen `@get:Rule val folder = TemporaryFolder()` (in `RecordViewModelTest` schon vorhanden) und `private val tracks by lazy { TrackStore(File(folder.root, "track.json")) }` (ohne `onWriteError`, der Standard `{}` genügt). Eine aufgezeichnete Strecke für Tests entsteht mit `tracks.start(Track("🏃 Joggen", tracksRoute = true, countsSteps = true))` und `tracks.update { it.resume().withLocation(48.0, 11.0, 5f).withLocation(48.1, 11.0, 5f).withStepCounter(1000f).withStepCounter(4120f) }`: Strecke `[[[48.0, 11.0], [48.1, 11.0]]]`, `distanceM()` 11119, `steps` 3120, `startPoint()` `[48.0, 11.0]`. In `RecordViewModelTest` (Task 8) endet der Helfer `recordTrack()` zusätzlich mit `.pause()`, wie nach „⏹ Stopp“: Strecke, `distanceM()`, `steps` und `startPoint()` bleiben gleich, dazu sind `paused` = `true` und `lastStepCounter` = `null`.

Backend: `RouteRoutesTest` und `RouteAccessTest` sind eigene Klassen mit eigenen privaten Helfern (`twoSegments`, `tenKm`; in `RouteRoutesTest` zusätzlich `private fun storedRoutes(): Long = transaction(TestDatabase.database) { ActivityRoutesTable.selectAll().count() }`). `befriend` aus `TestApp.kt` legt Freunde an.

### 11. Einfügestellen in Dateien mehrerer Aufgaben

Alle Anker sind Text vom Stand `086d8b6`, den frühere Aufgaben nicht ändern.

| Datei | Aufgabe | Anker (alter Text) | Änderung |
|---|---|---|---|
| `backend/…/activities/ActivityDtos.kt` | 2 | Klassen `CreateActivityRequest` und `ActivityDto` | Felder am Ende |
| | 3 | `    val newAchievements: List<AchievementDto>,` + `)` (Ende von `CreateActivityResponse`) | `RouteDto` danach |
| `backend/…/activities/ActivityRepository.kt` | 2 | Tabellen, `NewActivity`, `ActivityRecord`, `insert`, `toRecord` | Spalten, Tabelle, Felder, Transaktion |
| | 3 | `            ?.let { it[ActivityPhotosTable.image] }` + `    }` (Ende von `findVisiblePhoto`); Kommentarzeile `    // Die einzige Stelle, die festlegt, wer welche Aktivität sieht. Karte, Details und Fotos nutzen diese Bedingung.` | `findVisibleRoute` danach; Kommentar um „und Strecken“ |
| `backend/…/activities/ActivityService.kt` | 2 | `create`, `toDto` | Prüfen, Distanz, Felder |
| | 3 | `            ?: throw ApiException(HttpStatusCode.NotFound, "NOT_FOUND", "Foto nicht gefunden.")` (Ende von `photo`) | `route()` danach |
| `app/…/ui/activities/ActivityFormat.kt` | 4 | `    Visibility.PUBLIC -> "🌎 Öffentlich"` + `}` (Dateiende) | Formate danach |
| | 10 | `fun ActivityDto.summary(): String = "$durationMin min · ~$caloriesKcal kcal · $points Punkte"` | ersetzen |
| `app/…/ui/activities/ActivityFormatTest.kt` | 4 | `        assertEquals(listOf("🔒 Privat", "👥 Freunde", "🌎 Öffentlich"), Visibility.entries.map { it.label() })` + `    }` | zwei Tests danach |
| | 10 | `        assertEquals("45 min · ~480 kcal · 75 Punkte", activity.summary())` + `    }` | ein Test danach |
| `app/…/testing/Fakes.kt` | 4 | `    override suspend fun deletePhoto(id: Long): Unit = notExpected("deletePhoto")` | `route` danach, Import `RouteDto` |
| | 6 | `    SportDto("RUNNING", "Joggen", "🏃", 8.0),` + `)` (Ende von `testSports`) | `recordingSports` danach |
| | 7 | `    override suspend fun prepare(source: String): File = block(source)` + `}` (Ende von `FakePhotoPreparer`) | `FakeRecorder` danach, Importe `Recorder`, `RecordingAccess` |
| | 9 | `        MonthKcalDto(YearMonth.of(2026, 5).plusMonths(month.toLong()).toString(), kcal)` + `    },` + `)` (Dateiende) | `testRoute` danach |
| `app/…/ui/Navigation.kt` | 6 | `fun TouchGrassNavigation(container: AppContainer) {` und `    val currentDestination = backStackEntry?.destination` | Parameter, `LaunchedEffect` danach |
| | 7 | `                        viewModel = viewModel { TimerViewModel(container.api, container.timerStore) },` | neue Argumente |
| | 8 | `                                container.pendingPhotos,` + `                                createSavedStateHandle(),` | `container.trackStore,` dazwischen |
| `app/…/ui/record/TimerViewModelTest.kt` | 7 | alle fünf Aufrufe enden auf `, clock)` | `replace_all` von `, clock)` zu `, tracks, recorder, clock)` (genau 5 Stellen) |
| `app/…/ui/record/RecordViewModelTest.kt` | 8 | 25 einzeilige Aufrufe mit `pending, ` und 2 mehrzeilige mit der Zeile `            pending,` | `replace_all` von `pending, ` zu `pending, tracks, ` (25 Stellen) und von `            pending,\n` zu `            pending,\n            tracks,\n` (2 Stellen) |

### 12. Testliste je Aufgabe

Namen wörtlich; in Klammern, was der Test mindestens prüft.

**Task 1** (Backend 140 → 142)
- `SportRoutesTest` +1: `Sportarten nennen, ob sie Strecke und Schritte aufzeichnen` (GOLFING, HIKING, RUNNING, WALKING mit beidem; CYCLING, HORSE_RIDING, ROWING, SKIING nur Strecke; 17 ohne; keine nur mit Schritten). Angepasst: `sports liefert alle Sportarten alphabetisch` erwartet `SportDto("RUNNING", "Joggen", "🏃", 8.0, tracksRoute = true, countsSteps = true)`.
- `AchievementRulesTest` +1: `Strecke in Kilometern und Schritte zählen als Summe` (`UserStats(distanceKm = 12, steps = 45_000)` liefert 12 und 45000).
- `AchievementRoutesTest` angepasst: `Liste zeigt alle Achievements mit Fortschritt, leichte zuerst` erwartet Codes `FIRST_ACTIVITY, STREAK_7, DISTANCE_10, RUNNER_10, DISTANCE_100, MINUTES_500, KCAL_1000, MARATHON, STEPS_10000, STEPS_100000`, Fortschritt `1, 3, 0, 3, 0, 60, 561, 60, 0, 0`, Schwellen `1, 7, 10, 10, 100, 500, 1000, 2520, 10000, 100000` und neun `null` bei `unlockedAt`; `ohne Aktivitäten ist nichts freigeschaltet` erwartet 10 Einträge mit Fortschritt 0.

**Task 2** (Backend 142 → 152)
- `ActivityValidationTest` +2: `Strecke höchstens 20000 Punkte, Abschnitte ab 2 Punkten, gültige Koordinaten` (`null`, gültig und genau 20.000 Punkte gehen; 20.001 Punkte, `[]`, ein Abschnitt mit 1 Punkt, Breite 91, Länge 181, Punkt mit 3 Zahlen ergeben `route`); `Schritte zwischen 0 und 300000` (`null`, 0, 300000 gehen; −1 und 300001 ergeben `steps`).
- `RouteDistanceTest` (neu) +3: `ein Grad Breite sind 111195 Meter`, `Punkte eines Abschnitts werden zusammengezählt`, `Abschnitte werden nicht verbunden` (Werte aus Abschnitt 3, dazu 109 Punkte im Wechsel 0°/180° Länge = `Int.MAX_VALUE`).
- `RouteRoutesTest` (neu) +5: `Anlegen mit Strecke und Schritten liefert distanceM, steps und hasRoute` (`twoSegments`, 3120 Schritte: 2224, 3120, `true` in Antwort, Verlauf und Details; eine Zeile in `activity_routes`); `ohne Strecke und Schritte fehlen distanceM und steps, hasRoute ist false`; `ungültige Strecke oder Schritte liefern 400 am Feld` (jede Meldung aus Abschnitt 2 außer 20.000 Punkten, danach ist der Verlauf leer); `Strecke und Schritte schalten Achievements frei` (`tenKm` und 10000 Schritte: `newAchievements` = `FIRST_ACTIVITY, DISTANCE_10, STEPS_10000`); `Löschen der Aktivität oder des Kontos löscht die Strecke` (zwei Aktivitäten mit Strecke, nach dem Löschen der ersten 1 Zeile, nach `DELETE /me` 0).

**Task 3** (Backend 152 → 159)
- `RouteAccessTest` (neu) +4: `eigene Strecke kommt mit allen Abschnitten zurück` (`RouteDto(twoSegments)`); `fremde Strecke nur bei öffentlicher Aktivität oder als Freund` (privat: Freund und Fremder 404; Freunde: Freund 200, Fremder 404; öffentlich: beide 200); `ohne Strecke, ohne Aktivität und mit Id abc liefert 404` (jeweils `ErrorResponse("NOT_FOUND", "Strecke nicht gefunden.")`); `Strecke abrufen braucht eine Anmeldung` (401).
- `StatisticsTest` +2: `Meter pro Woche über acht Wochen, Aktivitäten ohne Strecke zählen 0` (Woche ab 07.09. mit `Int.MAX_VALUE` + 1 m bleibt `Int.MAX_VALUE`); `Schritte pro Woche über acht Wochen`. Der Helfer `fact` bekommt `meters: Int = 0, steps: Int = 0`.
- `StatsRoutesTest` +1: `Kilometer und Schritte pro Woche nach Berliner Wochengrenzen` (Uhr Donnerstag 08.10.2026; Aktivität `2026-10-04T23:30:00+02:00` mit `twoSegments` und 3000 Schritten zählt zur Woche ab 28.09., Aktivität `2026-10-05T00:15:00+02:00` mit `tenKm` und 5000 Schritten zur Woche ab 05.10.: Meter `0, 0, 0, 0, 0, 0, 2224, 11119`, Schritte `0, 0, 0, 0, 0, 0, 3000, 5000`). `ohne Aktivitäten gibt es Nullen und keine Sportarten` prüft zusätzlich acht Nullen in beiden Listen.

**Task 4** (App 152 → 157)
- `SportApiTest` +3: `createActivity schickt Strecke und Schritte mit` (Body genau `{"sportCode":"RUNNING","startedAt":"2026-10-05T09:30:00+02:00","durationMin":45,"route":[[[48.1642,11.6056],[48.1651,11.6071]]],"steps":3120}`); `route lädt die Abschnitte einer Aktivität` (Pfad `/api/activities/7/route`); `Aktivität, Sportart und Statistik lesen die Felder für Strecke und Schritte`.
- `ActivityFormatTest` +2: `Kilometer mit Komma und fester Zahl an Nachkommastellen`; `Schritte mit Tausenderpunkt, ein Schritt in der Einzahl` (Beispiele aus Abschnitt 4).

**Task 5** (App 157 → 168)
- `TrackTest` (neu) +6: `ungenaue Punkte und Punkte unter 5 Metern Abstand fallen weg` (Genauigkeit 25 bleibt, 25,5 fällt weg, ohne Angabe bleibt; ab `[48.0, 11.0]` fällt `[48.00003, 11.0]` (3,3 m) weg, `[48.00006, 11.0]` (6,7 m) bleibt); `in der Pause entstehen weder Punkte noch Schritte, Weiter beginnt einen neuen Abschnitt` (der erste Punkt nach „Weiter“ bleibt, auch 1,1 m neben dem letzten des vorigen Abschnitts); `Schritte zählen ab dem Wert beim Start und beim Weiter` (1000, 1100, Pause, 1500 verworfen, Weiter, 2000, 2050 ergibt 150; derselbe Zählerstand noch einmal liefert dasselbe Objekt); `springt der Schrittzähler nach einem Neustart zurück, zählt die App ab dem neuen Wert weiter` (1000, 1200, 50, 80 ergibt 230); `Live-Distanz verbindet keine Abschnitte, gesendet werden nur Abschnitte ab 2 Punkten` (mit `startPoint()`); `höchstens 20000 Punkte, gesendet höchstens 300000 Schritte` (Track mit 20.000 vorbereiteten Punkten direkt im Konstruktor; 20.000 Punkte im Wechsel zwischen Nord- und Südpol ergeben `distanceM()` = `Int.MAX_VALUE`).
- `TrackStoreTest` (neu) +5: `Aufzeichnung übersteht einen neuen Speicher auf derselben Datei`; `clear löscht Datei und Zustand`; `ohne Aufzeichnung ändert update nichts`; `kaputte Datei ergibt keine Aufzeichnung`; `ein Schreibfehler beendet die Aufzeichnung nicht` (Datei in einem Ordner, den es nicht gibt: `start` wirft nicht, `track` ist die Aufzeichnung, `onWriteError` bekommt genau eine `IOException`).

**Task 6** (App 168 → 171)
- `RecorderTest` (neu, Paket `de.touchgrass.recording`) +3: `aufgezeichnet wird nur, was Sportart, Berechtigung und Sensor erlauben`; `der Dienst bekommt die Typen Standort und Gesundheit passend zu den Teilen` (8, 256, 264, 0); `beim Start fragt die App nur nach dem Nötigen` (RUNNING mit Sensor: API 33 alle vier, API 29 ohne Benachrichtigungen, API 26 nur Standort; RUNNING ohne Sensor API 33: Standort und Benachrichtigungen; CYCLING API 33: Standort und Benachrichtigungen; YOGA und `null`: leer).

**Task 7** (App 171 → 179)
- `TimerViewModelTest` +6 (alle Aufrufe mit `tracks`, `recorder`, Sportarten aus `recordingSports`): `Start mit Strecke und Schritten legt den Zwischenspeicher an und startet den Dienst` (`Track("🏃 Joggen", tracksRoute = true, countsSteps = true)`, `recorder.started` = Timer, `parts` beides, keine Hinweise); `Sportart ohne Aufzeichnung startet keinen Dienst und löscht einen alten Zwischenspeicher` (YOGA); `fehlender genauer Standort und fehlender Schrittzähler erscheinen als Hinweise` (`NO_FINE_LOCATION`, `NO_STEP_COUNTER`; nach `refreshAccess()` mit genauem Standort `parts` nur Strecke und nur noch `NO_STEP_COUNTER`); `Pause beendet den Dienst und vergisst den Zählerstand, Weiter startet ihn neu`; `Stopp beendet den Dienst`; `Distanz und Schritte kommen live aus dem Zwischenspeicher` (11119 und 3120).
- `RecordingFormatTest` (neu) +2: `vor dem Start steht, was die Sportart aufzeichnet`; `Hinweise nennen, was fehlt` (jede Bedingung aus Abschnitt 7, Reihenfolge, kein Benachrichtigungs-Hinweis ohne aufgezeichneten Teil).

**Task 8** (App 179 → 185)
- `RecordViewModelTest` +6: `vom Timer kommen Distanz, Schritte und der Startpunkt als Ort` (11119, 3120, `GeoPoint(48.0, 11.0)`); `Speichern schickt Strecke und Schritte und löscht danach den Zwischenspeicher` (`route` und `steps` im Request, danach `tracks.track.value == null` und keine Datei); `scheitert das Speichern, bleibt der Zwischenspeicher für den nächsten Versuch`; `Verwerfen löscht den Zwischenspeicher`; `Nachtragen schickt nie Strecke oder Schritte` (`fromTimer = false`, Zwischenspeicher bleibt unverändert); `nach dem Beenden der App kommen Distanz und Schritte wieder, der Ort bleibt wie gesichert`.

**Task 9** (App 185 → 193)
- `RouteDataTest` (neu, Paket `de.touchgrass.ui.map`) +2: `Abschnitte werden zu Linien aus Länge und Breite` (`testRoute`; ein Abschnitt mit 1 Punkt ergibt keine Linie); `Ausschnitt, Start und Ziel umfassen die ganze Strecke` (`BoundingBox(west = 11.0, south = 48.0, east = 11.02, north = 48.11)`, `GeoPoint(48.0, 11.0)`, `GeoPoint(48.11, 11.02)`, ohne Punkte `null`).
- `ActivityDetailViewModelTest` +3: `Aktivität mit Strecke lädt die Strecke`; `scheitert das Laden der Strecke, erscheint der Hinweis` (`UiState.Error("Strecke konnte nicht geladen werden.")`, Aktivität bleibt `Content`); `ohne Strecke wird nichts geladen` (`route == null`, kein Aufruf von `route`).
- `MapViewModelTest` +2: `Karten-Fenster lädt die Strecke der angetippten Aktivität` (`SheetRoute(7, UiState.Content(testRoute))`); `scheitert das Laden im Karten-Fenster, erscheint der Hinweis`.
- `MapDataTest` +1: `Fenster nennt Minuten, Kilometer, Schritte und kcal` („45 Minuten · 2,43 km · 3.120 Schritte · ~480 kcal“ und ohne Strecke „45 Minuten · ~480 kcal“).

**Task 10** (App 193 → 196)
- `ActivityFormatTest` +1: `Verlauf nennt die Distanz mit einer Nachkommastelle, ohne Schritte` („45 min · 2,4 km · ~480 kcal · 75 Punkte“).
- `StatsFormatTest` +1: `Kilometer pro Woche mit einer Nachkommastelle` (2.4, 2.5, 0.0, 12.3; Achsenschritt 0,1 bei höchstens 0,4 km, 0,5 bei 1,5 km).
- `AchievementsFormatTest` +1: `Fortschritt mit Tausenderpunkt` („3.120 / 10.000“; „7 / 10“ bleibt).

**Nach Task 10, außerhalb dieses Plans** (App 196 → 205, Backend bleibt bei 159)
- Nachbesserung M9 (`docs/superpowers/plans/2026-12-02-m9-nachbesserung.md`), App 196 → 197: `RecordViewModelTest` +1 `nach dem Speichern ist der Zwischenspeicher weg, bevor der Timer zurückgesetzt ist`. Die übrigen Aufgaben schärfen bestehende Tests, auch im Backend. Dabei heißen vier Tests aus Task 7 und 9 jetzt `Start mit Strecke und Schritten legt den Zwischenspeicher an und startet den Dienst, ein zweiter Start ändert nichts`, `Pause beendet den Dienst und vergisst den Zählerstand, Weiter hebt die Pause auf und startet ihn neu`, `Aktivität mit Strecke lädt die Strecke, ein Fotowechsel lässt sie stehen` und `Karten-Fenster lädt die Strecke der angetippten Aktivität und vergisst sie beim Schließen`.
- Michaels paralleles Laden (Merge `f3f2a36`), App 197 → 205: `CachingSportApiTest` (neu, Paket `de.touchgrass.data`) +3: `Sportarten werden nur einmal beim Server geholt`, `nach einem Fehler wird beim nächsten Mal wieder gefragt`, `gleichzeitige Aufrufe teilen sich eine Anfrage`. Je +1: `ActivityDetailViewModelTest` `Sportarten und Aktivität werden gleichzeitig geladen`, `MapViewModelTest` `Aktivitäten und Sportarten werden gleichzeitig geladen`, `HistoryViewModelTest` `Sportarten und Aktivitäten werden gleichzeitig geladen`, `ProfileViewModelTest` `Profil, Zahlen und Anfragen werden gleichzeitig geladen`, `StatsViewModelTest` `Statistik und Sportarten werden gleichzeitig geladen`.

**Task 11** (keine neuen Tests): Backend 159, App 205.

---

---

### Task 1: Backend – API-Doku, Migration V9, Kennzeichen und Regeltypen

**Files:**
- Modify: `docs/api.md` (zuerst)
- Create: `backend/src/main/resources/db/migration/V9__strecke_schritte.sql`
- Modify: `backend/src/main/kotlin/de/touchgrass/sports/SportRepository.kt`
- Modify: `backend/src/main/kotlin/de/touchgrass/logic/UserStats.kt`
- Test: `backend/src/test/kotlin/de/touchgrass/AchievementRoutesTest.kt` (zwei Tests anpassen)
- Test: `backend/src/test/kotlin/de/touchgrass/SportRoutesTest.kt` (einen Test anpassen, einen ergänzen)
- Test: `backend/src/test/kotlin/de/touchgrass/logic/ProgressLogicTest.kt` (`AchievementRulesTest` ergänzen)
- Modify: `docs/projektdoku/projekttagebuch.md`

**Interfaces:**
- Consumes: vorhandene `SportTypesTable`, `SportDto` und `SportRepository` (`sports/SportRepository.kt`), `enum class Requirement` und `UserStats.valueFor(requirement: Requirement, sportCode: String?): Int` (`logic/UserStats.kt`), `AchievementsTable.requirement = enumerationByName<Requirement>("requirement", 30)` (liest jede Zeile von `achievements` als Enum), Testhelfer `startApp`, `register`, `createActivity` und `activity` aus `TestApp.kt`.
- Produces:
  - `docs/api.md` mit allen API-Änderungen von M9. Task 2 bis 4 bauen darauf.
  - SQL `V9__strecke_schritte.sql`: `sport_types.tracks_route` und `sport_types.counts_steps` (`BOOLEAN NOT NULL DEFAULT FALSE`, gefüllt nach der Zuordnung), `activities.distance_m` und `activities.steps` (`INT`, `NULL` ohne Strecke bzw. Schritte), Tabelle `activity_routes (activity_id BIGINT PRIMARY KEY REFERENCES activities (id) ON DELETE CASCADE, segments TEXT NOT NULL)`, Achievements `DISTANCE_10`, `DISTANCE_100`, `STEPS_10000`, `STEPS_100000`.
  - `SportTypesTable.tracksRoute = bool("tracks_route")`, `SportTypesTable.countsSteps = bool("counts_steps")`; `@Serializable data class SportDto(val code: String, val name: String, val emoji: String, val met: Double, val tracksRoute: Boolean = false, val countsSteps: Boolean = false)`.
  - `enum class Requirement { TOTAL_ACTIVITIES, TOTAL_MINUTES, TOTAL_KCAL, SPORT_ACTIVITIES, STREAK_DAYS, TOTAL_DISTANCE_KM, TOTAL_STEPS }`; `UserStats(…, val distanceKm: Int = 0, val steps: Int = 0)`; `valueFor` liefert für `TOTAL_DISTANCE_KM` den Wert `distanceKm` und für `TOTAL_STEPS` den Wert `steps`. `AchievementService.statsFor` bleibt in dieser Aufgabe unverändert, beide Werte sind bis Task 2 also 0.

- [ ] **Step 1: API-Doku zuerst anpassen**

In `docs/api.md` stehen danach alle API-Änderungen von M9. Task 2 und 3 setzen sie im Backend um, Task 4 in der App. Die Beispiele passen zueinander: Die Strecke aus dem Beispiel von `POST /activities` ist nach Haversine 304 m lang, dieselben Punkte zeigt das Beispiel von `GET /activities/{id}/route`. Zwölf Ersetzungen, jede alte Stelle kommt in der Datei genau einmal vor.

**1. Absatz unter der Tabelle „Fehler“.** Alt:
```
Eine `401` bedeutet außer beim Login immer: Token fehlt oder ist ungültig. Die App meldet sich dann ab. Deshalb liefert auch ein Foto, das man nicht sehen darf, `404` und nie `401`. Alle anderen Fehleingaben sind `400`, nur ein zu großes Foto ist `413`.
```
Neu:
```
Eine `401` bedeutet außer beim Login immer: Token fehlt oder ist ungültig. Die App meldet sich dann ab. Deshalb liefern auch ein Foto und eine Strecke, die man nicht sehen darf, `404` und nie `401`. Alle anderen Fehleingaben sind `400`, nur ein zu großes Foto ist `413`.
```

**2. Objekt Sport.** Alt:
````
**Sport**
```json
{ "code": "RUNNING", "name": "Joggen", "emoji": "🏃", "met": 8.0 }
```
````
Neu:
````
**Sport**
```json
{ "code": "RUNNING", "name": "Joggen", "emoji": "🏃", "met": 8.0, "tracksRoute": true, "countsSteps": true }
```
`tracksRoute`: Bei dieser Sportart zeichnet der Timer der App die Strecke auf. `countsSteps`: Er zählt die Schritte. Beide Felder stehen immer da, auch mit `false`. Welche Sportart was aufzeichnet, steht in der Datenbank und ändert sich nur per Migration.
````

**3. Objekt Activity, Ende des JSON-Blocks und Absatz darunter.** Alt:
````
  "visibility": "PRIVATE",
  "photoVersion": 7
}
```
`latitude`, `longitude`, `description` und `photoVersion` fehlen, wenn nicht gesetzt. `mine` ist `true`, wenn die Aktivität dem angemeldeten Benutzer gehört, `friend`, wenn sie von einem Freund stammt. `visibility`: `PRIVATE` | `FRIENDS` | `PUBLIC`. `photoVersion` gibt es nur bei Aktivitäten mit Foto. Jedes Hochladen vergibt eine neue Nummer, die sich nie wiederholt, auch nicht nach dem Entfernen und erneuten Hochladen.
````
Neu:
````
  "visibility": "PRIVATE",
  "photoVersion": 7,
  "distanceM": 2430,
  "steps": 3120,
  "hasRoute": true
}
```
`latitude`, `longitude`, `description`, `photoVersion`, `distanceM` und `steps` fehlen, wenn nicht gesetzt. `mine` ist `true`, wenn die Aktivität dem angemeldeten Benutzer gehört, `friend`, wenn sie von einem Freund stammt. `visibility`: `PRIVATE` | `FRIENDS` | `PUBLIC`. `photoVersion` gibt es nur bei Aktivitäten mit Foto. Jedes Hochladen vergibt eine neue Nummer, die sich nie wiederholt, auch nicht nach dem Entfernen und erneuten Hochladen. `distanceM` ist die Länge der aufgezeichneten Strecke in ganzen Metern und fehlt ohne Strecke, `steps` sind die gezählten Schritte und fehlen ohne Schritte. `hasRoute` steht immer da und ist genau dann `true`, wenn es eine Strecke gibt (dann gibt es auch `distanceM`). Die Punkte der Strecke liefert nur `GET /activities/{id}/route`.
````

**4. Tabelle „Endpunkte“, neue letzte Zeile.** Alt:
```
| PUT, GET, DELETE | `/activities/{id}/photo` | M8 |
```
Neu:
```
| PUT, GET, DELETE | `/activities/{id}/photo` | M8 |
| GET | `/activities/{id}/route` | M9 |
```

**5. `### DELETE /me`.** Alt:
```
Löscht das Konto mit allen Aktivitäten und ihren Fotos, Achievements, Freundschaften und Anfragen. `204` ohne Inhalt.
```
Neu:
```
Löscht das Konto mit allen Aktivitäten und ihren Fotos und Strecken, Achievements, Freundschaften und Anfragen. `204` ohne Inhalt.
```

**6. `### POST /activities`, Ende des Beispiels und Absatz darunter.** Alt:
````
  "description": "Schöne Runde",
  "visibility": "PRIVATE"
}
```
`latitude`, `longitude`, `description` optional. `visibility` optional, Standard `PRIVATE`. `FRIENDS` sehen nur Freunde, `PUBLIC` alle.
````
Neu:
````
  "description": "Schöne Runde",
  "visibility": "PRIVATE",
  "route": [[[48.1642, 11.6056], [48.1651, 11.6071]], [[48.1702, 11.6123], [48.1710, 11.6140]]],
  "steps": 3120
}
```
`latitude`, `longitude`, `description`, `route` und `steps` optional. `visibility` optional, Standard `PRIVATE`. `FRIENDS` sehen nur Freunde, `PUBLIC` alle.

`route` ist die im Timer aufgezeichnete Strecke: eine Liste von Abschnitten, jeder Abschnitt eine Liste von Punkten `[Breite, Länge]` (erst `latitude`, dann `longitude`, anders als in GeoJSON). Abschnitte entstehen durch Pausen und werden nicht verbunden. Der Server rechnet daraus `distanceM`: die Abstände aufeinanderfolgender Punkte jedes Abschnitts nach der Haversine-Formel mit dem Erdradius 6.371.000 m, zusammengezählt und auf ganze Meter gerundet. `steps` sind die im Timer gezählten Schritte. Ob die Sportart Strecke oder Schritte aufzeichnet, prüft der Server nicht. Punkte, kcal, Wochenziel und Leaderboard rechnen weiter nur mit `durationMin`. Strecke und Schritte lassen sich nach dem Anlegen nicht mehr ändern.
````

**7. Antwort `201` von `POST /activities`.** Alt:
```
  "activity": { "id": 42, "username": "max_m", "mine": true, "friend": false, "sportCode": "RUNNING", "startedAt": "2026-10-04T09:30:00+02:00", "durationMin": 48, "caloriesKcal": 512, "points": 78, "latitude": 48.1642, "longitude": 11.6056, "description": "Schöne Runde", "visibility": "PRIVATE" },
```
Neu:
```
  "activity": { "id": 42, "username": "max_m", "mine": true, "friend": false, "sportCode": "RUNNING", "startedAt": "2026-10-04T09:30:00+02:00", "durationMin": 48, "caloriesKcal": 512, "points": 78, "latitude": 48.1642, "longitude": 11.6056, "description": "Schöne Runde", "visibility": "PRIVATE", "distanceM": 304, "steps": 3120, "hasRoute": true },
```

**8. Fehlertabelle von `POST /activities`.** Alt:
```
| `description` | länger als 500 Zeichen |
```
Neu:
```
| `description` | länger als 500 Zeichen |
| `route` | leer, mehr als 20.000 Punkte, ein Abschnitt mit weniger als 2 Punkten oder ungültige Koordinaten |
| `steps` | nicht 0–300.000 |

`route` und `steps` prüft der Server nach allen anderen Feldern, in dieser Reihenfolge, und meldet die erste verletzte Regel:

| Prüfung | Status | `error` | `field` | `message` |
|---|---|---|---|---|
| `route` ist `[]` | 400 | `VALIDATION_ERROR` | `route` | Die Strecke braucht mindestens einen Abschnitt. |
| mehr als 20.000 Punkte über alle Abschnitte | 400 | `VALIDATION_ERROR` | `route` | Die Strecke darf höchstens 20.000 Punkte haben. |
| ein Abschnitt mit weniger als 2 Punkten | 400 | `VALIDATION_ERROR` | `route` | Jeder Abschnitt der Strecke braucht mindestens 2 Punkte. |
| ein Punkt nicht genau 2 Zahlen, Breite außerhalb −90…90 oder Länge außerhalb −180…180 | 400 | `VALIDATION_ERROR` | `route` | Die Strecke enthält ungültige Koordinaten. |
| `steps` außerhalb 0…300.000 | 400 | `VALIDATION_ERROR` | `steps` | Die Schritte müssen zwischen 0 und 300.000 liegen. |
```

**9. `### DELETE /activities/{id}`.** Alt:
```
Löscht die Aktivität mit ihrem Foto. `204` ohne Inhalt. Fehler: `403 FORBIDDEN` (fremde Aktivität), `404 NOT_FOUND`.
```
Neu:
```
Löscht die Aktivität mit ihrem Foto und ihrer Strecke. `204` ohne Inhalt. Fehler: `403 FORBIDDEN` (fremde Aktivität), `404 NOT_FOUND`.
```

**10. Neuer Abschnitt nach `### DELETE /activities/{id}/photo`, vor `### GET /map/activities`.** Alt:
```
Entfernt das Foto. `204` ohne Inhalt, auch wenn keins da war. Fehler: `403 FORBIDDEN` (fremde Aktivität), `404 NOT_FOUND` (Aktivität fehlt).
```
Neu:
````
Entfernt das Foto. `204` ohne Inhalt, auch wenn keins da war. Fehler: `403 FORBIDDEN` (fremde Aktivität), `404 NOT_FOUND` (Aktivität fehlt).

### GET /activities/{id}/route

`200`
```json
{ "segments": [[[48.1642, 11.6056], [48.1651, 11.6071]], [[48.1702, 11.6123], [48.1710, 11.6140]]] }
```
Die Punkte der Strecke, wie sie beim Anlegen kamen: Abschnitte aus Punkten `[Breite, Länge]`, die nicht verbunden werden. Die Strecke sieht, wer die Aktivität sehen darf (wie bei `GET /activities/{id}`). Fehler: `404 NOT_FOUND` „Strecke nicht gefunden.“, wenn es die Aktivität nicht gibt, man sie nicht sehen darf, sie keine Strecke hat oder die Id keine Zahl ist. Ohne Token `401`.
````

**11. `### GET /achievements`** (mit `DISTANCE_10` und `RUNNER_10` gibt es zum ersten Mal zwei Achievements mit derselben Schwelle). Alt:
```
`200`: Liste aller `Achievement`, freigeschaltete mit `unlockedAt`, sortiert nach `threshold`. Der Aufruf schaltet auch Achievements frei, die schon erfüllt, aber noch nicht eingetragen sind (z. B. durch Aktivitäten aus der Zeit vor den Achievements).
```
Neu:
```
`200`: Liste aller `Achievement`, freigeschaltete mit `unlockedAt`, sortiert nach `threshold`, bei gleicher Schwelle nach `code`. Der Aufruf schaltet auch Achievements frei, die schon erfüllt, aber noch nicht eingetragen sind (z. B. durch Aktivitäten aus der Zeit vor den Achievements).
```

**12. `### GET /stats`, Ende des Beispiels und Absatz darunter.** Alt:
````
  "kcalPerMonth": [ { "month": "2026-05", "kcal": 3400 } ]
}
```
`minutesPerWeek` hat immer 8 Einträge (älteste zuerst, auch mit 0, der letzte ist die laufende Woche), `kcalPerMonth` immer 6 (der letzte ist der laufende Monat). `activitiesPerSport` enthält nur Sportarten mit Aktivitäten, die häufigste zuerst, bei Gleichstand nach `sportCode`.
````
Neu:
````
  "kcalPerMonth": [ { "month": "2026-05", "kcal": 3400 } ],
  "metersPerWeek": [ { "weekStart": "2026-08-31", "meters": 2430 } ],
  "stepsPerWeek": [ { "weekStart": "2026-08-31", "steps": 3120 } ]
}
```
`minutesPerWeek`, `metersPerWeek` und `stepsPerWeek` haben immer 8 Einträge für dieselben Wochen (älteste zuerst, auch mit 0, der letzte ist die laufende Woche), `kcalPerMonth` immer 6 (der letzte ist der laufende Monat). `metersPerWeek` zählt die Länge der Strecken in ganzen Metern, `stepsPerWeek` die Schritte. Eine Aktivität zählt in der Woche, in der sie beginnt, Aktivitäten ohne Strecke bzw. Schritte zählen 0. `activitiesPerSport` enthält nur Sportarten mit Aktivitäten, die häufigste zuerst, bei Gleichstand nach `sportCode`.
````

- [ ] **Step 2: Achievement-Tests auf zehn Achievements anpassen**

In `backend/src/test/kotlin/de/touchgrass/AchievementRoutesTest.kt` im Test `Liste zeigt alle Achievements mit Fortschritt, leichte zuerst`. Alt:
```kotlin
        assertEquals(listOf("FIRST_ACTIVITY", "STREAK_7", "RUNNER_10", "MINUTES_500", "KCAL_1000", "MARATHON"), list.map { it.code })
        assertEquals(listOf(1, 3, 3, 60, 561, 60), list.map { it.progress })
        assertEquals(listOf(1, 7, 10, 500, 1000, 2520), list.map { it.threshold })
        assertNotNull(list.first().unlockedAt)
        assertEquals(listOf(null, null, null, null, null), list.drop(1).map { it.unlockedAt })
```
Neu:
```kotlin
        assertEquals(
            listOf("FIRST_ACTIVITY", "STREAK_7", "DISTANCE_10", "RUNNER_10", "DISTANCE_100", "MINUTES_500", "KCAL_1000", "MARATHON", "STEPS_10000", "STEPS_100000"),
            list.map { it.code },
        )
        assertEquals(listOf(1, 3, 0, 3, 0, 60, 561, 60, 0, 0), list.map { it.progress })
        assertEquals(listOf(1, 7, 10, 10, 100, 500, 1000, 2520, 10000, 100000), list.map { it.threshold })
        assertNotNull(list.first().unlockedAt)
        assertEquals(List(9) { null }, list.drop(1).map { it.unlockedAt })
```

Im Test `ohne Aktivitäten ist nichts freigeschaltet`. Alt:
```kotlin
        assertEquals(6, list.size)
        assertNull(list.firstOrNull { it.unlockedAt != null })
        assertEquals(List(6) { 0 }, list.map { it.progress })
```
Neu:
```kotlin
        assertEquals(10, list.size)
        assertNull(list.firstOrNull { it.unlockedAt != null })
        assertEquals(List(10) { 0 }, list.map { it.progress })
```
Die Reihenfolge kommt aus `AchievementRepository.all()` (Schwelle, dann Code): `DISTANCE_10` steht vor `RUNNER_10`, beide mit Schwelle 10. Die drei Läufe zu je 20 Minuten haben keine Strecke und keine Schritte, deshalb stehen die vier neuen Achievements bei 0.

- [ ] **Step 3: Angepasste Tests gegen den alten Code ausführen, sie müssen scheitern**

Run (im Ordner `backend`): `.\gradlew.bat --no-daemon -q test --tests 'de.touchgrass.AchievementRoutesTest'`
Expected: BUILD FAILED, `backend\build\test-results\test\TEST-de.touchgrass.AchievementRoutesTest.xml` meldet `tests="6" skipped="0" failures="2" errors="0"`. Ohne V9 gibt es nur sechs Achievements: `Liste zeigt alle Achievements mit Fortschritt, leichte zuerst` scheitert an der Liste der Codes, `ohne Aktivitäten ist nichts freigeschaltet` an der Anzahl (10 erwartet, 6 bekommen). Die anderen vier Tests bleiben grün.

- [ ] **Step 4: Tests für Kennzeichen und Regeltypen schreiben**

In `backend/src/test/kotlin/de/touchgrass/SportRoutesTest.kt` vier Stellen.

Alt:
```kotlin
import io.ktor.client.request.get
import io.ktor.http.HttpStatusCode
```
Neu:
```kotlin
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
```

Alt:
```kotlin
import kotlin.test.assertEquals
```
Neu:
```kotlin
import kotlin.test.assertEquals
import kotlin.test.assertTrue
```

Im Test `sports liefert alle Sportarten alphabetisch`. Alt:
```kotlin
        assertEquals(SportDto("RUNNING", "Joggen", "🏃", 8.0), sports.single { it.code == "RUNNING" })
```
Neu:
```kotlin
        assertEquals(SportDto("RUNNING", "Joggen", "🏃", 8.0, tracksRoute = true, countsSteps = true), sports.single { it.code == "RUNNING" })
```

Am Ende der Klasse. Alt:
```kotlin
        assertEquals(HttpStatusCode.Unauthorized, client.get("/api/sports").status)
    }
}
```
Neu:
```kotlin
        assertEquals(HttpStatusCode.Unauthorized, client.get("/api/sports").status)
    }

    @Test
    fun `Sportarten nennen, ob sie Strecke und Schritte aufzeichnen`() = testApplication {
        val client = startApp()
        val token = client.register("max_m").token

        val sports = client.get("/api/sports") { bearerAuth(token) }.body<List<SportDto>>()
        val json = client.get("/api/sports") { bearerAuth(token) }.bodyAsText()

        assertEquals(listOf("GOLFING", "HIKING", "RUNNING", "WALKING"), sports.filter { it.tracksRoute && it.countsSteps }.map { it.code }.sorted())
        assertEquals(listOf("CYCLING", "HORSE_RIDING", "ROWING", "SKIING"), sports.filter { it.tracksRoute && !it.countsSteps }.map { it.code }.sorted())
        assertEquals(emptyList(), sports.filter { !it.tracksRoute && it.countsSteps }.map { it.code })
        assertEquals(17, sports.count { !it.tracksRoute && !it.countsSteps })
        assertTrue("\"tracksRoute\":false,\"countsSteps\":false" in json)
    }
}
```
Die letzte Prüfung liest das JSON selbst: Auch Sportarten ohne Aufzeichnung schicken beide Felder mit `false`, wie es `docs/api.md` zusagt. Der erste Test vergleicht `FISHING` weiter mit `SportDto("FISHING", "Angeln", "🎣", 3.7)`, das passt dank der Standardwerte `false`.

In `backend/src/test/kotlin/de/touchgrass/logic/ProgressLogicTest.kt`, Ende der Klasse `AchievementRulesTest`. Alt:
```kotlin
        assertEquals(10, AchievementRules.progress(3, 10, unlocked = true))
    }
}
```
Neu:
```kotlin
        assertEquals(10, AchievementRules.progress(3, 10, unlocked = true))
    }

    @Test
    fun `Strecke in Kilometern und Schritte zählen als Summe`() {
        val tracked = UserStats(distanceKm = 12, steps = 45_000)

        assertEquals(12, tracked.valueFor(Requirement.TOTAL_DISTANCE_KM, null))
        assertEquals(45_000, tracked.valueFor(Requirement.TOTAL_STEPS, null))
        assertEquals(0, stats.valueFor(Requirement.TOTAL_DISTANCE_KM, null))
        assertEquals(0, stats.valueFor(Requirement.TOTAL_STEPS, null))
    }
}
```
`stats` ist die Eigenschaft der Klasse, ohne Strecke und Schritte. Die Summen über die Aktivitäten bildet `AchievementService.statsFor` in Task 2, geprüft in `RouteRoutesTest`.

- [ ] **Step 5: Tests ausführen, sie müssen scheitern**

Run (im Ordner `backend`): `.\gradlew.bat --no-daemon -q test --tests 'de.touchgrass.SportRoutesTest' --tests 'de.touchgrass.logic.AchievementRulesTest'`
Expected: BUILD FAILED, Kompilierfehler in `compileTestKotlin`, u. a. `No parameter with name 'tracksRoute' found.`, `Unresolved reference 'tracksRoute'.`, `No parameter with name 'distanceKm' found.` und `Unresolved reference 'TOTAL_DISTANCE_KM'.`

- [ ] **Step 6: Migration V9 anlegen**

`backend/src/main/resources/db/migration/V9__strecke_schritte.sql`:
```sql
ALTER TABLE sport_types ADD COLUMN tracks_route BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE sport_types ADD COLUMN counts_steps BOOLEAN NOT NULL DEFAULT FALSE;

UPDATE sport_types SET tracks_route = TRUE, counts_steps = TRUE
WHERE code IN ('WALKING', 'RUNNING', 'HIKING', 'GOLFING');

UPDATE sport_types SET tracks_route = TRUE
WHERE code IN ('CYCLING', 'HORSE_RIDING', 'ROWING', 'SKIING');

ALTER TABLE activities ADD COLUMN distance_m INT;
ALTER TABLE activities ADD COLUMN steps INT;

CREATE TABLE activity_routes (
    activity_id BIGINT PRIMARY KEY REFERENCES activities (id) ON DELETE CASCADE,
    segments    TEXT   NOT NULL
);

INSERT INTO achievements (code, name, description, emoji, requirement, threshold, sport_code) VALUES
    ('DISTANCE_10',  'Unterwegs',               '10 km mit aufgezeichneter Strecke',  '🗺️', 'TOTAL_DISTANCE_KM', 10,     NULL),
    ('DISTANCE_100', 'Hundert Kilometer',       '100 km mit aufgezeichneter Strecke', '🛣️', 'TOTAL_DISTANCE_KM', 100,    NULL),
    ('STEPS_10000',  'Zehntausend Schritte',    '10.000 Schritte gezählt',            '👟', 'TOTAL_STEPS',       10000,  NULL),
    ('STEPS_100000', 'Hunderttausend Schritte', '100.000 Schritte gezählt',           '🦶', 'TOTAL_STEPS',       100000, NULL);
```
Die übrigen 17 Sportarten behalten den Standard `FALSE`. Die Spalten `distance_m` und `steps` und die Tabelle `activity_routes` nutzt der Code erst ab Task 2; Exposed liest nur Spalten, die in `ActivitiesTable` stehen, und neue Zeilen bekommen bis dahin `NULL`. `requirement` liest das Backend als Enum `Requirement`. Ohne Step 8 scheitert deshalb jedes Lesen der Achievements, Migration und Enum gehören in dieselbe Aufgabe. `TestDatabase.reset()` (`TRUNCATE users … CASCADE`) leert `activity_routes` über die Fremdschlüssel mit. Bei Neon spielt Flyway V9 beim ersten Start nach dem Push ein (Task 11). Bis Render umschaltet, läuft noch die alte Version und scheitert an den neuen Achievements (500); deshalb während des Deploys nichts speichern (Ausführungshinweise).

- [ ] **Step 7: Kennzeichen der Sportarten**

In `backend/src/main/kotlin/de/touchgrass/sports/SportRepository.kt` zwei Stellen.

Alt:
```kotlin
    val met = decimal("met", 4, 1)
    override val primaryKey = PrimaryKey(code)
}

@Serializable
data class SportDto(val code: String, val name: String, val emoji: String, val met: Double)
```
Neu:
```kotlin
    val met = decimal("met", 4, 1)
    val tracksRoute = bool("tracks_route")
    val countsSteps = bool("counts_steps")
    override val primaryKey = PrimaryKey(code)
}

@Serializable
data class SportDto(
    val code: String,
    val name: String,
    val emoji: String,
    val met: Double,
    val tracksRoute: Boolean = false,
    val countsSteps: Boolean = false,
)
```

Alt:
```kotlin
        met = this[SportTypesTable.met].toDouble(),
    )
```
Neu:
```kotlin
        met = this[SportTypesTable.met].toDouble(),
        tracksRoute = this[SportTypesTable.tracksRoute],
        countsSteps = this[SportTypesTable.countsSteps],
    )
```
Das Backend-JSON hat `encodeDefaults = true`, beide Felder stehen also auch mit `false` in jeder Antwort. `ActivityService` nutzt von `SportDto` weiter nur `code` und `met`.

- [ ] **Step 8: Regeltypen für Distanz und Schritte**

In `backend/src/main/kotlin/de/touchgrass/logic/UserStats.kt` drei Stellen.

Alt:
```kotlin
enum class Requirement { TOTAL_ACTIVITIES, TOTAL_MINUTES, TOTAL_KCAL, SPORT_ACTIVITIES, STREAK_DAYS }
```
Neu:
```kotlin
enum class Requirement { TOTAL_ACTIVITIES, TOTAL_MINUTES, TOTAL_KCAL, SPORT_ACTIVITIES, STREAK_DAYS, TOTAL_DISTANCE_KM, TOTAL_STEPS }
```

Alt:
```kotlin
    val longestStreak: Int = 0,
) {
```
Neu:
```kotlin
    val longestStreak: Int = 0,
    val distanceKm: Int = 0,
    val steps: Int = 0,
) {
```

Alt:
```kotlin
        Requirement.STREAK_DAYS -> longestStreak
    }
```
Neu:
```kotlin
        Requirement.STREAK_DAYS -> longestStreak
        Requirement.TOTAL_DISTANCE_KM -> distanceKm
        Requirement.TOTAL_STEPS -> steps
    }
```
`distanceKm` sind ganze Kilometer, `AchievementService` füllt beide Werte in Task 2. Bis dahin sind sie 0, und keins der vier neuen Achievements wird freigeschaltet.

- [ ] **Step 9: Tests ausführen**

Run (im Ordner `backend`): `.\gradlew.bat --no-daemon -q test --tests 'de.touchgrass.SportRoutesTest' --tests 'de.touchgrass.logic.AchievementRulesTest' --tests 'de.touchgrass.AchievementRoutesTest'`
Expected: keine Ausgabe. `TEST-de.touchgrass.SportRoutesTest.xml` meldet `tests="3" skipped="0" failures="0" errors="0"`, `TEST-de.touchgrass.logic.AchievementRulesTest.xml` `tests="4" … failures="0" errors="0"`, `TEST-de.touchgrass.AchievementRoutesTest.xml` `tests="6" … failures="0" errors="0"`.

- [ ] **Step 10: Alle Backend-Tests**

Run (im Ordner `backend`): `.\gradlew.bat --no-daemon -q test`
Expected: keine Ausgabe, 142 Tests grün (140 bisherige, je 1 neuer in `SportRoutesTest` und `AchievementRulesTest`), in keiner `TEST-*.xml` stehen `failures` oder `errors` über 0. `HealthRoutesTest` und `DatabaseFactoryTest` zählen weiter 25 Sportarten.

- [ ] **Step 11: Projekttagebuch ergänzen**

In `docs/projektdoku/projekttagebuch.md` diesen Punkt als letzte Zeile ans Ende des Abschnitts des Arbeitstags (`## TT.MM.JJJJ – …`) setzen:
```markdown
- **M9 Strecke und Schritte, Backend – API-Doku, Migration und Kennzeichen:** Die API-Doku beschreibt vorab alle Änderungen von M9: `route` und `steps` beim Anlegen mit ihren Prüfregeln, `distanceM`, `steps` und `hasRoute` an jeder Aktivität, den neuen Abruf `GET /api/activities/{id}/route`, Meter und Schritte pro Woche in der Statistik und die Kennzeichen `tracksRoute` und `countsSteps` der Sportarten. Migration V9 legt fest, welche Sportarten Strecke und Schritte aufzeichnen (Gehen, Joggen, Wandern und Golf beides, Radfahren, Reiten, Rudern und Skifahren nur die Strecke), ergänzt die Aktivitäten um `distance_m` und `steps`, legt die Tabelle `activity_routes` an und bringt vier Achievements mit den neuen Regeltypen `TOTAL_DISTANCE_KM` und `TOTAL_STEPS`. Backend 142 Tests.
```
Nennt die Überschrift dieses Abschnitts M9 noch nicht, `, M9 Strecke und Schritte` anhängen, am 01.12.2026 also `## 01.12.2026 – Test der Fotos, Nachträge zur Doku, Reiter unter Erfolge, M9 Strecke und Schritte`. Gibt es für den Arbeitstag noch keinen Abschnitt, zuerst am Dateiende nach einer Leerzeile `## [Datum des Arbeitstags] – M9 Strecke und Schritte` anlegen (Datum als `TT.MM.JJJJ`) und den Punkt darunter setzen.

- [ ] **Step 12: Commit**

Im Wurzelordner:
```bash
git add docs/api.md docs/projektdoku/projekttagebuch.md backend/src/main/resources/db/migration/V9__strecke_schritte.sql backend/src/main/kotlin/de/touchgrass/sports/SportRepository.kt backend/src/main/kotlin/de/touchgrass/logic/UserStats.kt backend/src/test/kotlin/de/touchgrass/AchievementRoutesTest.kt backend/src/test/kotlin/de/touchgrass/SportRoutesTest.kt backend/src/test/kotlin/de/touchgrass/logic/ProgressLogicTest.kt
git commit -m "Strecke und Schritte: API-Doku, Migration V9, Kennzeichen der Sportarten und neue Achievement-Regeln" -m "Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
```

---

### Task 2: Backend – Strecke und Schritte beim Anlegen

**Files:**
- Create: `backend/src/main/kotlin/de/touchgrass/logic/RouteDistance.kt`
- Modify: `backend/src/main/kotlin/de/touchgrass/activities/ActivityValidation.kt`
- Modify: `backend/src/main/kotlin/de/touchgrass/activities/ActivityDtos.kt`, `ActivityRepository.kt`, `ActivityService.kt`
- Modify: `backend/src/main/kotlin/de/touchgrass/achievements/AchievementService.kt`
- Modify: `backend/src/test/kotlin/de/touchgrass/TestApp.kt`
- Test: `backend/src/test/kotlin/de/touchgrass/activities/ActivityValidationTest.kt` (ergänzen)
- Test: `backend/src/test/kotlin/de/touchgrass/logic/RouteDistanceTest.kt` (neu)
- Test: `backend/src/test/kotlin/de/touchgrass/RouteRoutesTest.kt` (neu)
- Modify: `docs/projektdoku/projekttagebuch.md`

**Interfaces:**
- Consumes: aus Task 1 die Spalten `activities.distance_m` und `activities.steps`, die Tabelle `activity_routes`, die Achievements `DISTANCE_10`, `DISTANCE_100`, `STEPS_10000`, `STEPS_100000` und `UserStats.distanceKm`, `UserStats.steps`; vorhanden `validationError(field: String, message: String): Nothing` (`plugins/StatusPages.kt`), `ActivityRepository`, `ActivityService.create`, `AchievementService.statsFor`, Testhelfer `startApp`, `register`, `createActivity`, `jsonBody` aus `TestApp.kt`.
- Produces:
  - `object RouteDistance { fun meters(segments: List<List<List<Double>>>): Int }` in `logic/RouteDistance.kt`.
  - Im `object ActivityValidation`: `const val MAX_ROUTE_POINTS: Int = 20_000`, `const val MAX_STEPS: Int = 300_000`, `fun route(segments: List<List<List<Double>>>?)`, `fun steps(value: Int?)`.
  - `CreateActivityRequest.route: List<List<List<Double>>>? = null`, `CreateActivityRequest.steps: Int? = null`; `ActivityDto.distanceM: Int? = null`, `ActivityDto.steps: Int? = null`, `ActivityDto.hasRoute: Boolean = false`, jeweils am Ende der Klasse.
  - `ActivitiesTable.distanceM = integer("distance_m").nullable()`, `ActivitiesTable.steps = integer("steps").nullable()`; `object ActivityRoutesTable : Table("activity_routes") { val activityId = long("activity_id"); val segments = text("segments"); override val primaryKey = PrimaryKey(activityId) }`.
  - `NewActivity(…, val distanceM: Int?, val steps: Int?, val route: List<List<List<Double>>>?)`, `ActivityRecord(…, val distanceM: Int?, val steps: Int?)`.
  - `ActivityRepository`: `private val routeJson = Json`; `insert(activity: NewActivity): Long` schreibt Aktivität und, wenn `route != null`, eine Zeile in `activity_routes` (`routeJson.encodeToString(route)`) in einer Transaktion.
  - `ActivityService.create` prüft `route` und `steps`, rechnet `distanceM` und gibt alles an `NewActivity`; `toDto` setzt `distanceM`, `steps` und `hasRoute = distanceM != null`.
  - `AchievementService.statsFor`: `distanceKm = (all.sumOf { (it.distanceM ?: 0).toLong() } / 1000).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()`, `steps = all.sumOf { (it.steps ?: 0).toLong() }.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()`.
  - Testhelfer `fun activity(sportCode: String = "RUNNING", startedAt: String = "2026-10-05T09:30:00+02:00", durationMin: Int = 48, visibility: Visibility = Visibility.PRIVATE, latitude: Double? = null, longitude: Double? = null, route: List<List<List<Double>>>? = null, steps: Int? = null): CreateActivityRequest`.

- [ ] **Step 1: Tests für Prüfregeln und Distanz schreiben**

In `backend/src/test/kotlin/de/touchgrass/activities/ActivityValidationTest.kt` zwei Stellen.

Alt:
```kotlin
    private fun failingField(block: () -> Unit): String? = assertFailsWith<ApiException> { block() }.field
```
Neu:
```kotlin
    private fun failingField(block: () -> Unit): String? = assertFailsWith<ApiException> { block() }.field

    private fun failure(block: () -> Unit): List<String?> = assertFailsWith<ApiException> { block() }.let { listOf(it.field, it.message) }
```

Am Ende der Klasse. Alt:
```kotlin
        assertEquals("to", failingField { ActivityValidation.dateFilter("01.10.2026", "to") })
    }
}
```
Neu:
```kotlin
        assertEquals("to", failingField { ActivityValidation.dateFilter("01.10.2026", "to") })
    }

    @Test
    fun `Strecke höchstens 20000 Punkte, Abschnitte ab 2 Punkten, gültige Koordinaten`() {
        val point = listOf(48.16, 11.6)
        val invalid = listOf("route", "Die Strecke enthält ungültige Koordinaten.")

        ActivityValidation.route(null)
        ActivityValidation.route(listOf(listOf(listOf(-90.0, -180.0), listOf(90.0, 180.0)), listOf(point, point)))
        ActivityValidation.route(listOf(List(20_000) { point }))
        assertEquals(
            listOf("route", "Die Strecke darf höchstens 20.000 Punkte haben."),
            failure { ActivityValidation.route(listOf(List(20_000) { point }, listOf(point))) },
        )
        assertEquals(listOf("route", "Die Strecke braucht mindestens einen Abschnitt."), failure { ActivityValidation.route(emptyList()) })
        assertEquals(
            listOf("route", "Jeder Abschnitt der Strecke braucht mindestens 2 Punkte."),
            failure { ActivityValidation.route(listOf(listOf(point, point), listOf(listOf(91.0, 11.6)))) },
        )
        assertEquals("route", failingField { ActivityValidation.route(listOf(emptyList())) })
        assertEquals(invalid, failure { ActivityValidation.route(listOf(listOf(point, listOf(91.0, 11.6)))) })
        assertEquals(invalid, failure { ActivityValidation.route(listOf(listOf(point, listOf(48.16, 181.0)))) })
        assertEquals(invalid, failure { ActivityValidation.route(listOf(listOf(point, listOf(48.16, 11.6, 520.0)))) })
        assertEquals(invalid, failure { ActivityValidation.route(listOf(listOf(point, listOf(48.16)))) })
    }

    @Test
    fun `Schritte zwischen 0 und 300000`() {
        val outside = listOf("steps", "Die Schritte müssen zwischen 0 und 300.000 liegen.")

        ActivityValidation.steps(null)
        ActivityValidation.steps(0)
        ActivityValidation.steps(300_000)
        assertEquals(outside, failure { ActivityValidation.steps(-1) })
        assertEquals(outside, failure { ActivityValidation.steps(300_001) })
    }
}
```
Zu den Tests: Die Ränder −90/−180 und 90/180 sind gültig, genau 20.000 Punkte auch. Die 20.001 Punkte verteilen sich auf zwei Abschnitte, keiner allein liegt über der Grenze; weil einer davon nur einen Punkt hat, prüft der Fall auch, dass die Grenze vor der Länge der Abschnitte kommt. Ebenso kommt der Abschnitt mit einem Punkt (Breite 91) vor den Koordinaten. Die Meldung zu 20.000 Punkten prüft nur dieser Test, über HTTP bräuchte sie einen Body von rund 400 KB.

`backend/src/test/kotlin/de/touchgrass/logic/RouteDistanceTest.kt`:
```kotlin
package de.touchgrass.logic

import kotlin.test.Test
import kotlin.test.assertEquals

class RouteDistanceTest {
    @Test
    fun `ein Grad Breite sind 111195 Meter`() {
        assertEquals(111195, RouteDistance.meters(listOf(listOf(listOf(0.0, 0.0), listOf(1.0, 0.0)))))
    }

    @Test
    fun `Punkte eines Abschnitts werden zusammengezählt`() {
        assertEquals(111195, RouteDistance.meters(listOf(listOf(listOf(0.0, 0.0), listOf(0.5, 0.0), listOf(1.0, 0.0)))))
        assertEquals(222390, RouteDistance.meters(listOf(listOf(listOf(0.0, 0.0), listOf(1.0, 0.0), listOf(0.0, 0.0)))))
        assertEquals(166792, RouteDistance.meters(listOf(listOf(listOf(59.0, 0.0), listOf(60.0, 0.0), listOf(60.0, 1.0)))))
        assertEquals(Int.MAX_VALUE, RouteDistance.meters(listOf(List(109) { if (it % 2 == 0) listOf(0.0, 0.0) else listOf(0.0, 180.0) })))
    }

    @Test
    fun `Abschnitte werden nicht verbunden`() {
        assertEquals(222390, RouteDistance.meters(listOf(listOf(listOf(0.0, 0.0), listOf(1.0, 0.0)), listOf(listOf(10.0, 0.0), listOf(11.0, 0.0)))))
    }
}
```
Zu den Werten (Erdradius 6.371.000 m): Ein Grad entlang eines Längenkreises sind 111.194,93 m. Der Weg 59° → 60° Nord und dann ein Grad nach Osten auf 60° Nord ergibt 111.194,93 + 55.596,93 = 166.791,86 m, also 166792. Wären Breite und Länge vertauscht, käme 222390 heraus; die Werte entlang des Nullmeridians allein bemerken eine Vertauschung nicht. Verbundene Abschnitte im letzten Test ergäben 1.223.144 m. 109 Punkte im Wechsel `[0.0, 0.0]` und `[0.0, 180.0]` sind 108 halbe Erdumfänge, 2.161.629.374 m, also mehr als `Int.MAX_VALUE`; ohne Kappung käme −2.133.337.922 heraus.

- [ ] **Step 2: Tests ausführen, sie müssen scheitern**

Run (im Ordner `backend`): `.\gradlew.bat --no-daemon -q test --tests 'de.touchgrass.activities.ActivityValidationTest' --tests 'de.touchgrass.logic.RouteDistanceTest'`
Expected: BUILD FAILED, Kompilierfehler in `compileTestKotlin`: `Unresolved reference 'route'.` und `Unresolved reference 'steps'.` in `ActivityValidationTest`, `Unresolved reference 'RouteDistance'.` in `RouteDistanceTest`.

- [ ] **Step 3: Distanz nach Haversine**

`backend/src/main/kotlin/de/touchgrass/logic/RouteDistance.kt`:
```kotlin
package de.touchgrass.logic

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object RouteDistance {
    private const val EARTH_RADIUS_M = 6_371_000.0

    // Gegen manipulierte Anfragen: Die Summe wird bei Int.MAX_VALUE gekappt statt überzulaufen, und sqrt(a) bleibt höchstens 1, sonst gäbe asin bei fast gegenüberliegenden Punkten NaN.
    fun meters(segments: List<List<List<Double>>>): Int =
        Math.round(segments.sumOf { segment -> segment.zipWithNext { from, to -> between(from, to) }.sum() }).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()

    private fun between(from: List<Double>, to: List<Double>): Double {
        val dLat = Math.toRadians(to[0] - from[0])
        val dLon = Math.toRadians(to[1] - from[1])
        val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(from[0])) * cos(Math.toRadians(to[0])) * sin(dLon / 2).pow(2)
        return 2 * EARTH_RADIUS_M * asin(sqrt(a).coerceAtMost(1.0))
    }
}
```
Jeder Punkt ist `[Breite, Länge]`. `zipWithNext` bildet nur Paare innerhalb eines Abschnitts, die Abschnitte bleiben also unverbunden. Gerundet wird einmal am Ende mit `Math.round`, wie in der App (`Track.distanceM()`, Task 5). Zwei Grenzen schützen vor manipulierten Anfragen, die App rechnet mit denselben, damit beide dieselbe Formel haben. Die Summe wird bei `Int.MAX_VALUE` gekappt: Schon 109 Punkte im Wechsel zwischen zwei Gegenpunkten ergeben 2.161.629.374 m, und `toInt()` machte daraus −2.133.337.922. `sqrt(a)` bleibt höchstens 1: Bei fast gegenüberliegenden Punkten liegt `a` durch Rundung manchmal knapp über 1, dann gäbe `asin` NaN und `Math.round(NaN)` 0 m für die ganze Strecke. Echte Aufzeichnungen erreichen beides nicht.

- [ ] **Step 4: Prüfregeln für Strecke und Schritte**

In `backend/src/main/kotlin/de/touchgrass/activities/ActivityValidation.kt` zwei Stellen.

Alt:
```kotlin
object ActivityValidation {
    fun startedAt(value: String, now: OffsetDateTime): OffsetDateTime {
```
Neu:
```kotlin
object ActivityValidation {
    const val MAX_ROUTE_POINTS: Int = 20_000
    const val MAX_STEPS: Int = 300_000

    fun startedAt(value: String, now: OffsetDateTime): OffsetDateTime {
```

Alt:
```kotlin
    fun description(value: String?) {
        if (value != null && value.length > 500) {
            validationError("description", "Die Beschreibung darf höchstens 500 Zeichen haben.")
        }
    }
```
Neu:
```kotlin
    fun description(value: String?) {
        if (value != null && value.length > 500) {
            validationError("description", "Die Beschreibung darf höchstens 500 Zeichen haben.")
        }
    }

    fun route(segments: List<List<List<Double>>>?) {
        if (segments == null) return
        if (segments.isEmpty()) {
            validationError("route", "Die Strecke braucht mindestens einen Abschnitt.")
        }
        if (segments.sumOf { it.size } > MAX_ROUTE_POINTS) {
            validationError("route", "Die Strecke darf höchstens 20.000 Punkte haben.")
        }
        if (segments.any { it.size < 2 }) {
            validationError("route", "Jeder Abschnitt der Strecke braucht mindestens 2 Punkte.")
        }
        if (segments.any { segment -> segment.any { it.size != 2 || it[0] !in -90.0..90.0 || it[1] !in -180.0..180.0 } }) {
            validationError("route", "Die Strecke enthält ungültige Koordinaten.")
        }
    }

    fun steps(value: Int?) {
        if (value != null && value !in 0..MAX_STEPS) {
            validationError("steps", "Die Schritte müssen zwischen 0 und 300.000 liegen.")
        }
    }
```
Die Reihenfolge der Prüfungen ist die aus `docs/api.md`. `it.size != 2` steht vorn, damit `it[0]` und `it[1]` nie ins Leere greifen.

- [ ] **Step 5: Tests ausführen**

Run (im Ordner `backend`): `.\gradlew.bat --no-daemon -q test --tests 'de.touchgrass.activities.ActivityValidationTest' --tests 'de.touchgrass.logic.RouteDistanceTest'`
Expected: keine Ausgabe. `TEST-de.touchgrass.activities.ActivityValidationTest.xml` meldet `tests="7" skipped="0" failures="0" errors="0"`, `TEST-de.touchgrass.logic.RouteDistanceTest.xml` `tests="3" … failures="0" errors="0"`.

- [ ] **Step 6: Testhelfer für Aktivitäten mit Strecke und Schritten**

In `backend/src/test/kotlin/de/touchgrass/TestApp.kt`. Alt:
```kotlin
fun activity(
    sportCode: String = "RUNNING",
    startedAt: String = "2026-10-05T09:30:00+02:00",
    durationMin: Int = 48,
    visibility: Visibility = Visibility.PRIVATE,
    latitude: Double? = null,
    longitude: Double? = null,
) = CreateActivityRequest(
    sportCode = sportCode,
    startedAt = startedAt,
    durationMin = durationMin,
    latitude = latitude,
    longitude = longitude,
    visibility = visibility,
)
```
Neu:
```kotlin
fun activity(
    sportCode: String = "RUNNING",
    startedAt: String = "2026-10-05T09:30:00+02:00",
    durationMin: Int = 48,
    visibility: Visibility = Visibility.PRIVATE,
    latitude: Double? = null,
    longitude: Double? = null,
    route: List<List<List<Double>>>? = null,
    steps: Int? = null,
) = CreateActivityRequest(
    sportCode = sportCode,
    startedAt = startedAt,
    durationMin = durationMin,
    latitude = latitude,
    longitude = longitude,
    visibility = visibility,
    route = route,
    steps = steps,
)
```
Der Test-Client (`json()` von Ktor) schreibt Standardwerte mit, Aktivitäten ohne Strecke gehen also mit `"route":null,"steps":null` hinaus. Das Backend liest das wie fehlende Felder, alle bisherigen Tests bleiben gleich.

- [ ] **Step 7: API-Tests schreiben**

`backend/src/test/kotlin/de/touchgrass/RouteRoutesTest.kt`:
```kotlin
package de.touchgrass

import de.touchgrass.achievements.AchievementDto
import de.touchgrass.activities.ActivityDto
import de.touchgrass.activities.ActivityRoutesTable
import de.touchgrass.activities.CreateActivityRequest
import de.touchgrass.activities.CreateActivityResponse
import de.touchgrass.plugins.ErrorResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RouteRoutesTest {
    private val twoSegments = listOf(
        listOf(listOf(48.0, 11.0), listOf(48.01, 11.0)),
        listOf(listOf(48.1, 11.0), listOf(48.11, 11.0)),
    )
    private val tenKm = listOf(listOf(listOf(48.0, 11.0), listOf(48.1, 11.0)))

    @BeforeTest
    fun setUp() = TestDatabase.reset()

    private fun storedRoutes(): Long = transaction(TestDatabase.database) { ActivityRoutesTable.selectAll().count() }

    private suspend fun HttpClient.postActivity(token: String, request: CreateActivityRequest): HttpResponse =
        post("/api/activities") { bearerAuth(token); jsonBody(request) }

    @Test
    fun `Anlegen mit Strecke und Schritten liefert distanceM, steps und hasRoute`() = testApplication {
        val client = startApp()
        val token = client.register("max_m").token

        val response = client.postActivity(token, activity(latitude = 48.0, longitude = 11.0, route = twoSegments, steps = 3120))
        val created = response.body<CreateActivityResponse>().activity
        val history = client.get("/api/activities") { bearerAuth(token) }.body<List<ActivityDto>>()
        val details = client.get("/api/activities/${created.id}") { bearerAuth(token) }.body<ActivityDto>()
        val onMap = client.get("/api/map/activities") { bearerAuth(token) }.body<List<ActivityDto>>()
        val stored = transaction(TestDatabase.database) { ActivityRoutesTable.selectAll().map { it[ActivityRoutesTable.segments] } }

        assertEquals(HttpStatusCode.Created, response.status)
        for (dto in listOf(created, history.single(), details, onMap.single())) {
            assertEquals(2224, dto.distanceM)
            assertEquals(3120, dto.steps)
            assertTrue(dto.hasRoute)
        }
        assertEquals(448, created.caloriesKcal)
        assertEquals(78, created.points)
        assertEquals(listOf("[[[48.0,11.0],[48.01,11.0]],[[48.1,11.0],[48.11,11.0]]]"), stored)
    }

    @Test
    fun `ohne Strecke und Schritte fehlen distanceM und steps, hasRoute ist false`() = testApplication {
        val client = startApp()
        val token = client.register("max_m").token

        val plain = client.createActivity(token).activity
        val onlySteps = client.createActivity(token, activity(steps = 0)).activity
        val json = client.get("/api/activities/${plain.id}") { bearerAuth(token) }.bodyAsText()

        assertNull(plain.distanceM)
        assertNull(plain.steps)
        assertFalse(plain.hasRoute)
        assertTrue("\"hasRoute\":false" in json)
        assertFalse("\"distanceM\"" in json)
        assertFalse("\"steps\"" in json)
        assertNull(onlySteps.distanceM)
        assertEquals(0, onlySteps.steps)
        assertFalse(onlySteps.hasRoute)
        assertEquals(0L, storedRoutes())
    }

    @Test
    fun `ungültige Strecke oder Schritte liefern 400 am Feld`() = testApplication {
        val client = startApp()
        val token = client.register("max_m").token
        val requests = listOf(
            activity(route = emptyList(), steps = -1),
            activity(route = listOf(listOf(listOf(48.0, 11.0)), listOf(listOf(91.0, 11.0), listOf(48.0, 11.0)))),
            activity(route = listOf(listOf(listOf(48.0, 11.0), listOf(48.0, 181.0)))),
            activity(route = listOf(listOf(listOf(48.0, 11.0, 520.0), listOf(48.01, 11.0)))),
            activity(steps = -1),
            activity(steps = 300_001),
        )

        val responses = requests.map { client.postActivity(token, it) }
        val history = client.get("/api/activities") { bearerAuth(token) }.body<List<ActivityDto>>()

        assertEquals(List(6) { HttpStatusCode.BadRequest }, responses.map { it.status })
        assertEquals(
            listOf(
                ErrorResponse("VALIDATION_ERROR", "Die Strecke braucht mindestens einen Abschnitt.", "route"),
                ErrorResponse("VALIDATION_ERROR", "Jeder Abschnitt der Strecke braucht mindestens 2 Punkte.", "route"),
                ErrorResponse("VALIDATION_ERROR", "Die Strecke enthält ungültige Koordinaten.", "route"),
                ErrorResponse("VALIDATION_ERROR", "Die Strecke enthält ungültige Koordinaten.", "route"),
                ErrorResponse("VALIDATION_ERROR", "Die Schritte müssen zwischen 0 und 300.000 liegen.", "steps"),
                ErrorResponse("VALIDATION_ERROR", "Die Schritte müssen zwischen 0 und 300.000 liegen.", "steps"),
            ),
            responses.map { it.body<ErrorResponse>() },
        )
        assertEquals(emptyList(), history)
        assertEquals(0L, storedRoutes())
    }

    @Test
    fun `Strecke und Schritte schalten Achievements frei`() = testApplication {
        val client = startApp()
        val token = client.register("max_m").token

        val first = client.createActivity(token, activity(route = tenKm, steps = 10_000))
        client.createActivity(token, activity(route = twoSegments, steps = 3120))
        client.createActivity(token, activity(sportCode = "YOGA", route = twoSegments))
        val progress = client.get("/api/achievements") { bearerAuth(token) }.body<List<AchievementDto>>().associate { it.code to it.progress }

        assertEquals(listOf("FIRST_ACTIVITY", "DISTANCE_10", "STEPS_10000"), first.newAchievements.map { it.code })
        assertEquals(15, progress["DISTANCE_100"])
        assertEquals(13_120, progress["STEPS_100000"])
    }

    @Test
    fun `Löschen der Aktivität oder des Kontos löscht die Strecke`() = testApplication {
        val client = startApp()
        val token = client.register("max_m").token
        val first = client.createActivity(token, activity(route = twoSegments)).activity.id
        client.createActivity(token, activity(route = tenKm))

        val deleted = client.delete("/api/activities/$first") { bearerAuth(token) }.status
        val afterActivity = storedRoutes()
        val deletedAccount = client.delete("/api/me") { bearerAuth(token) }.status

        assertEquals(HttpStatusCode.NoContent, deleted)
        assertEquals(1L, afterActivity)
        assertEquals(HttpStatusCode.NoContent, deletedAccount)
        assertEquals(0L, storedRoutes())
    }
}
```
Zu den Tests:
- Feste Werte: `twoSegments` sind zwei Abschnitte zu je 0,01° Breite, zusammen 2.223,90 m, also 2224. `tenKm` ist 0,1° Breite, 11.119,49 m, also 11119.
- Der erste Test liest die Aktivität aus Antwort, Verlauf, Details und Karte (`hasRoute` braucht das Karten-Fenster der App) und die gespeicherte Zeile in `activity_routes` als kompaktes JSON `[[[lat, lon], …], …]`. Punkte und kcal sind dieselben wie ohne Strecke (48 + 10 + 20 Punkte, 8,0 MET × 70 kg × 48 min / 60 = 448 kcal).
- `steps = 0` ist ein Wert und steht im JSON, nur `null` fehlt (`explicitNulls = false`). Schritte allein ergeben keine Strecke.
- Der Test der Prüfregeln prüft mit dem ersten Fall auch, dass `route` vor `steps` kommt, mit dem zweiten, dass der Abschnitt mit einem Punkt vor der Breite 91 gemeldet wird. Danach ist nichts gespeichert.
- Achievements: Nach der ersten Aktivität sind es 11 km und 10.000 Schritte. Insgesamt sind es 11119 + 2224 + 2224 = 15.567 m, abgerundet 15 km (gerundet wären es 16), und 13.120 Schritte; die Aktivität ohne Schritte zählt 0. Die dritte Aktivität ist Yoga mit Strecke: Das Backend prüft die Sportart nicht.
- Ohne `ON DELETE CASCADE` scheiterte das Löschen einer Aktivität mit Strecke mit 500, der letzte Test fiele dann schon beim ersten `delete` auf.

- [ ] **Step 8: Tests ausführen, sie müssen scheitern**

Run (im Ordner `backend`): `.\gradlew.bat --no-daemon -q test --tests 'de.touchgrass.RouteRoutesTest'`
Expected: BUILD FAILED, Kompilierfehler in `compileTestKotlin`, u. a. `No parameter with name 'route' found.` und `No parameter with name 'steps' found.` in `TestApp.kt`, `Unresolved reference 'ActivityRoutesTable'.`, `Unresolved reference 'distanceM'.` und `Unresolved reference 'hasRoute'.` in `RouteRoutesTest.kt`.

- [ ] **Step 9: Strecke und Schritte in den DTOs**

In `backend/src/main/kotlin/de/touchgrass/activities/ActivityDtos.kt` zwei Stellen.

Ende von `CreateActivityRequest`. Alt:
```kotlin
    val description: String? = null,
    val visibility: Visibility = Visibility.PRIVATE,
)
```
Neu:
```kotlin
    val description: String? = null,
    val visibility: Visibility = Visibility.PRIVATE,
    val route: List<List<List<Double>>>? = null,
    val steps: Int? = null,
)
```

Ende von `ActivityDto`. Alt:
```kotlin
    val visibility: Visibility,
    val photoVersion: Long? = null,
)
```
Neu:
```kotlin
    val visibility: Visibility,
    val photoVersion: Long? = null,
    val distanceM: Int? = null,
    val steps: Int? = null,
    val hasRoute: Boolean = false,
)
```
Mit `encodeDefaults = true` und `explicitNulls = false` steht `hasRoute` immer im JSON, `distanceM` und `steps` nur mit Wert. Alte Apps ignorieren die neuen Felder. Ein altes Backend lehnt dagegen `route` und `steps` als unbekannte Felder ab, deshalb kommt das Backend vor der App zu Render (Task 11).

- [ ] **Step 10: Spalten, Tabelle der Strecken und Speichern in einer Transaktion**

In `backend/src/main/kotlin/de/touchgrass/activities/ActivityRepository.kt` acht Stellen.

Alt:
```kotlin
import de.touchgrass.users.UsersTable
```
Neu:
```kotlin
import de.touchgrass.users.UsersTable
import kotlinx.serialization.json.Json
```

Alt:
```kotlin
import org.jetbrains.exposed.v1.jdbc.insertAndGetId
```
Neu:
```kotlin
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.insertAndGetId
```

Ende von `ActivitiesTable`. Alt:
```kotlin
    val photoVersion = long("photo_version").nullable()
}
```
Neu:
```kotlin
    val photoVersion = long("photo_version").nullable()
    val distanceM = integer("distance_m").nullable()
    val steps = integer("steps").nullable()
}
```

Nach `ActivityPhotosTable`. Alt:
```kotlin
    val image = binary("image")
    override val primaryKey = PrimaryKey(activityId)
}
```
Neu:
```kotlin
    val image = binary("image")
    override val primaryKey = PrimaryKey(activityId)
}

object ActivityRoutesTable : Table("activity_routes") {
    val activityId = long("activity_id")
    val segments = text("segments")
    override val primaryKey = PrimaryKey(activityId)
}
```

Ende von `NewActivity`. Alt:
```kotlin
    val visibility: Visibility,
)

data class ActivityRecord(
```
Neu:
```kotlin
    val visibility: Visibility,
    val distanceM: Int?,
    val steps: Int?,
    val route: List<List<List<Double>>>?,
)

data class ActivityRecord(
```

Ende von `ActivityRecord`. Alt:
```kotlin
    val photoVersion: Long?,
)
```
Neu:
```kotlin
    val photoVersion: Long?,
    val distanceM: Int?,
    val steps: Int?,
)
```

`routeJson` und `insert`. Alt:
```kotlin
    private val photoVersions = Sequence("photo_versions")

    fun insert(activity: NewActivity): Long = transaction(database) {
        ActivitiesTable.insertAndGetId {
            it[userId] = activity.userId
            it[sportCode] = activity.sportCode
            it[startedAt] = activity.startedAt
            it[durationMin] = activity.durationMin
            it[caloriesKcal] = activity.caloriesKcal
            it[points] = activity.points
            it[goalBonus] = activity.goalBonus
            it[latitude] = activity.latitude
            it[longitude] = activity.longitude
            it[description] = activity.description
            it[visibility] = activity.visibility
        }.value
    }
```
Neu:
```kotlin
    private val photoVersions = Sequence("photo_versions")
    private val routeJson = Json

    fun insert(activity: NewActivity): Long = transaction(database) {
        val newId = ActivitiesTable.insertAndGetId {
            it[userId] = activity.userId
            it[sportCode] = activity.sportCode
            it[startedAt] = activity.startedAt
            it[durationMin] = activity.durationMin
            it[caloriesKcal] = activity.caloriesKcal
            it[points] = activity.points
            it[goalBonus] = activity.goalBonus
            it[latitude] = activity.latitude
            it[longitude] = activity.longitude
            it[description] = activity.description
            it[visibility] = activity.visibility
            it[distanceM] = activity.distanceM
            it[steps] = activity.steps
        }.value
        activity.route?.let { route ->
            ActivityRoutesTable.insert {
                it[ActivityRoutesTable.activityId] = newId
                it[ActivityRoutesTable.segments] = routeJson.encodeToString(route)
            }
        }
        newId
    }
```

Ende von `toRecord`. Alt:
```kotlin
        photoVersion = this[ActivitiesTable.photoVersion],
    )
```
Neu:
```kotlin
        photoVersion = this[ActivitiesTable.photoVersion],
        distanceM = this[ActivitiesTable.distanceM],
        steps = this[ActivitiesTable.steps],
    )
```
Zum Code:
- `routeJson` ist `Json` aus kotlinx.serialization mit Standardeinstellungen (ohne Import einer Erweiterung, `encodeToString` und `decodeFromString` sind in Version 1.11 Mitglieder von `Json`). Es schreibt die Strecke kompakt als `[[[48.0,11.0],[48.01,11.0]],…]`, rund 20 Byte je Punkt bei sechs Nachkommastellen, und liest dieselben Zahlen zurück.
- Aktivität und Strecke stehen in einer Transaktion: Scheitert das Schreiben der Strecke, gibt es auch die Aktivität nicht.
- Die lokale Variable heißt `newId`, weil der Empfänger von `transaction { }` selbst eine Eigenschaft `id` hat. In der Lambda von `ActivityRoutesTable.insert` ist die Tabelle der Empfänger, deshalb stehen die Spalten dort mit Tabellennamen.
- Verlauf, Details, Karte, Statistik und Achievements lesen `distance_m` und `steps` über `selectAll` mit. Die Punkte liegen in `activity_routes` und werden nur für eine einzelne Aktivität gelesen (Task 3).

- [ ] **Step 11: Prüfen, Distanz rechnen und Felder im DTO**

In `backend/src/main/kotlin/de/touchgrass/activities/ActivityService.kt` vier Stellen.

Alt:
```kotlin
import de.touchgrass.logic.Points
```
Neu:
```kotlin
import de.touchgrass.logic.Points
import de.touchgrass.logic.RouteDistance
```

In `create`. Alt:
```kotlin
        ActivityValidation.description(description)

        val kcal = Calories.estimate(sport.met, user.weightKg, request.durationMin)
```
Neu:
```kotlin
        ActivityValidation.description(description)
        // Ob die Sportart Strecke oder Schritte aufzeichnet, entscheidet die App beim Start. So bleibt eine spätere Änderung der Zuordnung für ältere Apps unschädlich.
        ActivityValidation.route(request.route)
        ActivityValidation.steps(request.steps)
        val distanceM = request.route?.let(RouteDistance::meters)

        val kcal = Calories.estimate(sport.met, user.weightKg, request.durationMin)
```

In `create`, Ende von `NewActivity(…)`. Alt:
```kotlin
                description = description,
                visibility = request.visibility,
            )
        )
```
Neu:
```kotlin
                description = description,
                visibility = request.visibility,
                distanceM = distanceM,
                steps = request.steps,
                route = request.route,
            )
        )
```

Ende von `toDto`. Alt:
```kotlin
        visibility = visibility,
        photoVersion = photoVersion,
    )
```
Neu:
```kotlin
        visibility = visibility,
        photoVersion = photoVersion,
        distanceM = distanceM,
        steps = steps,
        hasRoute = distanceM != null,
    )
```
`distanceM` gibt es genau dann, wenn eine Strecke gespeichert ist; das ist auch bei einer Strecke von 0 m so (zwei gleiche Punkte). kcal, Punkte und Wochenziel rechnen weiter nur mit `request.durationMin`.

- [ ] **Step 12: Distanz und Schritte für die Achievements**

In `backend/src/main/kotlin/de/touchgrass/achievements/AchievementService.kt`, Ende von `statsFor`. Alt:
```kotlin
            longestStreak = Streak.longest(all.map { BerlinTime.date(it.startedAt) }.toSet()),
        )
```
Neu:
```kotlin
            longestStreak = Streak.longest(all.map { BerlinTime.date(it.startedAt) }.toSet()),
            distanceKm = (all.sumOf { (it.distanceM ?: 0).toLong() } / 1000).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
            steps = all.sumOf { (it.steps ?: 0).toLong() }.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
        )
```
Die Ganzzahldivision rundet ab: 15.567 m sind 15 km. Aktivitäten ohne Strecke oder Schritte zählen 0. Freigeschaltete Achievements bleiben wie bisher, auch wenn Aktivitäten gelöscht werden. Beide Summen laufen als `Long` und werden bei `Int.MAX_VALUE` gekappt. Als `Int` ergäben schon zwei manipulierte Strecken mit je 1,5 Mrd. m −1.294.967 km.

- [ ] **Step 13: Tests ausführen**

Run (im Ordner `backend`): `.\gradlew.bat --no-daemon -q test --tests 'de.touchgrass.RouteRoutesTest'`
Expected: keine Ausgabe, `TEST-de.touchgrass.RouteRoutesTest.xml` meldet `tests="5" skipped="0" failures="0" errors="0"`.

- [ ] **Step 14: Alle Backend-Tests**

Run (im Ordner `backend`): `.\gradlew.bat --no-daemon -q test`
Expected: keine Ausgabe, 152 Tests grün (142 nach Task 1, 2 neue in `ActivityValidationTest`, 3 in `RouteDistanceTest`, 5 in `RouteRoutesTest`), in keiner `TEST-*.xml` stehen `failures` oder `errors` über 0. `ActivityCreateTest`, `ActivityAccessTest`, `MapRoutesTest`, `PhotoRoutesTest` und `AchievementRoutesTest` bleiben unverändert grün.

- [ ] **Step 15: Projekttagebuch ergänzen**

In `docs/projektdoku/projekttagebuch.md` diesen Punkt als letzte Zeile ans Ende des Abschnitts des Arbeitstags (`## TT.MM.JJJJ – …`) setzen:
```markdown
- **M9 Strecke und Schritte, Backend – Anlegen mit Strecke und Schritten:** `POST /api/activities` nimmt `route` und `steps` an und prüft sie: höchstens 20.000 Punkte, jeder Abschnitt mindestens 2 Punkte, gültige Koordinaten, 0 bis 300.000 Schritte, sonst 400 am Feld. Der Server rechnet die Distanz nach Haversine, ohne die Abschnitte zu verbinden, und speichert Aktivität und Strecke in einer Transaktion. Jede Aktivität nennt jetzt `distanceM`, `steps` und `hasRoute`. Distanz und Schritte zählen für die neuen Achievements, Punkte und kcal rechnen weiter nur mit der Dauer. Wer eine Aktivität oder sein Konto löscht, löscht auch die Strecke. Backend 152 Tests.
```
Nennt die Überschrift dieses Abschnitts M9 noch nicht, `, M9 Strecke und Schritte` anhängen, am 01.12.2026 also `## 01.12.2026 – Test der Fotos, Nachträge zur Doku, Reiter unter Erfolge, M9 Strecke und Schritte`. Gibt es für den Arbeitstag noch keinen Abschnitt, zuerst am Dateiende nach einer Leerzeile `## [Datum des Arbeitstags] – M9 Strecke und Schritte` anlegen (Datum als `TT.MM.JJJJ`) und den Punkt darunter setzen.

- [ ] **Step 16: Commit**

Im Wurzelordner:
```bash
git add docs/projektdoku/projekttagebuch.md backend/src/main/kotlin/de/touchgrass/logic/RouteDistance.kt backend/src/main/kotlin/de/touchgrass/activities/ActivityValidation.kt backend/src/main/kotlin/de/touchgrass/activities/ActivityDtos.kt backend/src/main/kotlin/de/touchgrass/activities/ActivityRepository.kt backend/src/main/kotlin/de/touchgrass/activities/ActivityService.kt backend/src/main/kotlin/de/touchgrass/achievements/AchievementService.kt backend/src/test/kotlin/de/touchgrass/TestApp.kt backend/src/test/kotlin/de/touchgrass/activities/ActivityValidationTest.kt backend/src/test/kotlin/de/touchgrass/logic/RouteDistanceTest.kt backend/src/test/kotlin/de/touchgrass/RouteRoutesTest.kt
git commit -m "Strecke und Schritte beim Anlegen prüfen, Distanz rechnen und speichern" -m "Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
```

---

### Task 3: Backend – Strecke abrufen, Kilometer und Schritte pro Woche

**Files:**
- Modify: `backend/src/main/kotlin/de/touchgrass/activities/ActivityDtos.kt`, `ActivityRepository.kt`, `ActivityService.kt`
- Modify: `backend/src/main/kotlin/de/touchgrass/routes/ActivityRoutes.kt`
- Modify: `backend/src/main/kotlin/de/touchgrass/logic/Statistics.kt`
- Modify: `backend/src/main/kotlin/de/touchgrass/stats/StatsDtos.kt`, `StatsService.kt`
- Test: `backend/src/test/kotlin/de/touchgrass/RouteAccessTest.kt` (neu)
- Test: `backend/src/test/kotlin/de/touchgrass/logic/StatisticsTest.kt` (ergänzen)
- Test: `backend/src/test/kotlin/de/touchgrass/StatsRoutesTest.kt` (ergänzen)
- Modify: `docs/projektdoku/projekttagebuch.md`

**Interfaces:**
- Consumes: aus Task 2 `ActivityRoutesTable`, `routeJson` im `ActivityRepository`, `ActivityRecord.distanceM` und `ActivityRecord.steps`, der Testhelfer `activity(…, route, steps)`; vorhanden die private Bedingung `visibleTo(viewerId: Long, friendIds: Set<Long>): Op<Boolean>` im `ActivityRepository`, `FriendshipRepository.friendIds(userId: Long): Set<Long>`, die private Funktion `ApplicationCall.activityId(notFound: String = "Aktivität nicht gefunden."): Long` in `routes/ActivityRoutes.kt`, `Statistics.WEEKS`, `WeekValue`, `befriend` aus `TestApp.kt`.
- Produces:
  - `@Serializable data class RouteDto(val segments: List<List<List<Double>>>)` in `activities/ActivityDtos.kt`, nach `CreateActivityResponse`.
  - `ActivityRepository.findVisibleRoute(id: Long, viewerId: Long, friendIds: Set<Long>): List<List<List<Double>>>?` über `visibleTo`; Kommentar an `visibleTo` nennt Strecken.
  - `ActivityService.route(userId: Long, id: Long): RouteDto`, sonst `ApiException(HttpStatusCode.NotFound, "NOT_FOUND", "Strecke nicht gefunden.")`.
  - Route `GET /api/activities/{id}/route`.
  - `data class ActivityFact(val date: LocalDate, val durationMin: Int, val kcal: Int, val sportCode: String, val distanceM: Int = 0, val steps: Int = 0)`; `Statistics.metersPerWeek(facts: List<ActivityFact>, today: LocalDate): List<WeekValue>`, `Statistics.stepsPerWeek(facts: List<ActivityFact>, today: LocalDate): List<WeekValue>`, alle drei Wochenreihen über die private Funktion `perWeek(facts, today, value: (ActivityFact) -> Int)`, Summe je Woche als `Long`, bei `Int.MAX_VALUE` gekappt.
  - `@Serializable data class WeekMetersDto(val weekStart: String, val meters: Int)`, `@Serializable data class WeekStepsDto(val weekStart: String, val steps: Int)`, `StatsDto.metersPerWeek: List<WeekMetersDto>`, `StatsDto.stepsPerWeek: List<WeekStepsDto>` am Ende von `StatsDto`.

- [ ] **Step 1: Tests für den Abruf der Strecke schreiben**

`backend/src/test/kotlin/de/touchgrass/RouteAccessTest.kt`:
```kotlin
package de.touchgrass

import de.touchgrass.activities.RouteDto
import de.touchgrass.activities.Visibility
import de.touchgrass.plugins.ErrorResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class RouteAccessTest {
    private val twoSegments = listOf(
        listOf(listOf(48.0, 11.0), listOf(48.01, 11.0)),
        listOf(listOf(48.1, 11.0), listOf(48.11, 11.0)),
    )
    private val tenKm = listOf(listOf(listOf(48.0, 11.0), listOf(48.1, 11.0)))

    @BeforeTest
    fun setUp() = TestDatabase.reset()

    private suspend fun HttpClient.route(token: String, id: Long): HttpResponse = get("/api/activities/$id/route") { bearerAuth(token) }

    @Test
    fun `eigene Strecke kommt mit allen Abschnitten zurück`() = testApplication {
        val client = startApp()
        val token = client.register("max_m").token
        val first = client.createActivity(token, activity(route = twoSegments, steps = 3120)).activity.id
        val second = client.createActivity(token, activity(route = tenKm)).activity.id

        val response = client.route(token, first)

        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals(RouteDto(twoSegments), response.body<RouteDto>())
        assertEquals(RouteDto(tenKm), client.route(token, second).body<RouteDto>())
    }

    @Test
    fun `fremde Strecke nur bei öffentlicher Aktivität oder als Freund`() = testApplication {
        val client = startApp()
        val max = client.register("max_m").token
        val lisa = client.register("lisa_k").token
        val tom = client.register("tom_b").token
        client.befriend(max, "max_m", lisa, "lisa_k")
        val ids = listOf(Visibility.PRIVATE, Visibility.FRIENDS, Visibility.PUBLIC)
            .map { client.createActivity(max, activity(visibility = it, route = twoSegments)).activity.id }

        val forLisa = ids.map { client.route(lisa, it).status }
        val forTom = ids.map { client.route(tom, it).status }

        assertEquals(listOf(HttpStatusCode.NotFound, HttpStatusCode.OK, HttpStatusCode.OK), forLisa)
        assertEquals(listOf(HttpStatusCode.NotFound, HttpStatusCode.NotFound, HttpStatusCode.OK), forTom)
        assertEquals(RouteDto(twoSegments), client.route(lisa, ids[1]).body<RouteDto>())
        assertEquals(ErrorResponse("NOT_FOUND", "Strecke nicht gefunden."), client.route(tom, ids[0]).body<ErrorResponse>())
    }

    @Test
    fun `ohne Strecke, ohne Aktivität und mit Id abc liefert 404`() = testApplication {
        val client = startApp()
        val token = client.register("max_m").token
        val withoutRoute = client.createActivity(token, activity(steps = 3120)).activity.id

        val responses = listOf(
            client.route(token, withoutRoute),
            client.route(token, 999999),
            client.get("/api/activities/abc/route") { bearerAuth(token) },
        )

        for (response in responses) {
            assertEquals(HttpStatusCode.NotFound, response.status)
            assertEquals(ErrorResponse("NOT_FOUND", "Strecke nicht gefunden."), response.body<ErrorResponse>())
        }
    }

    @Test
    fun `Strecke abrufen braucht eine Anmeldung`() = testApplication {
        val client = startApp()

        assertEquals(HttpStatusCode.Unauthorized, client.get("/api/activities/1/route").status)
    }
}
```
Zu den Tests: Der erste Test holt zwei verschiedene Strecken, jede Aktivität bekommt also ihre eigene. Der zweite deckt private fremde Aktivität (404 für Freund und Fremden), „Freunde“ als Freund (200) und als Fremder (404) sowie öffentlich (200 für beide) ab. Die Aktivität im dritten Test hat Schritte, aber keine Strecke.

- [ ] **Step 2: Tests ausführen, sie müssen scheitern**

Run (im Ordner `backend`): `.\gradlew.bat --no-daemon -q test --tests 'de.touchgrass.RouteAccessTest'`
Expected: BUILD FAILED, Kompilierfehler in `compileTestKotlin`: `Unresolved reference 'RouteDto'.`

- [ ] **Step 3: DTO der Strecke**

In `backend/src/main/kotlin/de/touchgrass/activities/ActivityDtos.kt`, Ende von `CreateActivityResponse`. Alt:
```kotlin
    val newAchievements: List<AchievementDto>,
)
```
Neu:
```kotlin
    val newAchievements: List<AchievementDto>,
)

@Serializable
data class RouteDto(val segments: List<List<List<Double>>>)
```

- [ ] **Step 4: Strecke über die Sichtbarkeitsbedingung lesen**

In `backend/src/main/kotlin/de/touchgrass/activities/ActivityRepository.kt`, Ende von `findVisiblePhoto` und Kommentar an `visibleTo`. Alt:
```kotlin
            ?.let { it[ActivityPhotosTable.image] }
    }

    // Die einzige Stelle, die festlegt, wer welche Aktivität sieht. Karte, Details und Fotos nutzen diese Bedingung.
```
Neu:
```kotlin
            ?.let { it[ActivityPhotosTable.image] }
    }

    fun findVisibleRoute(id: Long, viewerId: Long, friendIds: Set<Long>): List<List<List<Double>>>? = transaction(database) {
        ActivitiesTable.join(ActivityRoutesTable, JoinType.INNER, ActivitiesTable.id, ActivityRoutesTable.activityId)
            .select(ActivityRoutesTable.segments)
            .where { (ActivitiesTable.id eq id) and visibleTo(viewerId, friendIds) }
            .singleOrNull()
            ?.let { routeJson.decodeFromString<List<List<List<Double>>>>(it[ActivityRoutesTable.segments]) }
    }

    // Die einzige Stelle, die festlegt, wer welche Aktivität sieht. Karte, Details, Fotos und Strecken nutzen diese Bedingung.
```
`visibleTo` selbst bleibt unverändert. Nur diese Abfrage liest `segments`, und nur für eine Aktivität. Fehlt die Aktivität, ist sie nicht sichtbar oder hat sie keine Strecke, gibt es keine Zeile.

- [ ] **Step 5: Service**

In `backend/src/main/kotlin/de/touchgrass/activities/ActivityService.kt`, Ende von `photo`. Alt:
```kotlin
            ?: throw ApiException(HttpStatusCode.NotFound, "NOT_FOUND", "Foto nicht gefunden.")
```
Neu:
```kotlin
            ?: throw ApiException(HttpStatusCode.NotFound, "NOT_FOUND", "Foto nicht gefunden.")

    fun route(userId: Long, id: Long): RouteDto =
        activities.findVisibleRoute(id, userId, friendships.friendIds(userId))?.let(::RouteDto)
            ?: throw ApiException(HttpStatusCode.NotFound, "NOT_FOUND", "Strecke nicht gefunden.")
```
Eine Strecke, die man nicht sehen darf, gibt wie beim Foto 404 und nie 401, sonst würde die App abmelden.

- [ ] **Step 6: Route**

In `backend/src/main/kotlin/de/touchgrass/routes/ActivityRoutes.kt`, nach dem Block `route("/{id}/photo")` im Block `route("/activities")`. Alt:
```kotlin
                delete {
                    service.deletePhoto(call.userId(), call.activityId())
                    call.respond(HttpStatusCode.NoContent)
                }
            }
        }
```
Neu:
```kotlin
                delete {
                    service.deletePhoto(call.userId(), call.activityId())
                    call.respond(HttpStatusCode.NoContent)
                }
            }
            get("/{id}/route") {
                call.respond(service.route(call.userId(), call.activityId("Strecke nicht gefunden.")))
            }
        }
```
Die Route liegt hinter `authenticate(AUTH_JWT)`, ohne Token gibt es 401. Eine Id, die keine Zahl ist, meldet „Strecke nicht gefunden.“, wie es `docs/api.md` festlegt. `service.route` ist die Funktion des Service, nicht `Route.route` von Ktor, weil der Empfänger `service` ausdrücklich dasteht.

- [ ] **Step 7: Tests ausführen**

Run (im Ordner `backend`): `.\gradlew.bat --no-daemon -q test --tests 'de.touchgrass.RouteAccessTest'`
Expected: keine Ausgabe, `TEST-de.touchgrass.RouteAccessTest.xml` meldet `tests="4" skipped="0" failures="0" errors="0"`.

- [ ] **Step 8: Tests für Meter und Schritte pro Woche schreiben**

In `backend/src/test/kotlin/de/touchgrass/logic/StatisticsTest.kt` zwei Stellen.

Alt:
```kotlin
    private fun fact(date: String, minutes: Int = 30, kcal: Int = 200, sport: String = "RUNNING") =
        ActivityFact(LocalDate.parse(date), minutes, kcal, sport)
```
Neu:
```kotlin
    private fun fact(date: String, minutes: Int = 30, kcal: Int = 200, sport: String = "RUNNING", meters: Int = 0, steps: Int = 0) =
        ActivityFact(LocalDate.parse(date), minutes, kcal, sport, meters, steps)
```

Am Ende der Klasse. Alt:
```kotlin
            Statistics.activitiesPerSport(facts),
        )
    }
}
```
Neu:
```kotlin
            Statistics.activitiesPerSport(facts),
        )
    }

    @Test
    fun `Meter pro Woche über acht Wochen, Aktivitäten ohne Strecke zählen 0`() {
        val facts = listOf(
            fact("2026-08-16", meters = 9000),
            fact("2026-08-17", meters = 2430),
            fact("2026-08-23", meters = 570),
            fact("2026-09-07", meters = Int.MAX_VALUE),
            fact("2026-09-13", meters = 1),
            fact("2026-09-30"),
            fact("2026-10-05", meters = 11119),
            fact("2026-10-06"),
            fact("2026-10-08", meters = 2224),
        )

        val weeks = Statistics.metersPerWeek(facts, today)

        assertEquals(LocalDate.parse("2026-08-17"), weeks.first().weekStart)
        assertEquals(LocalDate.parse("2026-10-05"), weeks.last().weekStart)
        assertEquals(listOf(3000, 0, 0, Int.MAX_VALUE, 0, 0, 0, 13343), weeks.map { it.value })
    }

    @Test
    fun `Schritte pro Woche über acht Wochen`() {
        val facts = listOf(
            fact("2026-08-16", steps = 500),
            fact("2026-08-17", steps = 3120),
            fact("2026-09-27", steps = 4000),
            fact("2026-09-28", steps = 1000),
            fact("2026-10-04", meters = 2430),
            fact("2026-10-08", steps = 6000),
        )

        val weeks = Statistics.stepsPerWeek(facts, today)

        assertEquals(8, weeks.size)
        assertEquals(listOf(3120, 0, 0, 0, 0, 4000, 1000, 6000), weeks.map { it.value })
    }
}
```
`today` ist Donnerstag, 08.10.2026, die acht Wochen beginnen also am Montag 17.08. und enden mit der Woche ab 05.10. Sonntag 16.08. gehört zur Woche davor und fällt heraus, Sonntag 23.08. und Sonntag 27.09. zählen noch zur Woche ihres Montags. Die Aktivitäten ohne Meter (30.09., 06.10.) bzw. ohne Schritte (04.10.) ändern nichts. Die Woche ab 07.09. hat `Int.MAX_VALUE` und 1 m (Sonntag 13.09.) und bleibt bei `Int.MAX_VALUE`; als `Int` summiert stünde dort −2.147.483.648.

In `backend/src/test/kotlin/de/touchgrass/StatsRoutesTest.kt` drei Stellen.

Alt:
```kotlin
    private val thursday = Clock.fixed(Instant.parse("2026-10-08T10:00:00Z"), ZoneOffset.UTC)
```
Neu:
```kotlin
    private val thursday = Clock.fixed(Instant.parse("2026-10-08T10:00:00Z"), ZoneOffset.UTC)
    private val twoSegments = listOf(
        listOf(listOf(48.0, 11.0), listOf(48.01, 11.0)),
        listOf(listOf(48.1, 11.0), listOf(48.11, 11.0)),
    )
    private val tenKm = listOf(listOf(listOf(48.0, 11.0), listOf(48.1, 11.0)))
```

Im Test `ohne Aktivitäten gibt es Nullen und keine Sportarten`. Alt:
```kotlin
        assertEquals(List(6) { 0 }, stats.kcalPerMonth.map { it.kcal })
    }
```
Neu:
```kotlin
        assertEquals(List(6) { 0 }, stats.kcalPerMonth.map { it.kcal })
        assertEquals(List(8) { 0 }, stats.metersPerWeek.map { it.meters })
        assertEquals(List(8) { 0 }, stats.stepsPerWeek.map { it.steps })
    }
```

Am Ende der Klasse. Alt:
```kotlin
        assertEquals(HttpStatusCode.Unauthorized, client.get("/api/stats").status)
    }
}
```
Neu:
```kotlin
        assertEquals(HttpStatusCode.Unauthorized, client.get("/api/stats").status)
    }

    @Test
    fun `Kilometer und Schritte pro Woche nach Berliner Wochengrenzen`() = testApplication {
        val client = startApp(thursday)
        val token = client.register("max_m").token
        client.createActivity(token, activity(startedAt = "2026-10-04T23:30:00+02:00", route = twoSegments, steps = 3000))
        client.createActivity(token, activity(startedAt = "2026-10-05T00:15:00+02:00", route = tenKm, steps = 5000))
        client.createActivity(token, activity(sportCode = "YOGA", startedAt = "2026-10-06T18:00:00+02:00"))

        val stats = client.get("/api/stats") { bearerAuth(token) }.body<StatsDto>()

        assertEquals(stats.minutesPerWeek.map { it.weekStart }, stats.metersPerWeek.map { it.weekStart })
        assertEquals(stats.minutesPerWeek.map { it.weekStart }, stats.stepsPerWeek.map { it.weekStart })
        assertEquals(listOf(0, 0, 0, 0, 0, 0, 2224, 11119), stats.metersPerWeek.map { it.meters })
        assertEquals(listOf(0, 0, 0, 0, 0, 0, 3000, 5000), stats.stepsPerWeek.map { it.steps })
    }
}
```
Die zweite Aktivität beginnt am Montag 05.10. um 00:15 Berliner Zeit, in UTC ist es noch Sonntag 22:15. Rechnete der Server die Woche in UTC, stünden ihre 11119 m in der Woche ab 28.09. Die Yoga-Aktivität ohne Strecke und Schritte zählt 0.

- [ ] **Step 9: Tests ausführen, sie müssen scheitern**

Run (im Ordner `backend`): `.\gradlew.bat --no-daemon -q test --tests 'de.touchgrass.logic.StatisticsTest' --tests 'de.touchgrass.StatsRoutesTest'`
Expected: BUILD FAILED, Kompilierfehler in `compileTestKotlin`, u. a. `Too many arguments` beim Aufruf von `ActivityFact` im Helfer `fact`, `Unresolved reference 'metersPerWeek'.` und `Unresolved reference 'stepsPerWeek'.`

- [ ] **Step 10: Wochenreihen für Meter und Schritte**

In `backend/src/main/kotlin/de/touchgrass/logic/Statistics.kt` drei Stellen.

Alt:
```kotlin
data class ActivityFact(val date: LocalDate, val durationMin: Int, val kcal: Int, val sportCode: String)
```
Neu:
```kotlin
data class ActivityFact(val date: LocalDate, val durationMin: Int, val kcal: Int, val sportCode: String, val distanceM: Int = 0, val steps: Int = 0)
```

Alt:
```kotlin
    fun minutesPerWeek(facts: List<ActivityFact>, today: LocalDate): List<WeekValue> {
        val minutes = facts.groupBy { mondayOf(it.date) }.mapValues { (_, week) -> week.sumOf { it.durationMin } }
        val current = mondayOf(today)
        return (WEEKS - 1 downTo 0).map { back ->
            val monday = current.minusWeeks(back.toLong())
            WeekValue(monday, minutes[monday] ?: 0)
        }
    }
```
Neu:
```kotlin
    fun minutesPerWeek(facts: List<ActivityFact>, today: LocalDate): List<WeekValue> = perWeek(facts, today) { it.durationMin }

    fun metersPerWeek(facts: List<ActivityFact>, today: LocalDate): List<WeekValue> = perWeek(facts, today) { it.distanceM }

    fun stepsPerWeek(facts: List<ActivityFact>, today: LocalDate): List<WeekValue> = perWeek(facts, today) { it.steps }
```

Alt:
```kotlin
    private fun mondayOf(date: LocalDate): LocalDate = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
```
Neu:
```kotlin
    private fun perWeek(facts: List<ActivityFact>, today: LocalDate, value: (ActivityFact) -> Int): List<WeekValue> {
        val totals = facts.groupBy { mondayOf(it.date) }.mapValues { (_, week) -> week.sumOf { value(it).toLong() }.coerceAtMost(Int.MAX_VALUE.toLong()).toInt() }
        val current = mondayOf(today)
        return (WEEKS - 1 downTo 0).map { back ->
            val monday = current.minusWeeks(back.toLong())
            WeekValue(monday, totals[monday] ?: 0)
        }
    }

    private fun mondayOf(date: LocalDate): LocalDate = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
```
`minutesPerWeek` liefert dasselbe wie vorher, die bisherigen Tests bleiben unverändert. Alle drei Reihen haben dieselben acht Wochen. Die Summe je Woche läuft als `Long` und wird bei `Int.MAX_VALUE` gekappt; für `minutesPerWeek` ändert das nichts.

- [ ] **Step 11: DTOs der Statistik**

In `backend/src/main/kotlin/de/touchgrass/stats/StatsDtos.kt` zwei Stellen.

Alt:
```kotlin
@Serializable
data class WeekMinutesDto(val weekStart: String, val minutes: Int)
```
Neu:
```kotlin
@Serializable
data class WeekMinutesDto(val weekStart: String, val minutes: Int)

@Serializable
data class WeekMetersDto(val weekStart: String, val meters: Int)

@Serializable
data class WeekStepsDto(val weekStart: String, val steps: Int)
```

Ende von `StatsDto`. Alt:
```kotlin
    val kcalPerMonth: List<MonthKcalDto>,
)
```
Neu:
```kotlin
    val kcalPerMonth: List<MonthKcalDto>,
    val metersPerWeek: List<WeekMetersDto>,
    val stepsPerWeek: List<WeekStepsDto>,
)
```

- [ ] **Step 12: Service der Statistik**

In `backend/src/main/kotlin/de/touchgrass/stats/StatsService.kt` zwei Stellen.

Alt:
```kotlin
            ActivityFact(BerlinTime.date(it.startedAt), it.durationMin, it.caloriesKcal, it.sportCode)
```
Neu:
```kotlin
            ActivityFact(BerlinTime.date(it.startedAt), it.durationMin, it.caloriesKcal, it.sportCode, it.distanceM ?: 0, it.steps ?: 0)
```

Alt:
```kotlin
            kcalPerMonth = Statistics.kcalPerMonth(facts, today).map { MonthKcalDto(it.month.toString(), it.value) },
        )
```
Neu:
```kotlin
            kcalPerMonth = Statistics.kcalPerMonth(facts, today).map { MonthKcalDto(it.month.toString(), it.value) },
            metersPerWeek = Statistics.metersPerWeek(facts, today).map { WeekMetersDto(it.weekStart.toString(), it.value) },
            stepsPerWeek = Statistics.stepsPerWeek(facts, today).map { WeekStepsDto(it.weekStart.toString(), it.value) },
        )
```
Der Tag einer Aktivität kommt wie bisher aus `BerlinTime.date(it.startedAt)`, die Woche also aus der Berliner Zeit. Das Backend liefert ganze Meter, in Kilometer rechnet die App um (Task 10).

- [ ] **Step 13: Tests ausführen**

Run (im Ordner `backend`): `.\gradlew.bat --no-daemon -q test --tests 'de.touchgrass.logic.StatisticsTest' --tests 'de.touchgrass.StatsRoutesTest'`
Expected: keine Ausgabe. `TEST-de.touchgrass.logic.StatisticsTest.xml` meldet `tests="6" skipped="0" failures="0" errors="0"`, `TEST-de.touchgrass.StatsRoutesTest.xml` `tests="4" … failures="0" errors="0"`.

- [ ] **Step 14: Alle Backend-Tests**

Run (im Ordner `backend`): `.\gradlew.bat --no-daemon -q test`
Expected: keine Ausgabe, 159 Tests grün (152 nach Task 2, 4 in `RouteAccessTest`, 2 neue in `StatisticsTest`, 1 neuer in `StatsRoutesTest`), in keiner `TEST-*.xml` stehen `failures` oder `errors` über 0. `PhotoRoutesTest`, `FriendVisibilityTest` und `MapRoutesTest` bleiben unverändert grün.

- [ ] **Step 15: Projekttagebuch ergänzen**

In `docs/projektdoku/projekttagebuch.md` diesen Punkt als letzte Zeile ans Ende des Abschnitts des Arbeitstags (`## TT.MM.JJJJ – …`) setzen:
```markdown
- **M9 Strecke und Schritte, Backend – Strecke abrufen, Meter und Schritte pro Woche:** `GET /api/activities/{id}/route` liefert die Strecke mit derselben Sichtbarkeitsregel wie Details und Fotos. Ohne Sicht, ohne Strecke oder ohne Aktivität antwortet der Server mit 404 „Strecke nicht gefunden.“, nie mit 401. Die Statistik nennt zusätzlich Meter und Schritte für dieselben acht Wochen wie die Minuten, mit Wochengrenzen in Berliner Zeit. Backend 159 Tests.
```
Nennt die Überschrift dieses Abschnitts M9 noch nicht, `, M9 Strecke und Schritte` anhängen, am 01.12.2026 also `## 01.12.2026 – Test der Fotos, Nachträge zur Doku, Reiter unter Erfolge, M9 Strecke und Schritte`. Gibt es für den Arbeitstag noch keinen Abschnitt, zuerst am Dateiende nach einer Leerzeile `## [Datum des Arbeitstags] – M9 Strecke und Schritte` anlegen (Datum als `TT.MM.JJJJ`) und den Punkt darunter setzen.

- [ ] **Step 16: Commit**

Im Wurzelordner:
```bash
git add docs/projektdoku/projekttagebuch.md backend/src/main/kotlin/de/touchgrass/activities/ActivityDtos.kt backend/src/main/kotlin/de/touchgrass/activities/ActivityRepository.kt backend/src/main/kotlin/de/touchgrass/activities/ActivityService.kt backend/src/main/kotlin/de/touchgrass/routes/ActivityRoutes.kt backend/src/main/kotlin/de/touchgrass/logic/Statistics.kt backend/src/main/kotlin/de/touchgrass/stats/StatsDtos.kt backend/src/main/kotlin/de/touchgrass/stats/StatsService.kt backend/src/test/kotlin/de/touchgrass/RouteAccessTest.kt backend/src/test/kotlin/de/touchgrass/logic/StatisticsTest.kt backend/src/test/kotlin/de/touchgrass/StatsRoutesTest.kt
git commit -m "Strecke abrufen, Meter und Schritte pro Woche in der Statistik" -m "Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
```

---

### Task 4: App – Schnittstelle und Zahlenformate

**Files:**
- Modify: `app/src/main/java/de/touchgrass/data/dto/ActivityDtos.kt`, `app/src/main/java/de/touchgrass/data/dto/StatsDtos.kt`
- Modify: `app/src/main/java/de/touchgrass/data/SportApi.kt`
- Modify: `app/src/main/java/de/touchgrass/ui/activities/ActivityFormat.kt`
- Modify: `app/src/test/java/de/touchgrass/testing/Fakes.kt`, `docs/projektdoku/projekttagebuch.md`
- Test: `app/src/test/java/de/touchgrass/data/SportApiTest.kt` (ergänzen), `app/src/test/java/de/touchgrass/ui/activities/ActivityFormatTest.kt` (ergänzen)

**Interfaces:**
- Consumes: den API-Vertrag aus Task 1 in `docs/api.md` (Schnittstellenvertrag, Abschnitt 2), im Backend umgesetzt in Task 2 und 3; `apiJson` aus `data/SportApi.kt` (ignoriert unbekannte Felder, schreibt keine Standardwerte); `FakeSportApi` mit `notExpected` aus `testing/Fakes.kt`.
- Produces:
  - `SportDto(code: String, name: String, emoji: String, met: Double, tracksRoute: Boolean = false, countsSteps: Boolean = false)`
  - `CreateActivityRequest`, neu am Ende: `route: List<List<List<Double>>>? = null`, `steps: Int? = null`. Solange beide `null` sind, fehlen sie im JSON.
  - `ActivityDto`, neu am Ende: `distanceM: Int? = null`, `steps: Int? = null`, `hasRoute: Boolean = false`
  - `@Serializable data class RouteDto(val segments: List<List<List<Double>>>)` am Ende von `data/dto/ActivityDtos.kt`
  - in `data/dto/StatsDtos.kt`: `WeekMetersDto(weekStart: String, meters: Int)`, `WeekStepsDto(weekStart: String, steps: Int)`, `StatsDto.metersPerWeek: List<WeekMetersDto> = emptyList()`, `StatsDto.stepsPerWeek: List<WeekStepsDto> = emptyList()`
  - `SportApi.route(@Path("id") id: Long): RouteDto` als `@GET("activities/{id}/route")`, nach `deletePhoto`
  - in `ui/activities/ActivityFormat.kt`, am Dateiende: `fun formatKm(meters: Int, decimals: Int): String`, `fun formatCount(value: Int): String`, `fun stepsLabel(steps: Int): String`
  - `FakeSportApi.route(id: Long): RouteDto = notExpected("route")`; `Fakes.kt` importiert danach `RouteDto` (Task 9 braucht den Import für `testRoute`).

Festlegungen dieser Aufgabe (der Kopf lässt sie offen): `RouteDto` steht am Ende von `ActivityDtos.kt`, wie im Backend nach `CreateActivityResponse`. `WeekMetersDto` und `WeekStepsDto` stehen direkt vor `StatsDto`. `testSports` und `testActivity` bleiben unverändert. Über die Beispiele des Schnittstellenvertrags hinaus prüfen die Tests kaufmännisches Runden (`formatKm(2450, 1)` = „2,5 km“, `formatKm(2445, 2)` = „2,45 km“), Kilometer ohne Tausenderpunkt (`formatKm(1_234_567, 1)` = „1234,6 km“), eine Million Schritte („1.000.000“) und eine Aktivität ohne Strecke im Verlauf.

- [ ] **Step 1: Tests schreiben**

In `app/src/test/java/de/touchgrass/data/SportApiTest.kt` ersetzen:
```kotlin
import de.touchgrass.data.dto.RegisterRequest
import de.touchgrass.data.dto.SendFriendRequest
import de.touchgrass.data.dto.UpdateMeRequest
import de.touchgrass.data.dto.Visibility
```
durch:
```kotlin
import de.touchgrass.data.dto.RegisterRequest
import de.touchgrass.data.dto.RouteDto
import de.touchgrass.data.dto.SendFriendRequest
import de.touchgrass.data.dto.SportDto
import de.touchgrass.data.dto.UpdateMeRequest
import de.touchgrass.data.dto.Visibility
import de.touchgrass.data.dto.WeekMetersDto
import de.touchgrass.data.dto.WeekStepsDto
```

In derselben Datei das Ende der Klasse ersetzen:
```kotlin
        assertEquals("DELETE /api/activities/7/photo", "${request.method} ${request.path}")
    }
}
```
durch:
```kotlin
        assertEquals("DELETE /api/activities/7/photo", "${request.method} ${request.path}")
    }

    @Test
    fun `createActivity schickt Strecke und Schritte mit`() = runBlocking {
        enqueueJson(201, """{"activity":{"id":1,"username":"max_m","mine":true,"sportCode":"RUNNING","startedAt":"2026-10-05T09:30:00+02:00","durationMin":45,"caloriesKcal":480,"points":75,"visibility":"PRIVATE","distanceM":150,"steps":3120,"hasRoute":true},"pointsBreakdown":{"minutes":45,"completed":10,"newSport":20,"weeklyGoal":0,"total":75}}""")

        api.createActivity(
            CreateActivityRequest(
                "RUNNING",
                "2026-10-05T09:30:00+02:00",
                45,
                route = listOf(listOf(listOf(48.1642, 11.6056), listOf(48.1651, 11.6071))),
                steps = 3120,
            ),
        )

        val request = server.takeRequest()
        assertEquals("POST /api/activities", "${request.method} ${request.path}")
        assertEquals(
            """{"sportCode":"RUNNING","startedAt":"2026-10-05T09:30:00+02:00","durationMin":45,"route":[[[48.1642,11.6056],[48.1651,11.6071]]],"steps":3120}""",
            request.body.readUtf8(),
        )
    }

    @Test
    fun `route lädt die Abschnitte einer Aktivität`() = runBlocking {
        enqueueJson(200, """{"segments":[[[48.1642,11.6056],[48.1651,11.6071]],[[48.1702,11.6123],[48.171,11.614]]]}""")

        val route = api.route(7)

        val request = server.takeRequest()
        assertEquals("GET /api/activities/7/route", "${request.method} ${request.path}")
        assertEquals(
            RouteDto(
                listOf(
                    listOf(listOf(48.1642, 11.6056), listOf(48.1651, 11.6071)),
                    listOf(listOf(48.1702, 11.6123), listOf(48.171, 11.614)),
                ),
            ),
            route,
        )
    }

    @Test
    fun `Aktivität, Sportart und Statistik lesen die Felder für Strecke und Schritte`() = runBlocking {
        enqueueJson(
            200,
            """[{"id":7,"username":"max_m","mine":true,"sportCode":"RUNNING","startedAt":"2026-10-05T09:30:00+02:00","durationMin":45,"caloriesKcal":480,"points":75,"visibility":"PRIVATE","distanceM":2430,"steps":3120,"hasRoute":true},{"id":8,"username":"max_m","mine":true,"sportCode":"YOGA","startedAt":"2026-10-06T18:00:00+02:00","durationMin":30,"caloriesKcal":94,"points":40,"visibility":"PRIVATE","hasRoute":false}]""",
        )
        enqueueJson(200, """[{"code":"RUNNING","name":"Joggen","emoji":"🏃","met":8.0,"tracksRoute":true,"countsSteps":true},{"code":"YOGA","name":"Yoga","emoji":"🧘","met":2.5,"tracksRoute":false,"countsSteps":false}]""")
        enqueueJson(
            200,
            """{"thisWeek":{"activities":2,"minutes":75,"kcal":574},"minutesPerWeek":[{"weekStart":"2026-10-05","minutes":75}],"activitiesPerSport":[{"sportCode":"RUNNING","count":1},{"sportCode":"YOGA","count":1}],"kcalPerMonth":[{"month":"2026-10","kcal":574}],"metersPerWeek":[{"weekStart":"2026-10-05","meters":2430}],"stepsPerWeek":[{"weekStart":"2026-10-05","steps":3120}]}""",
        )

        val activities = api.activities()
        val sports = api.sports()
        val stats = api.stats()

        assertEquals(listOf(2430, null), activities.map { it.distanceM })
        assertEquals(listOf(3120, null), activities.map { it.steps })
        assertEquals(listOf(true, false), activities.map { it.hasRoute })
        assertEquals(
            listOf(SportDto("RUNNING", "Joggen", "🏃", 8.0, tracksRoute = true, countsSteps = true), SportDto("YOGA", "Yoga", "🧘", 2.5)),
            sports,
        )
        assertEquals(listOf(WeekMetersDto("2026-10-05", 2430)), stats.metersPerWeek)
        assertEquals(listOf(WeekStepsDto("2026-10-05", 3120)), stats.stepsPerWeek)
    }
}
```
Der erste Test prüft den Body wörtlich: `route` und `steps` stehen nach den Pflichtfeldern, Standardwerte fehlen weiter. Die Antwort nennt 150 m, so viel ergibt die Haversine-Formel für die zwei Punkte. Der zweite prüft Methode, Pfad und die Abschnitte als `[Breite, Länge]`. Der dritte liest im Verlauf eine Aktivität mit und eine ohne Strecke (ohne Strecke und Schritte fehlen `distanceM` und `steps` im JSON, `hasRoute` ist `false`), die Sportarten mit beiden Kennzeichen und die zwei neuen Listen der Statistik.

In `app/src/test/java/de/touchgrass/ui/activities/ActivityFormatTest.kt` ersetzen:
```kotlin
        assertEquals(listOf("🔒 Privat", "👥 Freunde", "🌎 Öffentlich"), Visibility.entries.map { it.label() })
    }
```
durch:
```kotlin
        assertEquals(listOf("🔒 Privat", "👥 Freunde", "🌎 Öffentlich"), Visibility.entries.map { it.label() })
    }

    @Test
    fun `Kilometer mit Komma und fester Zahl an Nachkommastellen`() {
        assertEquals("2,43 km", formatKm(2430, 2))
        assertEquals("2,4 km", formatKm(2430, 1))
        assertEquals("0,00 km", formatKm(0, 2))
        assertEquals("1,00 km", formatKm(999, 2))
        assertEquals("12,3 km", formatKm(12346, 1))
        assertEquals("2,5 km", formatKm(2450, 1))
        assertEquals("2,45 km", formatKm(2445, 2))
        assertEquals("1234,6 km", formatKm(1_234_567, 1))
    }

    @Test
    fun `Schritte mit Tausenderpunkt, ein Schritt in der Einzahl`() {
        assertEquals("3.120", formatCount(3120))
        assertEquals("100.000", formatCount(100000))
        assertEquals("999", formatCount(999))
        assertEquals("1.000.000", formatCount(1_000_000))
        assertEquals("3.120 Schritte", stepsLabel(3120))
        assertEquals("1 Schritt", stepsLabel(1))
        assertEquals("0 Schritte", stepsLabel(0))
    }
```
Die ersten Werte sind die Beispiele aus dem Schnittstellenvertrag (Abschnitt 4). 2450 m ergeben kaufmännisch gerundet „2,5 km“ (`HALF_EVEN` gäbe „2,4 km“), 2445 m „2,45 km“. Kilometer bekommen keinen Tausenderpunkt. Der Test für `ActivityDto.summary()` bleibt unverändert, ihn ändert erst Task 10.

- [ ] **Step 2: Tests ausführen, sie müssen scheitern**

Run (Wurzelordner): `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest --tests 'de.touchgrass.data.SportApiTest' --tests 'de.touchgrass.ui.activities.ActivityFormatTest'`
Expected: BUILD FAILED, Kompilierfehler in `:app:compileDebugUnitTestKotlin`, sinngemäß `Unresolved reference` für `RouteDto`, `WeekMetersDto`, `WeekStepsDto`, `route`, `distanceM`, `steps`, `hasRoute`, `metersPerWeek`, `stepsPerWeek`, `formatKm`, `formatCount` und `stepsLabel`; dazu passen `CreateActivityRequest` mit `route` und `steps` und `SportDto` mit `tracksRoute` und `countsSteps` zu keinem Konstruktor („None of the following candidates is applicable“).

- [ ] **Step 3: Neue Felder und `RouteDto` in den DTOs**

In `app/src/main/java/de/touchgrass/data/dto/ActivityDtos.kt` vier Stellen ändern.

Ersetzen:
```kotlin
data class SportDto(val code: String, val name: String, val emoji: String, val met: Double)
```
durch:
```kotlin
data class SportDto(
    val code: String,
    val name: String,
    val emoji: String,
    val met: Double,
    val tracksRoute: Boolean = false,
    val countsSteps: Boolean = false,
)
```

Ersetzen (Ende von `CreateActivityRequest`):
```kotlin
    val visibility: Visibility = Visibility.PRIVATE,
)
```
durch:
```kotlin
    val visibility: Visibility = Visibility.PRIVATE,
    val route: List<List<List<Double>>>? = null,
    val steps: Int? = null,
)
```

Ersetzen (Ende von `ActivityDto`):
```kotlin
    val photoVersion: Long? = null,
)
```
durch:
```kotlin
    val photoVersion: Long? = null,
    val distanceM: Int? = null,
    val steps: Int? = null,
    val hasRoute: Boolean = false,
)
```

Ersetzen (Ende von `CreateActivityResponse`, Dateiende):
```kotlin
    val newAchievements: List<AchievementDto> = emptyList(),
)
```
durch:
```kotlin
    val newAchievements: List<AchievementDto> = emptyList(),
)

@Serializable
data class RouteDto(val segments: List<List<List<Double>>>)
```

In `app/src/main/java/de/touchgrass/data/dto/StatsDtos.kt` ersetzen:
```kotlin
@Serializable
data class StatsDto(
    val thisWeek: WeekSummaryDto,
    val minutesPerWeek: List<WeekMinutesDto>,
    val activitiesPerSport: List<SportCountDto>,
    val kcalPerMonth: List<MonthKcalDto>,
)
```
durch:
```kotlin
@Serializable
data class WeekMetersDto(val weekStart: String, val meters: Int)

@Serializable
data class WeekStepsDto(val weekStart: String, val steps: Int)

@Serializable
data class StatsDto(
    val thisWeek: WeekSummaryDto,
    val minutesPerWeek: List<WeekMinutesDto>,
    val activitiesPerSport: List<SportCountDto>,
    val kcalPerMonth: List<MonthKcalDto>,
    val metersPerWeek: List<WeekMetersDto> = emptyList(),
    val stepsPerWeek: List<WeekStepsDto> = emptyList(),
)
```
Alle neuen Felder haben Standardwerte und stehen am Ende ihrer Klasse, deshalb bleiben alle bisherigen Aufrufe und Testdaten gültig (`testSports`, `testActivity`, `testStats`). Weil `apiJson` Standardwerte nicht schreibt, fehlen `route` und `steps` im Request, solange sie `null` sind; der bestehende Test `createActivity schickt Pflichtfelder und lässt Standardwerte weg` bleibt grün.

- [ ] **Step 4: Strecke abrufen in `SportApi`**

In `app/src/main/java/de/touchgrass/data/SportApi.kt` ersetzen:
```kotlin
import de.touchgrass.data.dto.RegisterRequest
```
durch:
```kotlin
import de.touchgrass.data.dto.RegisterRequest
import de.touchgrass.data.dto.RouteDto
```

In derselben Datei ersetzen:
```kotlin
    @DELETE("activities/{id}/photo")
    suspend fun deletePhoto(@Path("id") id: Long)
```
durch:
```kotlin
    @DELETE("activities/{id}/photo")
    suspend fun deletePhoto(@Path("id") id: Long)

    @GET("activities/{id}/route")
    suspend fun route(@Path("id") id: Long): RouteDto
```

- [ ] **Step 5: Test-Fake ergänzen**

In `app/src/test/java/de/touchgrass/testing/Fakes.kt` ersetzen:
```kotlin
import de.touchgrass.data.dto.RegisterRequest
```
durch:
```kotlin
import de.touchgrass.data.dto.RegisterRequest
import de.touchgrass.data.dto.RouteDto
```

In derselben Datei ersetzen:
```kotlin
    override suspend fun deletePhoto(id: Long): Unit = notExpected("deletePhoto")
```
durch:
```kotlin
    override suspend fun deletePhoto(id: Long): Unit = notExpected("deletePhoto")
    override suspend fun route(id: Long): RouteDto = notExpected("route")
```
Ohne diese Zeile kompiliert `FakeSportApi` nicht mehr, weil `SportApi` jetzt `route` verlangt.

- [ ] **Step 6: Zahlenformate**

In `app/src/main/java/de/touchgrass/ui/activities/ActivityFormat.kt` ersetzen:
```kotlin
import de.touchgrass.data.dto.Visibility
import java.time.LocalDate
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
```
durch:
```kotlin
import de.touchgrass.data.dto.Visibility
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
```

In derselben Datei das Dateiende ersetzen:
```kotlin
    Visibility.PUBLIC -> "🌎 Öffentlich"
}
```
durch:
```kotlin
    Visibility.PUBLIC -> "🌎 Öffentlich"
}

fun formatKm(meters: Int, decimals: Int): String =
    BigDecimal(meters).movePointLeft(3).setScale(decimals, RoundingMode.HALF_UP).toPlainString().replace('.', ',') + " km"

fun formatCount(value: Int): String = "%,d".format(Locale.GERMANY, value)

fun stepsLabel(steps: Int): String = if (steps == 1) "1 Schritt" else "${formatCount(steps)} Schritte"
```
`BigDecimal` rundet die Meter ohne Fehler von Gleitkommazahlen, `toPlainString` schreibt nie die Exponentenform. `formatCount` nutzt fest `Locale.GERMANY`, das Ergebnis hängt also nicht von der Sprache des Handys oder des Rechners ab.

- [ ] **Step 7: Tests ausführen**

Run (Wurzelordner): `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest --tests 'de.touchgrass.data.SportApiTest' --tests 'de.touchgrass.ui.activities.ActivityFormatTest'`
Expected: keine Ausgabe. `TEST-de.touchgrass.data.SportApiTest.xml` meldet `tests="23" skipped="0" failures="0" errors="0"` (20 bisher, 3 neu), `TEST-de.touchgrass.ui.activities.ActivityFormatTest.xml` meldet `tests="6" skipped="0" failures="0" errors="0"` (4 bisher, 2 neu).

- [ ] **Step 8: Alle App-Tests**

Run (Wurzelordner): `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest`
Expected: keine Ausgabe, 157 Tests grün (152 bisher, dazu 3 in `SportApiTest` und 2 in `ActivityFormatTest`), in keiner `TEST-*.xml` stehen `failures` oder `errors` über 0. Von Hand ist in dieser Aufgabe nichts zu prüfen: Sie ändert nur Datenklassen, die Schnittstelle und reine Funktionen, angezeigt werden die Werte erst ab Task 7.

- [ ] **Step 9: Projekttagebuch**

In `docs/projektdoku/projekttagebuch.md` diesen Punkt als letzte Zeile ans Ende des Abschnitts des Arbeitstags setzen. Nennt dessen Überschrift M9 noch nicht, `, M9 Strecke und Schritte` anhängen; gibt es für den Arbeitstag noch keinen Abschnitt, zuerst am Dateiende nach einer Leerzeile `## [Datum des Arbeitstags] – M9 Strecke und Schritte` anlegen (Datum als `TT.MM.JJJJ`):
```markdown
- **M9 Strecke und Schritte, App – Schnittstelle und Zahlenformate:** Die App kennt die neuen Felder der API: ob eine Sportart Strecke und Schritte aufzeichnet, Strecke und Schritte beim Anlegen, Distanz, Schritte und `hasRoute` an jeder Aktivität sowie Meter und Schritte pro Woche in der Statistik. Die Strecke einer Aktivität lädt sie über `GET /api/activities/{id}/route`. Neue Zahlenformate: Kilometer mit Komma und kaufmännisch gerundet („2,43 km“), Schritte mit Tausenderpunkt („3.120 Schritte“, in der Einzahl „1 Schritt“). App 157 Tests.
```

- [ ] **Step 10: Commit**

Im Wurzelordner:
```bash
git add app/src/main/java/de/touchgrass/data/dto/ActivityDtos.kt app/src/main/java/de/touchgrass/data/dto/StatsDtos.kt app/src/main/java/de/touchgrass/data/SportApi.kt app/src/main/java/de/touchgrass/ui/activities/ActivityFormat.kt app/src/test/java/de/touchgrass/testing/Fakes.kt app/src/test/java/de/touchgrass/data/SportApiTest.kt app/src/test/java/de/touchgrass/ui/activities/ActivityFormatTest.kt docs/projektdoku/projekttagebuch.md
git commit -m "App: Strecke und Schritte in der Schnittstelle, Formate für Kilometer und Schritte" -m "Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
git status --short
```
Expected: `git status --short` gibt nichts aus. Ein Hinweis von Git zu Zeilenenden („LF will be replaced by CRLF“) ist harmlos, Git für Windows ist mit `core.autocrlf=true` eingerichtet.

---

### Task 5: App – Aufzeichnung ohne Android und Zwischenspeicher

**Files:**
- Create: `app/src/main/java/de/touchgrass/data/Track.kt`, `app/src/main/java/de/touchgrass/data/TrackStore.kt`
- Test: `app/src/test/java/de/touchgrass/data/TrackTest.kt`, `app/src/test/java/de/touchgrass/data/TrackStoreTest.kt` (beide neu)
- Modify: `docs/projektdoku/projekttagebuch.md`

**Interfaces:**
- Consumes: Plugin kotlinx.serialization und `kotlinx-serialization-json` 1.9.0 (beide schon in der App), `MutableStateFlow` aus kotlinx.coroutines; aus den Global Constraints die Grenzen (`25f`, `5.0`, `20_000`, `300_000`) und die Haversine-Formel mit `6_371_000.0`, `sqrt(a)` höchstens 1 und der Summe gekappt bei `Int.MAX_VALUE`, dieselbe wie `RouteDistance` im Backend (Task 2). Aus Task 4 nutzt diese Aufgabe nichts, sie baut nur auf ihrem Stand auf.
- Produces:
  - `data/Track.kt`: `@Serializable data class Track(val sportLabel: String, val tracksRoute: Boolean, val countsSteps: Boolean, val segments: List<List<List<Double>>> = emptyList(), val steps: Int? = null, val lastStepCounter: Float? = null, val paused: Boolean = false)` mit `fun resume(): Track`, `fun pause(): Track`, `fun withLocation(latitude: Double, longitude: Double, accuracyM: Float?): Track`, `fun withStepCounter(counter: Float): Track`, `fun route(): List<List<List<Double>>>?`, `fun distanceM(): Int`, `fun startPoint(): List<Double>?`, `fun stepsToSend(): Int?`. Verhalten wie im Schnittstellenvertrag, Abschnitt 5. Ändert sich nichts (Pause, ungenauer oder zu naher Punkt, volle Strecke, zweites `pause()`, derselbe Zählerstand wie zuletzt), liefern die Funktionen `this`.
  - `data/TrackStore.kt`: `class TrackStore(private val file: File, private val onWriteError: (IOException) -> Unit = {})` mit `val track: StateFlow<Track?>`, `@Synchronized fun start(track: Track)` (ersetzt eine vorhandene Aufzeichnung, schreibt sofort), `@Synchronized fun update(change: (Track) -> Track)` (nur mit Aufzeichnung; liefert `change` dasselbe Objekt, wird nichts geschrieben), `@Synchronized fun clear()` (löscht `track.json` und `track.json.tmp`, `track` wird `null`). Liest die Datei im Konstruktor; fehlt sie oder ist sie kaputt, ist `track` `null`. Ein Schreibfehler (`IOException`) beendet die Aufzeichnung nicht: `track` hat trotzdem den neuen Stand, den Fehler bekommt `onWriteError`.
  - Testaufbau für Task 7 und 8 (hier nachgerechnet): `tracks.start(Track("🏃 Joggen", tracksRoute = true, countsSteps = true))` und `tracks.update { it.resume().withLocation(48.0, 11.0, 5f).withLocation(48.1, 11.0, 5f).withStepCounter(1000f).withStepCounter(4120f) }` ergeben `route()` = `[[[48.0, 11.0], [48.1, 11.0]]]`, `distanceM()` = 11119, `steps` = 3120 und `startPoint()` = `[48.0, 11.0]`.

Festlegungen dieser Aufgabe (der Kopf lässt sie offen): Die privaten Namen in `Track.kt` heißen `MAX_ACCURACY_M`, `MIN_DISTANCE_M`, `MAX_POINTS`, `MAX_STEPS`, `EARTH_RADIUS_M`, `roundedDegrees` und `metersBetween`. `resume()` liefert immer eine neue Kopie, `update(Track::resume)` schreibt beim Start des Dienstes also einmal; das ist gewollt. `TrackStore` legt keinen Ordner an (`noBackupFilesDir` gibt es immer), und eine kaputte Datei bleibt liegen, bis `start` sie überschreibt oder `clear` sie löscht. Kommentare gibt es an genau drei Stellen: Rundung, Neustart des Schrittzählers, Schreibfehler.

- [ ] **Step 1: Tests schreiben**

`app/src/test/java/de/touchgrass/data/TrackTest.kt`:
```kotlin
package de.touchgrass.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackTest {
    private val walking = Track("🚶 Gehen", tracksRoute = true, countsSteps = true)

    @Test
    fun `ungenaue Punkte und Punkte unter 5 Metern Abstand fallen weg`() {
        val track = walking.resume()
            .withLocation(48.0, 11.0, 25f)
            .withLocation(48.1, 11.0, 25.5f)
            .withLocation(48.00003, 11.0, 5f)
            .withLocation(48.00006, 11.0, 5f)
            .withLocation(48.1234564, 11.9876546, null)

        assertEquals(
            listOf(listOf(listOf(48.0, 11.0), listOf(48.00006, 11.0), listOf(48.123456, 11.987655))),
            track.segments,
        )
    }

    @Test
    fun `in der Pause entstehen weder Punkte noch Schritte, Weiter beginnt einen neuen Abschnitt`() {
        val paused = walking.resume()
            .withLocation(48.0, 11.0, 5f)
            .withLocation(48.01, 11.0, 5f)
            .withStepCounter(1000f)
            .withStepCounter(1100f)
            .pause()

        val resumed = paused.withLocation(48.05, 11.0, 5f).withStepCounter(1300f).resume()
            .withLocation(48.1, 11.0, 5f)
            .withLocation(48.11, 11.0, 5f)

        assertTrue(paused.paused)
        assertNull(paused.lastStepCounter)
        assertSame(paused, paused.withLocation(48.05, 11.0, 5f))
        assertSame(paused, paused.withStepCounter(1300f))
        assertSame(paused, paused.pause())
        assertFalse(resumed.paused)
        assertEquals(
            listOf(listOf(listOf(48.0, 11.0), listOf(48.01, 11.0)), listOf(listOf(48.1, 11.0), listOf(48.11, 11.0))),
            resumed.segments,
        )
        assertEquals(100, resumed.steps)
        assertEquals(3, resumed.resume().resume().segments.size)
        assertEquals(
            listOf(listOf(listOf(48.0, 11.0), listOf(48.01, 11.0)), listOf(listOf(48.01001, 11.0))),
            paused.resume().withLocation(48.01001, 11.0, 5f).segments,
        )
    }

    @Test
    fun `Schritte zählen ab dem Wert beim Start und beim Weiter`() {
        val started = walking.resume()

        val track = started
            .withStepCounter(1000f)
            .withStepCounter(1100f)
            .pause()
            .withStepCounter(1500f)
            .resume()
            .withStepCounter(2000f)
            .withStepCounter(2050f)

        assertNull(started.stepsToSend())
        assertEquals(0, started.withStepCounter(1000f).stepsToSend())
        assertEquals(150, track.steps)
        assertEquals(150, track.stepsToSend())
        assertSame(track, track.withStepCounter(2050f))
    }

    @Test
    fun `springt der Schrittzähler nach einem Neustart zurück, zählt die App ab dem neuen Wert weiter`() {
        val counted = walking.resume().withStepCounter(1000f).withStepCounter(1200f)

        val afterReboot = counted.resume().withStepCounter(50f).withStepCounter(80f)
        val afterServiceRestart = counted.resume().withStepCounter(1500f)

        assertEquals(230, afterReboot.steps)
        assertEquals(500, afterServiceRestart.steps)
    }

    @Test
    fun `Live-Distanz verbindet keine Abschnitte, gesendet werden nur Abschnitte ab 2 Punkten`() {
        val track = walking.resume()
            .withLocation(47.9, 11.0, 5f)
            .pause().resume()
            .withLocation(48.0, 11.0, 5f)
            .withLocation(48.01, 11.0, 5f)
            .pause().resume()
            .withLocation(48.1, 11.0, 5f)
            .withLocation(48.11, 11.0, 5f)
            .pause().resume()
        val onePoint = walking.withLocation(48.0, 11.0, 5f)

        assertEquals(2224, track.distanceM())
        assertEquals(
            listOf(listOf(listOf(48.0, 11.0), listOf(48.01, 11.0)), listOf(listOf(48.1, 11.0), listOf(48.11, 11.0))),
            track.route(),
        )
        assertEquals(listOf(48.0, 11.0), track.startPoint())
        assertEquals(listOf(listOf(listOf(48.0, 11.0))), onePoint.segments)
        assertEquals(0, onePoint.distanceM())
        assertNull(onePoint.route())
        assertNull(onePoint.startPoint())
    }

    @Test
    fun `höchstens 20000 Punkte, gesendet höchstens 300000 Schritte`() {
        val points = List(20_000) { listOf(48.0 + it / 10_000.0, 11.0) }
        val full = Track("🚶 Gehen", tracksRoute = true, countsSteps = true, segments = listOf(points.take(10_000), points.drop(10_000)))
        val oneMissing = full.copy(segments = listOf(points.take(10_000), points.drop(10_000).dropLast(1)))
        val poles = full.copy(segments = listOf(List(20_000) { if (it % 2 == 0) listOf(90.0, 0.0) else listOf(-90.0, 0.0) }))

        assertSame(full, full.withLocation(50.0, 11.0, 5f))
        assertEquals(20_000, oneMissing.withLocation(50.0, 11.0, 5f).segments.sumOf { it.size })
        assertEquals(300_000, full.copy(steps = 300_001).stepsToSend())
        assertEquals(299_999, full.copy(steps = 299_999).stepsToSend())
        assertEquals(Int.MAX_VALUE, poles.distanceM())
    }
}
```
Zu den Werten (Haversine mit 6.371.000 m):
- Test 1: 0,00003° Breite sind 3,3 m, 0,00006° sind 6,7 m. Der Punkt mit 25,5 m Ungenauigkeit läge weit genug weg und fällt nur wegen der Genauigkeit weg, der mit genau 25 m bleibt. Der letzte Punkt hat keine Angabe zur Genauigkeit, bleibt und wird auf 6 Nachkommastellen gerundet (48,1234564 → 48,123456, 11,9876546 → 11,987655).
- Test 2: In der Pause liefern `withLocation`, `withStepCounter` und ein zweites `pause()` dasselbe Objekt, `pause()` vergisst den Zählerstand. Zweimal `resume()` hängt nur einen leeren Abschnitt an. Der erste Punkt eines neuen Abschnitts bleibt immer: Nach `pause()` und `resume()` beginnt `[48.01001, 11.0]` den neuen Abschnitt, obwohl er nur 1,1 m neben dem letzten Punkt des vorigen liegt.
- Test 3: Bis zum ersten Wert des Zählers gibt es keine Schritte (`null`), mit dem ersten Wert 0. 1000 → 1100 sind 100, der Wert 1500 in der Pause zählt nicht, nach „Weiter“ ist 2000 der Ausgangswert, 2050 bringt 50 dazu. Derselbe Zählerstand noch einmal ändert nichts: `withStepCounter` liefert dasselbe Objekt, und `TrackStore.update` schreibt nicht.
- Test 4: Nach einem Neustart des Handys fällt der Zähler von 1200 auf 50 und wird neuer Ausgangswert (200 + 30). Beendet Android nur den Dienst, startet er ohne Pause neu (`resume()` ohne `pause()`): Der letzte Zählerstand gilt weiter, die Schritte der Lücke zählen mit (200 + 300).
- Test 5: 0,01° Breite sind 1.112 m, zwei Abschnitte 2.224 m wie `twoSegments` im Backend; verbunden wären es über 23 km. Der erste Abschnitt mit einem Punkt und der leere letzte fehlen in `route()`, Startpunkt ist deshalb `[48.0, 11.0]`. Ohne vorheriges `resume()` legt `withLocation` den ersten Abschnitt an.
- Test 6: Die vorbereiteten Punkte liegen 11 m auseinander, der neue Punkt wäre also weit genug weg. Bei 20.000 Punkten bleibt die Aufzeichnung dasselbe Objekt, bei 19.999 kommt der Punkt noch dazu. 20.000 Punkte im Wechsel zwischen Nord- und Südpol sind 19.999 halbe Erdumfänge, 400.281.720.834 m; `distanceM()` kappt das wie das Backend bei `Int.MAX_VALUE`, ohne Kappung käme 849.762.306 heraus.

`app/src/test/java/de/touchgrass/data/TrackStoreTest.kt`:
```kotlin
package de.touchgrass.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class TrackStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val file by lazy { File(folder.root, "track.json") }
    private val tmp by lazy { File(folder.root, "track.json.tmp") }

    private val running = Track("🏃 Joggen", tracksRoute = true, countsSteps = true)

    @Test
    fun `Aufzeichnung übersteht einen neuen Speicher auf derselben Datei`() {
        val store = TrackStore(file)
        store.start(running)
        store.update { it.resume().withLocation(48.1642, 11.6056, 5f).withLocation(48.1651, 11.6071, 5f) }
        store.update { it.resume().withStepCounter(12110f).withStepCounter(15230f) }

        val reopened = TrackStore(file)

        assertEquals(store.track.value, reopened.track.value)
        assertEquals(
            """{"sportLabel":"🏃 Joggen","tracksRoute":true,"countsSteps":true,"segments":[[[48.1642,11.6056],[48.1651,11.6071]],[]],"steps":3120,"lastStepCounter":15230.0}""",
            file.readText(),
        )
        assertFalse(tmp.exists())
    }

    @Test
    fun `clear löscht Datei und Zustand`() {
        val store = TrackStore(file)
        store.start(running)
        tmp.writeText("Rest eines abgebrochenen Schreibens")

        store.clear()

        assertNull(store.track.value)
        assertFalse(file.exists())
        assertFalse(tmp.exists())
        assertNull(TrackStore(file).track.value)
    }

    @Test
    fun `ohne Aufzeichnung ändert update nichts`() {
        val store = TrackStore(file)

        store.update { it.resume().withLocation(48.0, 11.0, 5f) }

        assertNull(store.track.value)
        assertFalse(file.exists())

        store.start(running.pause())
        file.delete()
        store.update { it.withLocation(48.0, 11.0, 5f) }

        assertEquals(running.pause(), store.track.value)
        assertFalse(file.exists())
    }

    @Test
    fun `kaputte Datei ergibt keine Aufzeichnung`() {
        val broken = listOf("", """{"sportLabel":"🏃 Joggen","tracksRoute":tr""", """{"segments":[]}""").map { content ->
            file.writeText(content)
            TrackStore(file).track.value
        }
        val store = TrackStore(file)
        store.start(running)

        assertEquals(listOf(null, null, null), broken)
        assertEquals(running, TrackStore(file).track.value)
    }

    @Test
    fun `ein Schreibfehler beendet die Aufzeichnung nicht`() {
        val errors = mutableListOf<IOException>()
        val store = TrackStore(File(folder.root, "fehlt/track.json"), onWriteError = { errors += it })

        store.start(running)

        assertEquals(running, store.track.value)
        assertEquals(1, errors.size)
    }
}
```
Ein neuer `TrackStore` auf derselben Datei steht für das Beenden der App. Der Inhalt der Datei ist wörtlich das Beispiel aus dem Schnittstellenvertrag (Abschnitt 5): Standardwerte wie `paused = false` fehlen, das Emoji steht unverändert im UTF-8-Text, nach dem Schreiben bleibt keine `track.json.tmp` liegen. Der zweite Teil von `ohne Aufzeichnung ändert update nichts` prüft die Regel „dasselbe Objekt, nichts schreiben“: Ein Punkt in der Pause ändert nichts, die vorher gelöschte Datei bleibt weg. Kaputt sind eine leere Datei, abgebrochenes JSON und JSON ohne Pflichtfelder; danach ersetzt `start` die kaputte Datei. Im letzten Test liegt die Datei in einem Ordner, den es nicht gibt: Schon `track.json.tmp` lässt sich nicht schreiben (`FileNotFoundException`, eine `IOException`). `start` wirft trotzdem nicht, die Aufzeichnung steht im Speicher, und `onWriteError` bekommt genau diesen einen Fehler. Dass die Datei beim Lesen im Konstruktor fehlt, ist kein Schreibfehler und kommt dort nicht an.

- [ ] **Step 2: Tests ausführen, sie müssen scheitern**

Run (Wurzelordner): `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest --tests 'de.touchgrass.data.TrackTest' --tests 'de.touchgrass.data.TrackStoreTest'`
Expected: BUILD FAILED, Kompilierfehler in `:app:compileDebugUnitTestKotlin`, sinngemäß `Unresolved reference 'Track'` und `Unresolved reference 'TrackStore'`.

- [ ] **Step 3: Aufzeichnung ohne Android**

`app/src/main/java/de/touchgrass/data/Track.kt`:
```kotlin
package de.touchgrass.data

import kotlinx.serialization.Serializable
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

private const val MAX_ACCURACY_M = 25f
private const val MIN_DISTANCE_M = 5.0
private const val MAX_POINTS = 20_000
private const val MAX_STEPS = 300_000
private const val EARTH_RADIUS_M = 6_371_000.0

@Serializable
data class Track(
    val sportLabel: String,
    val tracksRoute: Boolean,
    val countsSteps: Boolean,
    val segments: List<List<List<Double>>> = emptyList(),
    val steps: Int? = null,
    val lastStepCounter: Float? = null,
    val paused: Boolean = false,
) {
    fun resume(): Track =
        copy(paused = false, segments = if (segments.lastOrNull()?.isEmpty() == true) segments else segments.plusElement(emptyList()))

    fun pause(): Track = if (paused) this else copy(paused = true, lastStepCounter = null)

    fun withLocation(latitude: Double, longitude: Double, accuracyM: Float?): Track {
        if (paused || (accuracyM != null && accuracyM > MAX_ACCURACY_M) || segments.sumOf { it.size } >= MAX_POINTS) return this
        val point = listOf(roundedDegrees(latitude), roundedDegrees(longitude))
        val last = segments.lastOrNull()?.lastOrNull()
        if (last != null && metersBetween(last, point) < MIN_DISTANCE_M) return this
        val segment = segments.lastOrNull().orEmpty().plusElement(point)
        return copy(segments = segments.dropLast(1).plusElement(segment))
    }

    fun withStepCounter(counter: Float): Track {
        val last = lastStepCounter
        return when {
            paused || counter == last -> this
            // Nach einem Neustart des Handys beginnt der Schrittzähler wieder bei 0.
            last == null || counter < last -> copy(steps = steps ?: 0, lastStepCounter = counter)
            else -> copy(steps = (steps ?: 0) + (counter - last).toInt(), lastStepCounter = counter)
        }
    }

    fun route(): List<List<List<Double>>>? = segments.filter { it.size >= 2 }.ifEmpty { null }

    fun distanceM(): Int =
        Math.round(segments.sumOf { segment -> segment.zipWithNext(::metersBetween).sum() }).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()

    fun startPoint(): List<Double>? = route()?.first()?.first()

    fun stepsToSend(): Int? = steps?.let { minOf(it, MAX_STEPS) }
}

// Sechs Nachkommastellen sind etwa 11 cm genau, so braucht ein Punkt rund 20 Byte JSON.
private fun roundedDegrees(value: Double): Double = Math.round(value * 1_000_000.0) / 1_000_000.0

private fun metersBetween(from: List<Double>, to: List<Double>): Double {
    val dLat = Math.toRadians(to[0] - from[0])
    val dLon = Math.toRadians(to[1] - from[1])
    val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(from[0])) * cos(Math.toRadians(to[0])) * sin(dLon / 2).pow(2)
    return 2 * EARTH_RADIUS_M * asin(sqrt(a).coerceAtMost(1.0))
}
```
Ein neuer Punkt kommt immer ans Ende des letzten Abschnitts; gibt es noch keinen, entsteht der erste. Der Mindestabstand gilt zum letzten Punkt dieses Abschnitts, der erste Punkt eines neuen (leeren) Abschnitts bleibt deshalb immer. Meldet der Schrittzähler denselben Stand wie zuletzt, liefert `withStepCounter` `this`, damit `TrackStore.update` nicht ohne Änderung schreibt. Abschnitte mit einem Punkt tragen zur Distanz nichts bei, `distanceM()` ist damit genau die Distanz von `route()`, die das Backend aus denselben gerundeten Punkten rechnet. `sqrt(a)` höchstens 1 und die Kappung bei `Int.MAX_VALUE` stehen wie in `RouteDistance` (Task 2), damit App und Backend dieselbe Formel rechnen; die Begründung steht dort als Kommentar, bei echten Aufzeichnungen ändern beide nichts.

- [ ] **Step 4: Zwischenspeicher**

`app/src/main/java/de/touchgrass/data/TrackStore.kt`:
```kotlin
package de.touchgrass.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

class TrackStore(private val file: File, private val onWriteError: (IOException) -> Unit = {}) {
    private val json = Json { ignoreUnknownKeys = true }
    private val tmp = File(file.path + ".tmp")
    private val _track = MutableStateFlow(read())
    val track: StateFlow<Track?> = _track.asStateFlow()

    @Synchronized
    fun start(track: Track) {
        write(track)
    }

    @Synchronized
    fun update(change: (Track) -> Track) {
        val current = _track.value ?: return
        val changed = change(current)
        if (changed !== current) write(changed)
    }

    @Synchronized
    fun clear() {
        _track.value = null
        file.delete()
        tmp.delete()
    }

    private fun read(): Track? =
        try {
            json.decodeFromString(Track.serializer(), file.readText())
        } catch (e: IOException) {
            null
        } catch (e: IllegalArgumentException) {
            null
        }

    private fun write(track: Track) {
        _track.value = track
        try {
            tmp.writeText(json.encodeToString(Track.serializer(), track))
            Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE)
        } catch (e: IOException) {
            // Ein Schreibfehler, etwa bei vollem Speicher, beendet die Aufzeichnung nicht; sie läuft im Speicher weiter, den Fehler bekommt onWriteError. Nur wenn Android die App vor dem nächsten gelungenen Schreiben beendet, fehlen die neuen Werte.
            onWriteError(e)
        }
    }
}
```
`json`, `tmp` und `_track` stehen in dieser Reihenfolge, weil `read()` im Konstruktor `json` braucht. Eine fehlende Datei meldet `readText` als `FileNotFoundException` (eine `IOException`), kaputtes JSON meldet kotlinx.serialization als `SerializationException` (eine `IllegalArgumentException`). `ATOMIC_MOVE` ersetzt eine vorhandene `track.json` unter Android (`rename`) wie unter Windows im Test (`MoveFileEx` mit Ersetzen), es liegt also nie eine halb geschriebene Datei da. Einen eigenen Dispatcher gibt es nicht, wie bei `PendingPhotos`: Aufrufer sind der Hauptthread (Dienst, ViewModels) und der Abmelde-Collector im `AppContainer`, alle drei Funktionen sind `@Synchronized`. Den Dateinamen `File(context.noBackupFilesDir, "track.json")` und `onWriteError` setzt erst Task 6 im `AppContainer`, dort geht ein Schreibfehler mit `Log.w` ins Log. `TrackStore` selbst schreibt kein Log, weil es in JVM-Tests läuft (Global Constraints); ohne Rückruf, etwa in den Tests von Task 7 und 8, bleibt es beim Standard `{}`.

Nicht in dieser Aufgabe prüfbar und deshalb in der Testcheckliste aus Task 11 (Abschnitt „9. Strecke und Schritte“): ob die Datei unter `noBackupFilesDir` liegt und ob eine Aufzeichnung ein echtes Beenden der App durch Android übersteht. Die Regeln dahinter decken `TrackTest` und `TrackStoreTest` ab.

- [ ] **Step 5: Tests ausführen**

Run (Wurzelordner): `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest --tests 'de.touchgrass.data.TrackTest' --tests 'de.touchgrass.data.TrackStoreTest'`
Expected: keine Ausgabe. `TEST-de.touchgrass.data.TrackTest.xml` meldet `tests="6" skipped="0" failures="0" errors="0"`, `TEST-de.touchgrass.data.TrackStoreTest.xml` meldet `tests="5" skipped="0" failures="0" errors="0"`.

- [ ] **Step 6: Alle App-Tests**

Run (Wurzelordner): `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest`
Expected: keine Ausgabe, 168 Tests grün (157 nach Task 4, dazu 6 in `TrackTest` und 5 in `TrackStoreTest`), in keiner `TEST-*.xml` stehen `failures` oder `errors` über 0.

- [ ] **Step 7: Projekttagebuch**

In `docs/projektdoku/projekttagebuch.md` diesen Punkt als letzte Zeile ans Ende des Abschnitts des Arbeitstags setzen. Nennt dessen Überschrift M9 noch nicht, `, M9 Strecke und Schritte` anhängen; gibt es für den Arbeitstag noch keinen Abschnitt, zuerst am Dateiende nach einer Leerzeile `## [Datum des Arbeitstags] – M9 Strecke und Schritte` anlegen (Datum als `TT.MM.JJJJ`):
```markdown
- **M9 Strecke und Schritte, App – Aufzeichnung und Zwischenspeicher:** Die Regeln der Aufzeichnung stecken in der Klasse `Track`, ohne Android und mit Tests: Punkte mit mehr als 25 m Ungenauigkeit oder weniger als 5 m Abstand zum letzten fallen weg, jede Pause beginnt einen neuen Abschnitt, Schritte zählen ab dem Wert des Schrittzählers beim Start und bei „Weiter“, auch nach einem Neustart des Handys. Gespeichert werden höchstens 20.000 Punkte, gesendet höchstens 300.000 Schritte, die Distanz rechnet die App wie das Backend. `TrackStore` schreibt die Aufzeichnung laufend als JSON in die Datei `track.json`, über eine Zwischendatei, damit nie eine halb geschriebene Datei liegen bleibt; eine kaputte Datei gilt als keine Aufzeichnung, und ein Schreibfehler beendet die Aufzeichnung nicht, er geht an einen Rückruf. App 168 Tests.
```

- [ ] **Step 8: Commit**

Im Wurzelordner:
```bash
git add app/src/main/java/de/touchgrass/data/Track.kt app/src/main/java/de/touchgrass/data/TrackStore.kt app/src/test/java/de/touchgrass/data/TrackTest.kt app/src/test/java/de/touchgrass/data/TrackStoreTest.kt docs/projektdoku/projekttagebuch.md
git commit -m "App: Aufzeichnung von Strecke und Schritten ohne Android, Zwischenspeicher track.json" -m "Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
git status --short
```
Expected: `git status --short` gibt nichts aus. Ein Hinweis von Git zu Zeilenenden („LF will be replaced by CRLF“) ist harmlos, Git für Windows ist mit `core.autocrlf=true` eingerichtet.

---

### Task 6: App – Hintergrunddienst, Benachrichtigung und Verdrahtung

**Files:**
- Create: `app/src/main/java/de/touchgrass/recording/Recorder.kt`
- Create: `app/src/main/java/de/touchgrass/recording/RecordingNotification.kt`
- Create: `app/src/main/java/de/touchgrass/recording/RecordingService.kt`
- Create: `app/src/main/java/de/touchgrass/recording/AndroidRecorder.kt`
- Create: `app/src/main/res/drawable/ic_recording.xml`
- Modify: `app/src/main/AndroidManifest.xml`
- Modify: `app/src/main/java/de/touchgrass/AppContainer.kt`, `app/src/main/java/de/touchgrass/MainActivity.kt`
- Modify: `app/src/main/java/de/touchgrass/ui/TouchGrassRoot.kt`, `app/src/main/java/de/touchgrass/ui/Navigation.kt`
- Modify: `app/src/test/java/de/touchgrass/testing/Fakes.kt`
- Test: `app/src/test/java/de/touchgrass/recording/RecorderTest.kt` (neu)
- Modify: `docs/projektdoku/projekttagebuch.md`

**Tests:** `RecorderTest` +3 (neu). App 168 → 171, Backend bleibt bei 159.

**Interfaces:**
- Consumes:
  - aus Task 4: `SportDto(code: String, name: String, emoji: String, met: Double, tracksRoute: Boolean = false, countsSteps: Boolean = false)`.
  - aus Task 5: `Track(sportLabel: String, tracksRoute: Boolean, countsSteps: Boolean, segments: List<List<List<Double>>> = emptyList(), steps: Int? = null, lastStepCounter: Float? = null, paused: Boolean = false)` mit `fun resume(): Track`, `fun withLocation(latitude: Double, longitude: Double, accuracyM: Float?): Track`, `fun withStepCounter(counter: Float): Track`; `class TrackStore(file: File, onWriteError: (IOException) -> Unit = {})` mit `val track: StateFlow<Track?>`, `fun update(change: (Track) -> Track)` (ohne Aufzeichnung ohne Wirkung) und `fun clear()`.
  - vorhanden: `TimerState` (`startedAt: Instant`, `pausedTotal: Duration`, `isPaused`), `TimerStore.state: Flow<TimerState?>`, `AuthSession.state: StateFlow<AuthState>`, `TouchGrassApp.container`, die Routen `RecordGraph` und `TimerRoute` in `ui/Navigation.kt`.
- Produces (Paket `de.touchgrass.recording`, wie Abschnitt 6 des Schnittstellenvertrags):
  - `data class RecordingAccess(val fineLocation: Boolean = false, val activityRecognition: Boolean = false, val notifications: Boolean = false, val stepCounter: Boolean = false)`
  - `data class RecordingParts(val route: Boolean, val steps: Boolean)` mit `val any: Boolean`
  - `interface Recorder { fun access(): RecordingAccess; fun start(timer: TimerState); fun stop() }`
  - `fun recordingParts(track: Track, access: RecordingAccess): RecordingParts`, `fun serviceTypes(parts: RecordingParts): Int`, `fun recordingPermissions(sport: SportDto?, stepCounter: Boolean, sdkInt: Int): List<String>`
  - `class AndroidRecorder(private val context: Context, private val tracks: TrackStore) : Recorder`
  - `class RecordingService : Service()` mit `const val EXTRA_ROUTE = "de.touchgrass.extra.ROUTE"`, `const val EXTRA_STEPS = "de.touchgrass.extra.STEPS"`, `const val EXTRA_STARTED_AT = "de.touchgrass.extra.STARTED_AT"`
  - `fun recordingNotification(context: Context, sportLabel: String, startedAt: Long): Notification`, `const val RECORDING_CHANNEL = "recording"`, `const val RECORDING_NOTIFICATION_ID = 1`, `const val EXTRA_OPEN_TIMER = "de.touchgrass.extra.OPEN_TIMER"`
  - `R.drawable.ic_recording`
  - `AppContainer.trackStore: TrackStore`, `AppContainer.recorder: Recorder`, Methode `AppContainer.restartRecording()`
  - `fun TouchGrassRoot(container: AppContainer, openTimer: Boolean = false, onTimerOpened: () -> Unit = {})`, `fun TouchGrassNavigation(container: AppContainer, openTimer: Boolean = false, onTimerOpened: () -> Unit = {})`
  - Test: `val recordingSports: List<SportDto>` in `Fakes.kt` (CYCLING nur Strecke, RUNNING beides, YOGA nichts)

Nach dieser Aufgabe legt noch nichts eine Aufzeichnung an, das macht erst der Timer in Task 7. Bis dahin sind Dienst, Neustart in `onResume`, Tipp auf die Benachrichtigung und Beenden beim Abmelden ohne Wirkung, die App verhält sich wie vorher. Getestet werden die reinen Funktionen aus `Recorder.kt`; `RecordingService`, `AndroidRecorder`, `recordingNotification`, `AppContainer`, `MainActivity` und die Navigation prüfen Build, Lint und die Prüfung von Hand in Task 7.

- [ ] **Step 1: Test und Testdaten schreiben**

In `app/src/test/java/de/touchgrass/testing/Fakes.kt` (Anker aus Abschnitt 11 des Schnittstellenvertrags) ersetzen:

Alt:
```kotlin
    SportDto("RUNNING", "Joggen", "🏃", 8.0),
)
```
Neu:
```kotlin
    SportDto("RUNNING", "Joggen", "🏃", 8.0),
)

val recordingSports = listOf(
    SportDto("CYCLING", "Radfahren", "🚴", 7.0, tracksRoute = true),
    SportDto("RUNNING", "Joggen", "🏃", 8.0, tracksRoute = true, countsSteps = true),
    SportDto("YOGA", "Yoga", "🧘", 2.5),
)
```

`app/src/test/java/de/touchgrass/recording/RecorderTest.kt` (neu):
```kotlin
package de.touchgrass.recording

import de.touchgrass.data.Track
import de.touchgrass.data.dto.SportDto
import de.touchgrass.testing.recordingSports
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecorderTest {
    private val all = RecordingAccess(fineLocation = true, activityRecognition = true, notifications = true, stepCounter = true)

    @Test
    fun `aufgezeichnet wird nur, was Sportart, Berechtigung und Sensor erlauben`() {
        val running = Track("🏃 Joggen", tracksRoute = true, countsSteps = true)
        val cycling = Track("🚴 Radfahren", tracksRoute = true, countsSteps = false)

        assertEquals(RecordingParts(route = true, steps = true), recordingParts(running, all))
        assertEquals(RecordingParts(route = true, steps = true), recordingParts(running, all.copy(notifications = false)))
        assertEquals(RecordingParts(route = false, steps = true), recordingParts(running, all.copy(fineLocation = false)))
        assertEquals(RecordingParts(route = true, steps = false), recordingParts(running, all.copy(activityRecognition = false)))
        assertEquals(RecordingParts(route = true, steps = false), recordingParts(running, all.copy(stepCounter = false)))
        assertEquals(RecordingParts(route = true, steps = false), recordingParts(cycling, all))
        assertTrue(recordingParts(cycling, RecordingAccess(fineLocation = true)).any)
        assertFalse(recordingParts(running, RecordingAccess(notifications = true)).any)
    }

    @Test
    fun `der Dienst bekommt die Typen Standort und Gesundheit passend zu den Teilen`() {
        assertEquals(8, serviceTypes(RecordingParts(route = true, steps = false)))
        assertEquals(256, serviceTypes(RecordingParts(route = false, steps = true)))
        assertEquals(264, serviceTypes(RecordingParts(route = true, steps = true)))
        assertEquals(0, serviceTypes(RecordingParts(route = false, steps = false)))
    }

    @Test
    fun `beim Start fragt die App nur nach dem Nötigen`() {
        val (cycling, running, yoga) = recordingSports
        val stepsOnly = SportDto("STEPS", "Nur Schritte", "👣", 3.0, countsSteps = true)
        val location = listOf("android.permission.ACCESS_FINE_LOCATION", "android.permission.ACCESS_COARSE_LOCATION")
        val activity = "android.permission.ACTIVITY_RECOGNITION"
        val notifications = "android.permission.POST_NOTIFICATIONS"

        assertEquals(location + activity + notifications, recordingPermissions(running, stepCounter = true, sdkInt = 33))
        assertEquals(location + activity, recordingPermissions(running, stepCounter = true, sdkInt = 32))
        assertEquals(location + activity, recordingPermissions(running, stepCounter = true, sdkInt = 29))
        assertEquals(location, recordingPermissions(running, stepCounter = true, sdkInt = 28))
        assertEquals(location, recordingPermissions(running, stepCounter = true, sdkInt = 26))
        assertEquals(location + notifications, recordingPermissions(running, stepCounter = false, sdkInt = 33))
        assertEquals(location + notifications, recordingPermissions(cycling, stepCounter = true, sdkInt = 33))
        assertEquals(listOf(activity, notifications), recordingPermissions(stepsOnly, stepCounter = true, sdkInt = 33))
        assertEquals(emptyList<String>(), recordingPermissions(stepsOnly, stepCounter = false, sdkInt = 33))
        assertEquals(emptyList<String>(), recordingPermissions(yoga, stepCounter = true, sdkInt = 33))
        assertEquals(emptyList<String>(), recordingPermissions(null, stepCounter = true, sdkInt = 33))
    }
}
```
Der erste Test zeigt, dass Benachrichtigungen nichts daran ändern, was aufgezeichnet wird, und dass „Körperliche Aktivität“ ohne Schrittzähler nichts nützt. Der dritte Test prüft die Grenzen genau an Android 10 (API 29) und Android 13 (API 33). Die ausgedachte Sportart `stepsOnly` gibt es in V9 nicht; sie zeigt, dass ohne Schrittzähler und ohne Strecke auch nicht nach Benachrichtigungen gefragt wird. Die Tests vergleichen mit Texten und Zahlen, nicht mit `Manifest.permission` und `ServiceInfo`, damit eine vertauschte Konstante auffällt.

- [ ] **Step 2: Test ausführen, er muss scheitern**

Run (Wurzelordner): `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest --tests 'de.touchgrass.recording.RecorderTest'`
Expected: BUILD FAILED mit Kompilierfehlern in `RecorderTest.kt`: `RecordingAccess`, `RecordingParts`, `recordingParts`, `serviceTypes` und `recordingPermissions` sind unbekannt.

- [ ] **Step 3: Reine Funktionen und Interface**

`app/src/main/java/de/touchgrass/recording/Recorder.kt`:
```kotlin
package de.touchgrass.recording

import android.Manifest
import android.content.pm.ServiceInfo
import android.os.Build
import de.touchgrass.data.TimerState
import de.touchgrass.data.Track
import de.touchgrass.data.dto.SportDto

data class RecordingAccess(
    val fineLocation: Boolean = false,
    val activityRecognition: Boolean = false,
    val notifications: Boolean = false,
    val stepCounter: Boolean = false,
)

data class RecordingParts(val route: Boolean, val steps: Boolean) {
    val any: Boolean get() = route || steps
}

interface Recorder {
    fun access(): RecordingAccess
    fun start(timer: TimerState)
    fun stop()
}

fun recordingParts(track: Track, access: RecordingAccess): RecordingParts =
    RecordingParts(
        route = track.tracksRoute && access.fineLocation,
        steps = track.countsSteps && access.activityRecognition && access.stepCounter,
    )

fun serviceTypes(parts: RecordingParts): Int =
    (if (parts.route) ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION else 0) or
        (if (parts.steps) ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH else 0)

// Die Android-Version kommt als Parameter, damit die Regel im JVM-Test läuft. Dort ist Build.VERSION.SDK_INT immer 0.
fun recordingPermissions(sport: SportDto?, stepCounter: Boolean, sdkInt: Int): List<String> {
    if (sport == null) return emptyList()
    val steps = sport.countsSteps && stepCounter
    return buildList {
        if (sport.tracksRoute) {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
        if (steps && sdkInt >= Build.VERSION_CODES.Q) add(Manifest.permission.ACTIVITY_RECOGNITION)
        if ((sport.tracksRoute || steps) && sdkInt >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
    }
}
```
`Manifest.permission.*`, `ServiceInfo.FOREGROUND_SERVICE_TYPE_*` und `Build.VERSION_CODES.*` sind Konstanten zur Übersetzungszeit. Kotlin setzt ihre Werte direkt ein, im JVM-Test wird also keine Klasse aus `android.jar` geladen. `Build.VERSION.SDK_INT` darf hier nicht stehen.

- [ ] **Step 4: Test ausführen**

Run (Wurzelordner): `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest --tests 'de.touchgrass.recording.RecorderTest'`
Expected: keine Ausgabe, `app\build\test-results\testDebugUnitTest\TEST-de.touchgrass.recording.RecorderTest.xml` meldet `tests="3" skipped="0" failures="0" errors="0"`.

- [ ] **Step 5: Symbol der Benachrichtigung**

`app/src/main/res/drawable/ic_recording.xml` (ein weißer Punkt):
```xml
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="#FFFFFFFF"
        android:pathData="M12,4a8,8 0,1 1,0 16a8,8 0,1 1,0 -16z" />
</vector>
```

- [ ] **Step 6: Benachrichtigung**

`app/src/main/java/de/touchgrass/recording/RecordingNotification.kt`:
```kotlin
package de.touchgrass.recording

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import de.touchgrass.MainActivity
import de.touchgrass.R

const val RECORDING_CHANNEL = "recording"
const val RECORDING_NOTIFICATION_ID = 1
const val EXTRA_OPEN_TIMER = "de.touchgrass.extra.OPEN_TIMER"

fun recordingNotification(context: Context, sportLabel: String, startedAt: Long): Notification {
    NotificationManagerCompat.from(context).createNotificationChannel(
        NotificationChannelCompat.Builder(RECORDING_CHANNEL, NotificationManagerCompat.IMPORTANCE_LOW)
            .setName("Aufzeichnung")
            .build(),
    )
    val openTimer = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java)
            .putExtra(EXTRA_OPEN_TIMER, true)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
    return NotificationCompat.Builder(context, RECORDING_CHANNEL)
        .setSmallIcon(R.drawable.ic_recording)
        .setContentTitle("TouchGrass zeichnet auf")
        .setContentText(sportLabel)
        .setUsesChronometer(true)
        .setWhen(startedAt)
        .setShowWhen(true)
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .setCategory(NotificationCompat.CATEGORY_WORKOUT)
        .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        .setContentIntent(openTimer)
        .build()
}
```
Den Kanal anzulegen ist bei jedem Aufruf erlaubt, Android legt ihn nur einmal an. Wichtigkeit niedrig heißt: kein Ton, keine Vibration. Die Uhr in der Benachrichtigung zählt ab `startedAt` (Startzeit plus Summe der Pausen), zeigt also dieselbe Zeit wie der Timer. Der Tipp öffnet `MainActivity` mit `EXTRA_OPEN_TIMER`; läuft sie schon, kommt der Intent über `onNewIntent` an.

- [ ] **Step 7: Dienst**

`app/src/main/java/de/touchgrass/recording/RecordingService.kt`:
```kotlin
package de.touchgrass.recording

import android.Manifest
import android.annotation.SuppressLint
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.LocationManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.core.location.LocationListenerCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.location.LocationRequestCompat
import de.touchgrass.TouchGrassApp
import de.touchgrass.data.Track

const val EXTRA_ROUTE = "de.touchgrass.extra.ROUTE"
const val EXTRA_STEPS = "de.touchgrass.extra.STEPS"
const val EXTRA_STARTED_AT = "de.touchgrass.extra.STARTED_AT"

class RecordingService : Service() {
    private val trackStore by lazy { (application as TouchGrassApp).container.trackStore }
    private var locationListener: LocationListenerCompat? = null
    private var stepListener: SensorEventListener? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        // Jeder Start des Dienstes beginnt einen neuen Abschnitt und hebt die Pause auf, auch der Neustart, nachdem Android den Dienst beendet hat.
        // So verbindet die Strecke nie Punkte über eine Pause oder eine Lücke hinweg.
        trackStore.update(Track::resume)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val route = intent?.getBooleanExtra(EXTRA_ROUTE, false) == true
        val steps = intent?.getBooleanExtra(EXTRA_STEPS, false) == true
        val startedAt = intent?.getLongExtra(EXTRA_STARTED_AT, System.currentTimeMillis()) ?: System.currentTimeMillis()
        val sportLabel = trackStore.track.value?.sportLabel.orEmpty()
        ServiceCompat.startForeground(
            this,
            RECORDING_NOTIFICATION_ID,
            recordingNotification(this, sportLabel, startedAt),
            serviceTypes(RecordingParts(route, steps)),
        )
        if (route && locationListener == null) startLocation()
        if (steps && stepListener == null) startSteps()
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        stopLocation()
        stepListener?.let { getSystemService(SensorManager::class.java)?.unregisterListener(it) }
        stepListener = null
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    private fun startLocation() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) return
        val manager = getSystemService(LocationManager::class.java) ?: return
        val provider = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && LocationManagerCompat.hasProvider(manager, LocationManager.FUSED_PROVIDER)) {
            LocationManager.FUSED_PROVIDER
        } else {
            LocationManager.GPS_PROVIDER
        }
        if (!LocationManagerCompat.hasProvider(manager, provider)) return
        val request = LocationRequestCompat.Builder(5_000L).setQuality(LocationRequestCompat.QUALITY_HIGH_ACCURACY).build()
        val listener = LocationListenerCompat { location ->
            trackStore.update { it.withLocation(location.latitude, location.longitude, if (location.hasAccuracy()) location.accuracy else null) }
        }
        LocationManagerCompat.requestLocationUpdates(manager, provider, request, ContextCompat.getMainExecutor(this), listener)
        locationListener = listener
    }

    @SuppressLint("MissingPermission")
    private fun stopLocation() {
        val listener = locationListener ?: return
        getSystemService(LocationManager::class.java)?.let { LocationManagerCompat.removeUpdates(it, listener) }
        locationListener = null
    }

    private fun startSteps() {
        val manager = getSystemService(SensorManager::class.java) ?: return
        val sensor = manager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) ?: return
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                trackStore.update { it.withStepCounter(event.values[0]) }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL, 5_000_000)
        stepListener = listener
    }
}
```
Hinweise:
- `startForeground` steht als Erstes in `onStartCommand`. Android verlangt das nach `startForegroundService` innerhalb weniger Sekunden, sonst beendet es die App. Vor Android 14 lässt `ServiceCompat` den Typ `health` weg, den es dort noch nicht gibt; vor Android 10 nimmt es gar keinen Typ.
- Startet `AndroidRecorder` den Dienst erneut, während er läuft (etwa nach `MainActivity.onResume` oder mit Schritten nach einer neuen Berechtigung), ruft Android nur `onStartCommand` auf, nicht `onCreate`. Es entsteht kein neuer Abschnitt, und schon angemeldete Quellen bleiben, wie sie sind.
- Die Prüfung von `ACCESS_FINE_LOCATION` muss in `startLocation` vor `requestLocationUpdates` stehen. Nur so erkennt Lint (`MissingPermission`, ein Fehler) die Prüfung: Es sucht im selben Funktionsrumpf vor dem Aufruf nach einem Aufruf, dessen Name mit `check` beginnt und auf `Permission` endet. `removeUpdates` verlangt laut Annotation ebenfalls die Berechtigung, nimmt aber nur eine Anmeldung zurück, deshalb `@SuppressLint` an `stopLocation`.
- Hat das Gerät den gewählten Anbieter nicht, etwa ein Tablet ohne GPS, meldet `startLocation` nichts an. Sonst würfe `requestLocationUpdates` eine `IllegalArgumentException`, und weil `MainActivity.onResume` den Dienst neu startet, stürzte die App bei jedem Öffnen ab, solange der Timer läuft.
- Standort und Schritte kommen auf dem Hauptthread an (`getMainExecutor`, `registerListener` ohne `Handler`). `TrackStore` ist `@Synchronized` und schreibt die Datei selbst. Punkte und Schritte, die nach „Pause“ noch eintreffen, verwirft `Track`, weil der Timer den Zwischenspeicher vorher auf `paused` setzt (Task 7).
- Den Zwischenspeicher fasst `onDestroy` nicht an. `START_NOT_STICKY`: Beendet Android den Dienst, startet erst `MainActivity.onResume` ihn wieder (Step 10 und 11).

- [ ] **Step 8: Android-Umsetzung von `Recorder`**

`app/src/main/java/de/touchgrass/recording/AndroidRecorder.kt`:
```kotlin
package de.touchgrass.recording

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import de.touchgrass.data.TimerState
import de.touchgrass.data.TrackStore

class AndroidRecorder(private val context: Context, private val tracks: TrackStore) : Recorder {
    override fun access(): RecordingAccess = RecordingAccess(
        fineLocation = granted(Manifest.permission.ACCESS_FINE_LOCATION),
        activityRecognition = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || granted(Manifest.permission.ACTIVITY_RECOGNITION),
        notifications = NotificationManagerCompat.from(context).areNotificationsEnabled(),
        stepCounter = context.getSystemService(SensorManager::class.java)?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null,
    )

    override fun start(timer: TimerState) {
        val track = tracks.track.value ?: return
        val parts = recordingParts(track, access())
        if (!parts.any) return
        val intent = Intent(context, RecordingService::class.java)
            .putExtra(EXTRA_ROUTE, parts.route)
            .putExtra(EXTRA_STEPS, parts.steps)
            .putExtra(EXTRA_STARTED_AT, timer.startedAt.plus(timer.pausedTotal).toEpochMilli())
        try {
            ContextCompat.startForegroundService(context, intent)
        } catch (e: IllegalStateException) {
            Log.w("TouchGrass", "Aufzeichnung nicht gestartet", e)
        }
    }

    override fun stop() {
        context.stopService(Intent(context, RecordingService::class.java))
    }

    private fun granted(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}
```
Ab Android 12 wirft `startForegroundService` aus dem Hintergrund eine `ForegroundServiceStartNotAllowedException`, eine `IllegalStateException`. Die App läuft dann ohne Dienst weiter, der nächste Start (Weiter, Öffnen der App) versucht es erneut. Ohne Teil, der aufgezeichnet werden kann, startet kein Dienst; so bekommt `RecordingService` immer mindestens einen Typ.

- [ ] **Step 9: Berechtigungen und Dienst im Manifest**

In `app/src/main/AndroidManifest.xml` ersetzen:

Alt:
```xml
    <uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
```
Neu:
```xml
    <uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE_LOCATION" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE_HEALTH" />
    <uses-permission android:name="android.permission.ACTIVITY_RECOGNITION" />
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
```

Alt:
```xml
        <service
            android:name="com.google.android.gms.metadata.ModuleDependencies"
```
Neu:
```xml
        <service
            android:name=".recording.RecordingService"
            android:exported="false"
            android:foregroundServiceType="location|health" />

        <service
            android:name="com.google.android.gms.metadata.ModuleDependencies"
```
Kein `ACCESS_BACKGROUND_LOCATION`, kein `WAKE_LOCK`, kein `HIGH_SAMPLING_RATE_SENSORS`: Der Dienst startet immer, während die App sichtbar ist, und hält das Handy nicht wach. `ACTIVITY_RECOGNITION` gibt es erst ab Android 10, der Eintrag schadet darunter nicht.

- [ ] **Step 10: Container – Zwischenspeicher, Dienst, Abmelden und Neustart**

`app/src/main/java/de/touchgrass/AppContainer.kt` komplett:
```kotlin
package de.touchgrass

import android.content.Context
import android.util.Log
import coil3.ImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import de.touchgrass.data.AuthInterceptor
import de.touchgrass.data.AuthSession
import de.touchgrass.data.AuthState
import de.touchgrass.data.DataStoreTimerStore
import de.touchgrass.data.DataStoreTokenStore
import de.touchgrass.data.PendingPhotos
import de.touchgrass.data.SportApi
import de.touchgrass.data.TimerStore
import de.touchgrass.data.TrackStore
import de.touchgrass.data.authDataStore
import de.touchgrass.data.createSportApi
import de.touchgrass.data.httpClient
import de.touchgrass.data.imageClient
import de.touchgrass.data.timerDataStore
import de.touchgrass.recording.AndroidRecorder
import de.touchgrass.recording.Recorder
import de.touchgrass.ui.photo.AndroidPhotoPreparer
import de.touchgrass.ui.photo.PhotoPreparer
import de.touchgrass.ui.photo.cameraDir
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class AppContainer(context: Context, baseUrl: String) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    // Nicht in filesDir: Fotos auf dem Handy sollen nicht in die Datensicherung von Android.
    private val photoDir = File(context.noBackupFilesDir, "photos")

    val session = AuthSession(DataStoreTokenStore(context.authDataStore), scope)

    val timerStore: TimerStore = DataStoreTimerStore(context.timerDataStore)

    val trackStore = TrackStore(File(context.noBackupFilesDir, "track.json"), onWriteError = { Log.w("TouchGrass", "track.json nicht geschrieben", it) })

    val recorder: Recorder = AndroidRecorder(context, trackStore)

    val photoPreparer: PhotoPreparer = AndroidPhotoPreparer(context, photoDir)

    val pendingPhotos = PendingPhotos(File(photoDir, "pending"))

    private val okHttpClient = httpClient(AuthInterceptor(session))

    val api: SportApi = createSportApi(baseUrl, okHttpClient)

    private val imageHttpClient = imageClient(okHttpClient)

    val imageLoader: ImageLoader = ImageLoader.Builder(context)
        .components { add(OkHttpNetworkFetcherFactory(callFactory = { imageHttpClient })) }
        .build()

    init {
        // Coil zeigt Bilder aus dem Zwischenspeicher ohne Anfrage an den Server, also ohne Login. Deshalb leert jedes Abmelden ihn
        // und löscht die Fotos auf dem Handy; abgemeldet gibt es kein Formular und keine Details, die sie noch brauchen.
        // Ebenso beendet es eine laufende Aufzeichnung und löscht ihren Zwischenspeicher mit den Standorten, der Timer bleibt.
        // Das läuft auch bei jedem Start ohne Anmeldung, ein Fehler dabei darf die App also nicht beenden.
        scope.launch {
            session.state.filter { it == AuthState.LoggedOut }.collect {
                recorder.stop()
                trackStore.clear()
                imageLoader.memoryCache?.clear()
                withContext(Dispatchers.IO) {
                    try {
                        imageLoader.diskCache?.clear()
                    } catch (e: Exception) {
                        Log.w("TouchGrass", "Bildzwischenspeicher nicht geleert", e)
                    }
                    photoDir.deleteRecursively()
                    cameraDir(context).deleteRecursively()
                }
            }
        }
    }

    // Android beendet den Dienst etwa nach einem Neustart des Handys oder bei Akku „Eingeschränkt“, beim nächsten Öffnen läuft er weiter.
    // Läuft er noch, zeichnet er einfach weiter.
    fun restartRecording() {
        scope.launch {
            if (session.state.first { it != AuthState.Loading } !is AuthState.LoggedIn) return@launch
            val timer = timerStore.state.first() ?: return@launch
            if (!timer.isPaused && trackStore.track.value != null) recorder.start(timer)
        }
    }
}
```
Neu sind nur `trackStore` (sein `onWriteError` schreibt einen Schreibfehler von `track.json` mit `Log.w` ins Log), `recorder`, die zwei Zeilen am Anfang des Abmelde-Collectors, die dritte Kommentarzeile dort, der Import `first` und `restartRecording`. Alle Wege zum Abmelden (von Hand, „Konto löschen“, 401) führen zu `AuthState.LoggedOut`. `stopService` für einen Dienst, der nicht läuft, ist ohne Wirkung, ebenso `trackStore.clear()` ohne Datei; deshalb schadet der Collector auch beim Start ohne Anmeldung nicht. Eintreffende Punkte nach dem Löschen verwirft `TrackStore.update`, weil es keine Aufzeichnung mehr gibt.

- [ ] **Step 11: `MainActivity` – Tipp auf die Benachrichtigung und Neustart beim Öffnen**

`app/src/main/java/de/touchgrass/MainActivity.kt` komplett:
```kotlin
package de.touchgrass

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import de.touchgrass.recording.EXTRA_OPEN_TIMER
import de.touchgrass.ui.TouchGrassRoot
import de.touchgrass.ui.theme.TouchGrassTheme

class MainActivity : ComponentActivity() {
    private var openTimer by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as TouchGrassApp).container
        // Nach einer Drehung oder einem Neustart des Prozesses kommt derselbe Intent noch einmal, dann nicht erneut zum Timer.
        if (savedInstanceState == null && intent.getBooleanExtra(EXTRA_OPEN_TIMER, false)) openTimer = true
        setContent {
            TouchGrassTheme {
                TouchGrassRoot(container, openTimer, onTimerOpened = { openTimer = false })
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_TIMER, false)) openTimer = true
    }

    override fun onResume() {
        super.onResume()
        (application as TouchGrassApp).container.restartRecording()
    }
}
```
`openTimer` merkt sich einen Tipp, der noch nicht zum Timer geführt hat. Nach dem Wechsel setzt die Navigation ihn über `onTimerOpened` zurück; so öffnet jeder Tipp den Timer genau einmal, auch wenn `TouchGrassNavigation` nach Abmelden und Anmelden in derselben Activity neu entsteht und ihr `LaunchedEffect` sonst mit dem alten Wert noch einmal liefe. `onResume` läuft nur, während die App sichtbar ist; so darf Android den Dienst mit Standort starten, ohne `ACCESS_BACKGROUND_LOCATION`.

- [ ] **Step 12: Tipp öffnet den Timer**

In `app/src/main/java/de/touchgrass/ui/TouchGrassRoot.kt` ersetzen:

Alt:
```kotlin
fun TouchGrassRoot(container: AppContainer) {
```
Neu:
```kotlin
fun TouchGrassRoot(container: AppContainer, openTimer: Boolean = false, onTimerOpened: () -> Unit = {}) {
```

Alt:
```kotlin
        is AuthState.LoggedIn -> TouchGrassNavigation(container)
```
Neu:
```kotlin
        is AuthState.LoggedIn -> TouchGrassNavigation(container, openTimer, onTimerOpened)
```

In `app/src/main/java/de/touchgrass/ui/Navigation.kt` (Anker aus Abschnitt 11 des Schnittstellenvertrags) ersetzen:

Alt:
```kotlin
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
```
Neu:
```kotlin
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
```

Alt:
```kotlin
fun TouchGrassNavigation(container: AppContainer) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
```
Neu:
```kotlin
fun TouchGrassNavigation(container: AppContainer, openTimer: Boolean = false, onTimerOpened: () -> Unit = {}) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    // Ein Tipp auf die Benachrichtigung wirkt wie ein Tipp auf „➕ Aktivität“ und nimmt dort alles über dem Timer vom Stapel.
    LaunchedEffect(openTimer) {
        if (openTimer) {
            navController.navigate(RecordGraph) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
            navController.popBackStack<TimerRoute>(inclusive = false)
            onTimerOpened()
        }
    }
```
`popBackStack<T>(inclusive, saveState = false)` gibt es in navigation-runtime 2.10.2. Steht der Timer schon oben, nimmt der Aufruf nichts vom Stapel. Ein offenes „Ohne Timer nachtragen“ verschwindet mit seinen Eingaben, das ist so entschieden. Die Coroutine von `LaunchedEffect` läuft erst nach dem Layout, in dem `NavHost` den Graphen setzt; `navController.graph` ist dann vorhanden, auch wenn die App über die Benachrichtigung neu öffnet. Danach meldet `onTimerOpened()` den Tipp als erledigt, `openTimer` steht wieder auf `false`, und `LaunchedEffect(false)` tut nichts, auch nicht, wenn `TouchGrassNavigation` nach Abmelden und Anmelden neu entsteht. Ein weiterer Tipp setzt `openTimer` wieder auf `true` und wirkt wie der erste.

- [ ] **Step 13: Build und Lint**

Run (Wurzelordner): `.\gradlew.bat --no-daemon -q assembleDebug :app:lintDebug`
Expected: keine Ausgabe. Die letzte Zeile von `app\build\reports\lint-results-debug.txt` lautet `0 errors, N warnings` mit N ab 24. Neue Warnungen sind erlaubt, etwa `InlinedApi` für `ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION`, `ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH`, `Manifest.permission.ACTIVITY_RECOGNITION` und `POST_NOTIFICATIONS` in `Recorder.kt` oder `UnusedAttribute` für `android:foregroundServiceType`, Fehler nicht. Meldet Lint `MissingPermission` in `RecordingService.kt`, steht die Prüfung in `startLocation` nicht mehr vor `requestLocationUpdates`.

- [ ] **Step 14: Gemergtes Manifest prüfen**

Run (PowerShell, Wurzelordner): `Select-String -Path app\build\intermediates\merged_manifests\debug\processDebugManifest\AndroidManifest.xml -Pattern 'FOREGROUND_SERVICE','ACTIVITY_RECOGNITION','POST_NOTIFICATIONS','RecordingService','foregroundServiceType'`
Expected: sieben Treffer: die Berechtigungen `android.permission.FOREGROUND_SERVICE`, `android.permission.FOREGROUND_SERVICE_LOCATION`, `android.permission.FOREGROUND_SERVICE_HEALTH`, `android.permission.ACTIVITY_RECOGNITION`, `android.permission.POST_NOTIFICATIONS`, dazu `android:name="de.touchgrass.recording.RecordingService"` und `android:foregroundServiceType="location|health"`.
Run (PowerShell, Wurzelordner): `Select-String -Path app\build\intermediates\merged_manifests\debug\processDebugManifest\AndroidManifest.xml -Pattern 'BACKGROUND_LOCATION','WAKE_LOCK','HIGH_SAMPLING_RATE_SENSORS'`
Expected: keine Ausgabe, auch keine Bibliothek bringt diese Berechtigungen mit.

- [ ] **Step 15: Alle App-Tests**

Run (Wurzelordner): `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest`
Expected: keine Ausgabe, 171 Tests grün (Summe der Attribute `tests` aller `app\build\test-results\testDebugUnitTest\TEST-*.xml`), in keiner Datei `failures` oder `errors` über 0.

- [ ] **Step 16: Prüfung von Hand (Team, kein Teil des automatischen Ablaufs)**

App am Emulator oder Handy starten (Android Studio ▶ Run), abmelden und wieder anmelden: alles wie bisher, kein Absturz. Dienst, Benachrichtigung, Neustart und Tipp prüft die Prüfung von Hand in Task 7, weil erst der Timer eine Aufzeichnung anlegt.

- [ ] **Step 17: Projekttagebuch**

In `docs/projektdoku/projekttagebuch.md` diesen Punkt als letzte Zeile ans Ende des Abschnitts des Arbeitstags (`## TT.MM.JJJJ – …`) setzen. Nennt die Überschrift dieses Abschnitts M9 noch nicht, `, M9 Strecke und Schritte` an sie anhängen. Gibt es für den Arbeitstag noch keinen Abschnitt, zuerst am Dateiende nach einer Leerzeile `## [Datum des Arbeitstags] – M9 Strecke und Schritte` anlegen (Datum als `TT.MM.JJJJ`) und den Punkt darunter setzen:
```markdown
- **M9 Strecke und Schritte, App – Hintergrunddienst:** Neuer Foreground Service `RecordingService` vom Typ `location|health`. Er liest den Standort alle 5 Sekunden über den `LocationManager` von Android und die Schritte über den Schrittzähler des Handys und schreibt beides in den Zwischenspeicher. Seine Benachrichtigung „TouchGrass zeichnet auf“ zeigt die Sportart und die laufende Zeit, ein Tipp darauf öffnet den Timer. Beendet Android den Dienst, startet die App ihn beim nächsten Öffnen neu, solange der Timer läuft. Abmelden beendet die Aufzeichnung und löscht ihren Zwischenspeicher, der Timer bleibt. Neu im Manifest sind die Berechtigungen für den Dienst, „Körperliche Aktivität“ und Benachrichtigungen, nicht aber Standort im Hintergrund. Noch startet nichts den Dienst, das kommt mit dem Timer. App 171 Tests.
```

- [ ] **Step 18: Commit**

Im Wurzelordner; vorher prüfen, dass `git status --short` nur Dateien dieser Aufgabe nennt (neue Ordner als `??`):
```bash
git add app/src/main/java/de/touchgrass/recording/Recorder.kt app/src/main/java/de/touchgrass/recording/RecordingNotification.kt app/src/main/java/de/touchgrass/recording/RecordingService.kt app/src/main/java/de/touchgrass/recording/AndroidRecorder.kt app/src/main/res/drawable/ic_recording.xml app/src/main/AndroidManifest.xml app/src/main/java/de/touchgrass/AppContainer.kt app/src/main/java/de/touchgrass/MainActivity.kt app/src/main/java/de/touchgrass/ui/TouchGrassRoot.kt app/src/main/java/de/touchgrass/ui/Navigation.kt app/src/test/java/de/touchgrass/testing/Fakes.kt app/src/test/java/de/touchgrass/recording/RecorderTest.kt docs/projektdoku/projekttagebuch.md
git commit -m "App: Hintergrunddienst für Strecke und Schritte mit Benachrichtigung" -m "Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
```

---

### Task 7: App – Timer mit Aufzeichnung, Berechtigungen und Hinweisen

**Files:**
- Create: `app/src/main/java/de/touchgrass/ui/record/RecordingFormat.kt`
- Modify: `app/src/main/java/de/touchgrass/ui/record/TimerViewModel.kt`, `app/src/main/java/de/touchgrass/ui/record/TimerScreen.kt`
- Modify: `app/src/main/java/de/touchgrass/ui/Navigation.kt`
- Modify: `app/src/test/java/de/touchgrass/testing/Fakes.kt`
- Test: `app/src/test/java/de/touchgrass/ui/record/TimerViewModelTest.kt` (komplett), `app/src/test/java/de/touchgrass/ui/record/RecordingFormatTest.kt` (neu)
- Modify: `docs/projektdoku/projekttagebuch.md`

**Tests:** `TimerViewModelTest` +6 (5 → 11, die fünf bestehenden Aufrufe angepasst), `RecordingFormatTest` +2 (neu). App 171 → 179.

**Interfaces:**
- Consumes:
  - aus Task 6: `Recorder`, `RecordingAccess`, `RecordingParts`, `fun recordingParts(track: Track, access: RecordingAccess): RecordingParts`, `fun recordingPermissions(sport: SportDto?, stepCounter: Boolean, sdkInt: Int): List<String>`, `container.trackStore`, `container.recorder`, Test `recordingSports`.
  - aus Task 5: `Track` (`sportLabel`, `tracksRoute`, `countsSteps`, `steps`, `paused`, `lastStepCounter`, `resume()`, `pause()`, `withLocation(…)`, `withStepCounter(…)`, `route()`, `distanceM()`), `TrackStore` (`track: StateFlow<Track?>`, `start(track)`, `update(change)`, `clear()`).
  - aus Task 4: `SportDto.tracksRoute`, `SportDto.countsSteps`, `fun formatKm(meters: Int, decimals: Int): String`, `fun stepsLabel(steps: Int): String` (Paket `de.touchgrass.ui.activities`).
  - vorhanden: `fun SportDto.label(): String` („🏃 Joggen“), `TimerState`, `TimerStore`, `rememberNow`, `formatElapsed`.
- Produces:
  - `data class TimerUiState(…, val track: Track? = null, val access: RecordingAccess = RecordingAccess())` mit `val recordingLabel: String?`, `val parts: RecordingParts?`, `val hints: List<String>`
  - `class TimerViewModel(api: SportApi, timerStore: TimerStore, tracks: TrackStore, recorder: Recorder, clock: Clock = Clock.systemDefaultZone())` mit `fun permissionsForStart(sdkInt: Int): List<String>` und `fun refreshAccess()`; `start()`, `pause()`, `resume()` und `stop()` steuern Zwischenspeicher und Dienst. `stop()` beendet den Dienst und pausiert die Aufzeichnung, bevor das Formular aufgeht (darauf baut Task 8).
  - in `ui/record/RecordingFormat.kt`: `const val NO_FINE_LOCATION`, `NO_STEP_COUNTER`, `NO_ACTIVITY_RECOGNITION`, `NO_NOTIFICATIONS`, `fun SportDto.recordingLabel(): String?`, `fun recordingHints(track: Track, access: RecordingAccess): List<String>`
  - Test: `class FakeRecorder(var granted: RecordingAccess = …) : Recorder` mit `started: MutableList<TimerState>` und `stops: Int`

- [ ] **Step 1: Tests schreiben**

In `app/src/test/java/de/touchgrass/testing/Fakes.kt` (Anker aus Abschnitt 11 des Schnittstellenvertrags) ersetzen:

Alt:
```kotlin
import de.touchgrass.ui.photo.PhotoPreparer
```
Neu:
```kotlin
import de.touchgrass.recording.Recorder
import de.touchgrass.recording.RecordingAccess
import de.touchgrass.ui.photo.PhotoPreparer
```

Alt:
```kotlin
    override suspend fun prepare(source: String): File = block(source)
}
```
Neu:
```kotlin
    override suspend fun prepare(source: String): File = block(source)
}

class FakeRecorder(
    var granted: RecordingAccess = RecordingAccess(fineLocation = true, activityRecognition = true, notifications = true, stepCounter = true),
) : Recorder {
    val started = mutableListOf<TimerState>()
    var stops = 0
    override fun access(): RecordingAccess = granted
    override fun start(timer: TimerState) { started += timer }
    override fun stop() { stops++ }
}
```

`app/src/test/java/de/touchgrass/ui/record/TimerViewModelTest.kt` komplett. Die fünf bestehenden Tests ändern sich nur im Aufruf: `, clock)` wird `, tracks, recorder, clock)` (Abschnitt 11 des Schnittstellenvertrags, genau fünf Stellen). Sie nutzen weiter `testSports`, deren Sportarten nichts aufzeichnen; die sechs neuen Tests nehmen `recordingSports`.
```kotlin
package de.touchgrass.ui.record

import de.touchgrass.data.TimerState
import de.touchgrass.data.Track
import de.touchgrass.data.TrackStore
import de.touchgrass.data.dto.SportDto
import de.touchgrass.recording.RecordingAccess
import de.touchgrass.recording.RecordingParts
import de.touchgrass.testing.FakeRecorder
import de.touchgrass.testing.FakeSportApi
import de.touchgrass.testing.FakeTimerStore
import de.touchgrass.testing.MainDispatcherRule
import de.touchgrass.testing.recordingSports
import de.touchgrass.testing.testSports
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

class TimerViewModelTest {
    @get:Rule
    val mainRule = MainDispatcherRule()

    @get:Rule
    val folder = TemporaryFolder()

    private val now = Instant.parse("2026-10-05T08:15:30Z")
    private val clock = Clock.fixed(now, ZoneId.of("Europe/Berlin"))

    private val api = object : FakeSportApi() {
        override suspend fun sports(): List<SportDto> = testSports
    }

    private val recordingApi = object : FakeSportApi() {
        override suspend fun sports(): List<SportDto> = recordingSports
    }

    private val tracks by lazy { TrackStore(File(folder.root, "track.json")) }

    private val recorder = FakeRecorder()

    @Test
    fun `Start ohne Sportart zeigt einen Hinweis`() {
        val store = FakeTimerStore()
        val viewModel = TimerViewModel(api, store, tracks, recorder, clock)

        viewModel.start()

        assertEquals("Bitte eine Sportart wählen.", viewModel.state.value.error)
        assertNull(store.current.value)
    }

    @Test
    fun `Start und Pause landen im TimerStore`() {
        val store = FakeTimerStore()
        val viewModel = TimerViewModel(api, store, tracks, recorder, clock)

        viewModel.onSportChange("RUNNING")
        viewModel.start()
        assertEquals(TimerState("RUNNING", now), store.current.value)
        assertEquals(TimerState("RUNNING", now), viewModel.state.value.timer)

        viewModel.pause()
        assertEquals(now, store.current.value?.pausedSince)

        viewModel.resume()
        assertEquals(false, store.current.value?.isPaused)
    }

    @Test
    fun `gespeicherter Timer erscheint nach einem Neustart`() {
        val running = TimerState("CYCLING", now.minus(Duration.ofMinutes(10)))

        val viewModel = TimerViewModel(api, FakeTimerStore(running), tracks, recorder, clock)

        assertEquals(running, viewModel.state.value.timer)
        assertEquals("CYCLING", viewModel.state.value.sportCode)
        assertEquals(testSports, viewModel.state.value.sports)
    }

    @Test
    fun `Stopp pausiert den Timer und öffnet das Formular`() {
        val store = FakeTimerStore(TimerState("RUNNING", now.minus(Duration.ofMinutes(10))))
        val viewModel = TimerViewModel(api, store, tracks, recorder, clock)

        viewModel.stop()

        assertEquals(now, store.current.value?.pausedSince)
        assertTrue(viewModel.state.value.openForm)
        viewModel.onFormOpened()
        assertFalse(viewModel.state.value.openForm)
    }

    @Test
    fun `Sportarten lassen sich nach einem Fehler erneut laden`() {
        var calls = 0
        val failingOnce = object : FakeSportApi() {
            override suspend fun sports(): List<SportDto> = if (calls++ == 0) throw IOException("offline") else testSports
        }
        val viewModel = TimerViewModel(failingOnce, FakeTimerStore(), tracks, recorder, clock)
        assertEquals("Server nicht erreichbar", viewModel.state.value.sportsError)

        viewModel.loadSports()

        assertEquals(testSports, viewModel.state.value.sports)
        assertNull(viewModel.state.value.sportsError)
    }

    @Test
    fun `Start mit Strecke und Schritten legt den Zwischenspeicher an und startet den Dienst`() {
        val viewModel = TimerViewModel(recordingApi, FakeTimerStore(), tracks, recorder, clock)

        viewModel.onSportChange("RUNNING")
        val preview = viewModel.state.value.recordingLabel
        viewModel.start()

        val state = viewModel.state.value
        assertEquals("📍 Strecke und 👟 Schritte werden aufgezeichnet", preview)
        assertNull(state.recordingLabel)
        assertEquals(Track("🏃 Joggen", tracksRoute = true, countsSteps = true), tracks.track.value)
        assertEquals(Track("🏃 Joggen", tracksRoute = true, countsSteps = true), state.track)
        assertEquals(listOf(TimerState("RUNNING", now)), recorder.started)
        assertEquals(RecordingParts(route = true, steps = true), state.parts)
        assertEquals(emptyList<String>(), state.hints)
    }

    @Test
    fun `Sportart ohne Aufzeichnung startet keinen Dienst und löscht einen alten Zwischenspeicher`() {
        tracks.start(Track("🏃 Joggen", tracksRoute = true, countsSteps = true))
        val viewModel = TimerViewModel(recordingApi, FakeTimerStore(), tracks, recorder, clock)

        viewModel.onSportChange("YOGA")
        val preview = viewModel.state.value.recordingLabel
        val permissions = viewModel.permissionsForStart(33)
        viewModel.start()

        val state = viewModel.state.value
        assertNull(preview)
        assertEquals(emptyList<String>(), permissions)
        assertEquals(TimerState("YOGA", now), state.timer)
        assertNull(tracks.track.value)
        assertFalse(File(folder.root, "track.json").exists())
        assertEquals(emptyList<TimerState>(), recorder.started)
        assertNull(state.parts)
        assertEquals(emptyList<String>(), state.hints)
    }

    @Test
    fun `fehlender genauer Standort und fehlender Schrittzähler erscheinen als Hinweise`() {
        recorder.granted = RecordingAccess(notifications = true)
        val viewModel = TimerViewModel(recordingApi, FakeTimerStore(), tracks, recorder, clock)

        viewModel.onSportChange("RUNNING")
        val permissions = viewModel.permissionsForStart(33)
        viewModel.start()

        val state = viewModel.state.value
        assertEquals(
            listOf("android.permission.ACCESS_FINE_LOCATION", "android.permission.ACCESS_COARSE_LOCATION", "android.permission.POST_NOTIFICATIONS"),
            permissions,
        )
        assertEquals(TimerState("RUNNING", now), state.timer)
        assertEquals(RecordingParts(route = false, steps = false), state.parts)
        assertEquals(listOf(NO_FINE_LOCATION, NO_STEP_COUNTER), state.hints)

        recorder.granted = recorder.granted.copy(fineLocation = true)
        viewModel.refreshAccess()
        assertEquals(RecordingParts(route = true, steps = false), viewModel.state.value.parts)
        assertEquals(listOf(NO_STEP_COUNTER), viewModel.state.value.hints)
    }

    @Test
    fun `Pause beendet den Dienst und vergisst den Zählerstand, Weiter startet ihn neu`() {
        val store = FakeTimerStore()
        val viewModel = TimerViewModel(recordingApi, store, tracks, recorder, clock)
        viewModel.onSportChange("RUNNING")
        viewModel.start()
        tracks.update { it.resume().withStepCounter(1000f).withStepCounter(1100f) }

        viewModel.pause()
        val paused = tracks.track.value
        recorder.granted = RecordingAccess(fineLocation = true, notifications = true)
        viewModel.resume()

        val state = viewModel.state.value
        assertEquals(1, recorder.stops)
        assertEquals(true, paused?.paused)
        assertNull(paused?.lastStepCounter)
        assertEquals(100, paused?.steps)
        assertEquals(false, store.current.value?.isPaused)
        assertEquals(listOf(TimerState("RUNNING", now), TimerState("RUNNING", now)), recorder.started)
        assertEquals(RecordingParts(route = true, steps = false), state.parts)
        assertEquals(listOf(NO_STEP_COUNTER), state.hints)
    }

    @Test
    fun `Stopp beendet den Dienst`() {
        val store = FakeTimerStore()
        val viewModel = TimerViewModel(recordingApi, store, tracks, recorder, clock)
        viewModel.onSportChange("CYCLING")
        viewModel.start()
        tracks.update { it.resume().withLocation(48.0, 11.0, 5f).withLocation(48.1, 11.0, 5f) }

        viewModel.stop()

        assertEquals(1, recorder.stops)
        assertEquals(true, tracks.track.value?.paused)
        assertEquals(listOf(listOf(listOf(48.0, 11.0), listOf(48.1, 11.0))), tracks.track.value?.route())
        assertTrue(File(folder.root, "track.json").exists())
        assertEquals(now, store.current.value?.pausedSince)
        assertTrue(viewModel.state.value.openForm)
    }

    @Test
    fun `Distanz und Schritte kommen live aus dem Zwischenspeicher`() {
        val viewModel = TimerViewModel(recordingApi, FakeTimerStore(), tracks, recorder, clock)
        viewModel.onSportChange("RUNNING")
        viewModel.start()

        tracks.update { it.resume().withLocation(48.0, 11.0, 5f).withLocation(48.1, 11.0, 5f).withStepCounter(1000f).withStepCounter(4120f) }

        val state = viewModel.state.value
        assertEquals(11119, state.track?.distanceM())
        assertEquals(3120, state.track?.steps)
        assertEquals(RecordingParts(route = true, steps = true), state.parts)
    }
}
```
`FakeRecorder` startet keinen Dienst, deshalb ruft hier niemand `Track::resume` auf; die Tests spielen mit `tracks.update { it.resume()… }` nach, was `RecordingService` tut. Bei fester Uhr sind gestarteter und fortgesetzter Timer gleich (`TimerState("RUNNING", now)`), `recorder.started` zählt also die beiden Starts. Der vierte neue Test zeigt zugleich, dass „Weiter“ die Berechtigungen neu prüft. Der dritte neue Test zeigt außerdem, dass `refreshAccess()` die Berechtigungen neu liest.

`app/src/test/java/de/touchgrass/ui/record/RecordingFormatTest.kt` (neu):
```kotlin
package de.touchgrass.ui.record

import de.touchgrass.data.Track
import de.touchgrass.data.dto.SportDto
import de.touchgrass.recording.RecordingAccess
import de.touchgrass.testing.recordingSports
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RecordingFormatTest {
    @Test
    fun `vor dem Start steht, was die Sportart aufzeichnet`() {
        val (cycling, running, yoga) = recordingSports

        assertEquals("📍 Strecke und 👟 Schritte werden aufgezeichnet", running.recordingLabel())
        assertEquals("📍 Strecke wird aufgezeichnet", cycling.recordingLabel())
        assertEquals("👟 Schritte werden aufgezeichnet", SportDto("STEPS", "Nur Schritte", "👣", 3.0, countsSteps = true).recordingLabel())
        assertNull(yoga.recordingLabel())
    }

    @Test
    fun `Hinweise nennen, was fehlt`() {
        val running = Track("🏃 Joggen", tracksRoute = true, countsSteps = true)
        val cycling = Track("🚴 Radfahren", tracksRoute = true, countsSteps = false)
        val all = RecordingAccess(fineLocation = true, activityRecognition = true, notifications = true, stepCounter = true)

        assertEquals(emptyList<String>(), recordingHints(running, all))
        assertEquals(
            listOf("Ohne genauen Standort keine Strecke.", "Dieses Handy hat keinen Schrittzähler."),
            recordingHints(running, all.copy(fineLocation = false, stepCounter = false)),
        )
        assertEquals(listOf("Ohne „Körperliche Aktivität“ keine Schritte."), recordingHints(running, all.copy(activityRecognition = false)))
        assertEquals(
            listOf("Ohne „Körperliche Aktivität“ keine Schritte.", "Ohne Benachrichtigungen siehst du die Aufzeichnung nicht in der Statusleiste."),
            recordingHints(running, all.copy(activityRecognition = false, notifications = false)),
        )
        assertEquals(
            listOf(NO_FINE_LOCATION, NO_ACTIVITY_RECOGNITION),
            recordingHints(running, all.copy(fineLocation = false, activityRecognition = false, notifications = false)),
        )
        assertEquals(emptyList<String>(), recordingHints(cycling, all.copy(activityRecognition = false, stepCounter = false)))
        assertEquals(listOf(NO_FINE_LOCATION), recordingHints(cycling, RecordingAccess()))
    }
}
```
Der zweite Test prüft jeden Hinweis wörtlich, die Reihenfolge, „Körperliche Aktivität“ nur mit Schrittzähler und keinen Benachrichtigungs-Hinweis, solange gar nichts aufgezeichnet wird (fünfte Prüfung). Für Radfahren fehlen Schritte nie.

- [ ] **Step 2: Tests ausführen, sie müssen scheitern**

Run (Wurzelordner): `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest --tests 'de.touchgrass.ui.record.TimerViewModelTest' --tests 'de.touchgrass.ui.record.RecordingFormatTest'`
Expected: BUILD FAILED mit Kompilierfehlern in `TimerViewModelTest.kt` und `RecordingFormatTest.kt`: Der Konstruktor von `TimerViewModel` kennt `tracks` und `recorder` nicht; `recordingLabel`, `parts`, `hints`, `track`, `permissionsForStart`, `refreshAccess`, `recordingLabel()`, `recordingHints` und die Konstanten `NO_FINE_LOCATION`, `NO_STEP_COUNTER`, `NO_ACTIVITY_RECOGNITION` sind unbekannt.

- [ ] **Step 3: Texte vor dem Start und Hinweise**

`app/src/main/java/de/touchgrass/ui/record/RecordingFormat.kt`:
```kotlin
package de.touchgrass.ui.record

import de.touchgrass.data.Track
import de.touchgrass.data.dto.SportDto
import de.touchgrass.recording.RecordingAccess
import de.touchgrass.recording.recordingParts

const val NO_FINE_LOCATION = "Ohne genauen Standort keine Strecke."
const val NO_STEP_COUNTER = "Dieses Handy hat keinen Schrittzähler."
const val NO_ACTIVITY_RECOGNITION = "Ohne „Körperliche Aktivität“ keine Schritte."
const val NO_NOTIFICATIONS = "Ohne Benachrichtigungen siehst du die Aufzeichnung nicht in der Statusleiste."

fun SportDto.recordingLabel(): String? = when {
    tracksRoute && countsSteps -> "📍 Strecke und 👟 Schritte werden aufgezeichnet"
    tracksRoute -> "📍 Strecke wird aufgezeichnet"
    countsSteps -> "👟 Schritte werden aufgezeichnet"
    else -> null
}

fun recordingHints(track: Track, access: RecordingAccess): List<String> = buildList {
    if (track.tracksRoute && !access.fineLocation) add(NO_FINE_LOCATION)
    if (track.countsSteps && !access.stepCounter) add(NO_STEP_COUNTER)
    if (track.countsSteps && access.stepCounter && !access.activityRecognition) add(NO_ACTIVITY_RECOGNITION)
    if (recordingParts(track, access).any && !access.notifications) add(NO_NOTIFICATIONS)
}
```

- [ ] **Step 4: Timer steuert Zwischenspeicher und Dienst**

`app/src/main/java/de/touchgrass/ui/record/TimerViewModel.kt` komplett:
```kotlin
package de.touchgrass.ui.record

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.touchgrass.data.ApiException
import de.touchgrass.data.SportApi
import de.touchgrass.data.TimerState
import de.touchgrass.data.TimerStore
import de.touchgrass.data.Track
import de.touchgrass.data.TrackStore
import de.touchgrass.data.apiCall
import de.touchgrass.data.dto.SportDto
import de.touchgrass.recording.Recorder
import de.touchgrass.recording.RecordingAccess
import de.touchgrass.recording.RecordingParts
import de.touchgrass.recording.recordingParts
import de.touchgrass.recording.recordingPermissions
import de.touchgrass.ui.activities.label
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock

data class TimerUiState(
    val sports: List<SportDto> = emptyList(),
    val sportsError: String? = null,
    val sportCode: String? = null,
    val timer: TimerState? = null,
    val error: String? = null,
    val openForm: Boolean = false,
    val track: Track? = null,
    val access: RecordingAccess = RecordingAccess(),
) {
    val recordingLabel: String? get() = if (timer != null) null else sports.firstOrNull { it.code == sportCode }?.recordingLabel()
    val parts: RecordingParts? get() = track?.let { recordingParts(it, access) }
    val hints: List<String> get() = track?.let { recordingHints(it, access) }.orEmpty()
}

class TimerViewModel(
    private val api: SportApi,
    private val timerStore: TimerStore,
    private val tracks: TrackStore,
    private val recorder: Recorder,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {
    private val _state = MutableStateFlow(TimerUiState(access = recorder.access()))
    val state: StateFlow<TimerUiState> = _state.asStateFlow()

    init {
        loadSports()
        viewModelScope.launch {
            timerStore.state.collect { timer ->
                _state.update { it.copy(timer = timer, sportCode = timer?.sportCode ?: it.sportCode) }
            }
        }
        viewModelScope.launch {
            tracks.track.collect { track -> _state.update { it.copy(track = track) } }
        }
    }

    fun loadSports() {
        viewModelScope.launch {
            try {
                val sports = apiCall { api.sports() }
                _state.update { it.copy(sports = sports, sportsError = null) }
            } catch (e: ApiException) {
                _state.update { it.copy(sportsError = e.message) }
            }
        }
    }

    fun onSportChange(code: String) = _state.update { it.copy(sportCode = code, error = null) }

    fun permissionsForStart(sdkInt: Int): List<String> {
        val current = _state.value
        return recordingPermissions(current.sports.firstOrNull { it.code == current.sportCode }, recorder.access().stepCounter, sdkInt)
    }

    fun refreshAccess() = _state.update { it.copy(access = recorder.access()) }

    fun start() {
        val current = _state.value
        val sportCode = current.sportCode ?: return _state.update { it.copy(error = "Bitte eine Sportart wählen.") }
        val recordingSport = current.sports.firstOrNull { it.code == sportCode }?.takeIf { it.tracksRoute || it.countsSteps }
        _state.update { it.copy(access = recorder.access()) }
        if (recordingSport != null) {
            tracks.start(Track(sportLabel = recordingSport.label(), tracksRoute = recordingSport.tracksRoute, countsSteps = recordingSport.countsSteps))
        } else {
            tracks.clear()
        }
        val timer = TimerState(sportCode, clock.instant())
        viewModelScope.launch {
            timerStore.save(timer)
            if (recordingSport != null) recorder.start(timer)
        }
    }

    fun pause() {
        val timer = _state.value.timer ?: return
        recorder.stop()
        tracks.update(Track::pause)
        save(timer.pause(clock.instant()))
    }

    fun resume() {
        val timer = _state.value.timer?.resume(clock.instant()) ?: return
        _state.update { it.copy(access = recorder.access()) }
        viewModelScope.launch {
            timerStore.save(timer)
            if (tracks.track.value != null) recorder.start(timer)
        }
    }

    fun stop() {
        val timer = _state.value.timer ?: return
        recorder.stop()
        tracks.update(Track::pause)
        viewModelScope.launch {
            timerStore.save(timer.pause(clock.instant()))
            _state.update { it.copy(openForm = true) }
        }
    }

    fun onFormOpened() = _state.update { it.copy(openForm = false) }

    private fun save(timer: TimerState) {
        viewModelScope.launch { timerStore.save(timer) }
    }
}
```
Was eine Sportart aufzeichnet, steht in `state.sports` (aus `GET /api/sports`). Zeichnet sie nichts auf, löscht `start()` einen alten Zwischenspeicher, falls noch einer liegt. Die Berechtigungen liest das ViewModel beim Anlegen (Startwert von `_state`), bei jeder Rückkehr in den Timer (`refreshAccess()`, das `TimerScreen` bei `ON_RESUME` aufruft), beim Start und bei „Weiter“. Das ViewModel übersteht Reiterwechsel und Hintergrund, und Android beendet die App beim Erteilen einer Berechtigung nicht. Den Dienst startet dann `MainActivity.onResume` über `restartRecording()` mit dem neuen Teil: `AndroidRecorder.start` rechnet mit frischem `access()`. Läuft der Dienst schon, ruft Android nur `onStartCommand` auf, nicht `onCreate`; es meldet die neue Quelle an, und es beginnt kein neuer Abschnitt (Task 6). Ob der Dienst wirklich läuft, entscheidet `AndroidRecorder` mit `recordingParts`; der Timer startet in jedem Fall. „Pause“ und „Stopp“ beenden zuerst den Dienst und setzen dann `paused` im Zwischenspeicher, damit danach eintreffende Punkte und Schritte verworfen werden. Den neuen Abschnitt bei „Weiter“ legt `RecordingService.onCreate` an (Task 6), nicht das ViewModel: Startet kein Dienst, bleibt die Aufzeichnung pausiert und die Werte stehen still.

- [ ] **Step 5: Navigation**

In `app/src/main/java/de/touchgrass/ui/Navigation.kt` (Anker aus Abschnitt 11 des Schnittstellenvertrags) ersetzen:

Alt:
```kotlin
                        viewModel = viewModel { TimerViewModel(container.api, container.timerStore) },
```
Neu:
```kotlin
                        viewModel = viewModel { TimerViewModel(container.api, container.timerStore, container.trackStore, container.recorder) },
```

- [ ] **Step 6: Tests ausführen**

Run (Wurzelordner): `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest --tests 'de.touchgrass.ui.record.TimerViewModelTest' --tests 'de.touchgrass.ui.record.RecordingFormatTest'`
Expected: keine Ausgabe, 13 Tests grün: `TEST-de.touchgrass.ui.record.TimerViewModelTest.xml` meldet `tests="11" skipped="0" failures="0" errors="0"`, `TEST-de.touchgrass.ui.record.RecordingFormatTest.xml` meldet `tests="2" skipped="0" failures="0" errors="0"`.

- [ ] **Step 7: Timer zeigt Vorschau, Live-Werte und Hinweise und fragt nach Berechtigungen**

`app/src/main/java/de/touchgrass/ui/record/TimerScreen.kt` komplett:
```kotlin
package de.touchgrass.ui.record

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.touchgrass.ui.activities.formatKm
import de.touchgrass.ui.activities.stepsLabel
import de.touchgrass.ui.components.SportPicker
import java.time.Duration

@Composable
fun TimerScreen(viewModel: TimerViewModel, onOpenForm: () -> Unit, onRecordManually: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val timer = state.timer
    val now = rememberNow(ticking = timer?.isPaused == false)
    // Das Ergebnis der Anfrage zählt nicht: start() prüft selbst, was erlaubt ist, und der Timer startet in jedem Fall.
    val requestPermissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { viewModel.start() }
    // Zurück aus den Einstellungen: Hinweise und Live-Werte passen sofort, den Dienst startet MainActivity.onResume mit den neuen Berechtigungen.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshAccess() }
    LaunchedEffect(state.openForm) {
        if (state.openForm) {
            viewModel.onFormOpened()
            onOpenForm()
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Aktivität", style = MaterialTheme.typography.headlineMedium)
        state.sportsError?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
            TextButton(onClick = viewModel::loadSports) { Text("Erneut versuchen") }
        }
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        SportPicker(
            sports = state.sports,
            selectedCode = state.sportCode,
            onSelect = { code -> if (code != null) viewModel.onSportChange(code) },
            enabled = timer == null,
        )
        state.recordingLabel?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }

        Text(formatElapsed(timer?.elapsed(now) ?: Duration.ZERO), style = MaterialTheme.typography.displayLarge)
        val track = state.track
        val parts = state.parts
        if (timer != null && track != null && parts != null) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (parts.route) {
                    val distance = remember(track) { track.distanceM() }
                    Text("📍 ${formatKm(distance, 2)}", style = MaterialTheme.typography.titleLarge)
                }
                if (parts.steps) Text("👟 ${stepsLabel(track.steps ?: 0)}", style = MaterialTheme.typography.titleLarge)
                state.hints.forEach { Text(it, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center) }
            }
        }

        if (timer == null) {
            Button(onClick = {
                val permissions = viewModel.permissionsForStart(Build.VERSION.SDK_INT)
                if (permissions.isEmpty()) viewModel.start() else requestPermissions.launch(permissions.toTypedArray())
            }) { Text("▶ Start") }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (timer.isPaused) {
                    Button(onClick = viewModel::resume) { Text("▶ Weiter") }
                } else {
                    OutlinedButton(onClick = viewModel::pause) { Text("⏸ Pause") }
                }
                Button(onClick = viewModel::stop) { Text("⏹ Stopp") }
            }
        }

        TextButton(onClick = onRecordManually) { Text("Ohne Timer nachtragen") }
    }
}
```
Neu sind der Launcher, `LifecycleEventEffect` mit `refreshAccess()`, die Zeile unter der Sportart, der Block unter der Zeit und der Klick auf „▶ Start“. Der Launcher steht oben im Screen, damit das Ergebnis auch nach einer Drehung ankommt. `LifecycleEventEffect` hängt am Lifecycle des Eintrags von `TimerRoute` und ruft `refreshAccess()` bei jedem `ON_RESUME`, auch gleich beim Öffnen des Timers; nur `ON_DESTROY` lässt die Funktion nicht zu. Sind schon alle Berechtigungen erteilt oder dauerhaft abgelehnt, antwortet Android sofort ohne Dialog. Die Distanz rechnet der Screen nur neu, wenn sich der Zwischenspeicher ändert (`remember(track)`), nicht bei jedem Schlag der Uhr. Vor dem ersten Punkt steht „📍 0,00 km“, vor dem ersten Wert des Schrittzählers „👟 0 Schritte“. In der Pause stehen die Werte still, weil der Dienst nichts mehr schreibt. Fehlt ein Teil, den die Sportart aufzeichnet, steht dafür immer ein Hinweis da; der Block ist also nie leer.

- [ ] **Step 8: Build und Lint**

Run (Wurzelordner): `.\gradlew.bat --no-daemon -q assembleDebug :app:lintDebug`
Expected: keine Ausgabe. Die letzte Zeile von `app\build\reports\lint-results-debug.txt` lautet `0 errors, N warnings` mit N mindestens so groß wie nach Task 6.

- [ ] **Step 9: Alle App-Tests**

Run (Wurzelordner): `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest`
Expected: keine Ausgabe, 179 Tests grün, in keiner `TEST-*.xml` `failures` oder `errors` über 0.

- [ ] **Step 10: Prüfung von Hand (Team, kein Teil des automatischen Ablaufs)**

Was Dienst, Sensoren, Berechtigungen und Benachrichtigung tun, zeigt nur ein Gerät. Task 11 übernimmt die Punkte in Abschnitt „9. Strecke und Schritte“ der Testcheckliste; der Commit wartet nicht auf diese Prüfung.

Voraussetzung: Emulator mit Android 14 oder neuer (Standard-Image, ohne Schrittzähler), die neue App und das Backend mit V9 bei Render. Wie alle Schritte „Prüfung von Hand“ führt diesen bei der Umsetzung niemand aus, auch nicht mit einem lokalen Backend (Ausführungshinweise): Die Punkte sind die Vorlage für die Testcheckliste aus Task 11, geprüft wird nach der Auslieferung (Backend zuerst).
- ➕ Aktivität: „🏃 Joggen“ zeigt darunter „📍 Strecke und 👟 Schritte werden aufgezeichnet“, „🚴 Radfahren“ „📍 Strecke wird aufgezeichnet“, „🧘 Yoga“ keine Zeile.
- „🧘 Yoga“, „▶ Start“: keine Frage nach Berechtigungen, keine Benachrichtigung, der Timer läuft. „⏹ Stopp“, im Formular „Verwerfen“ bestätigen.
- „🏃 Joggen“, „▶ Start“: Android fragt nach dem Standort („Genau“, „Bei Nutzung der App“) und nach Benachrichtigungen („Zulassen“), nicht nach „Körperliche Aktivität“. Unter der Zeit stehen „📍 0,00 km“ und „Dieses Handy hat keinen Schrittzähler.“, in der Statusleiste „TouchGrass zeichnet auf“ mit „🏃 Joggen“ und der laufenden Zeit, die zur Zeit im Timer passt.
- ⋮ (Extended Controls) → Location → Routes: eine Route von etwa 1 km anlegen und abspielen. „📍 …“ wächst alle paar Sekunden.
- Home, Bildschirm eine Minute aus, wieder an, App öffnen: Die Distanz ist in der Zwischenzeit gewachsen.
- Zur „🗺️ Karte“ wechseln, die Benachrichtigung antippen: Der Timer erscheint. Ebenso aus einem offenen „Ohne Timer nachtragen“ heraus, das danach geschlossen ist.
- „⏸ Pause“: Die Benachrichtigung verschwindet, die Distanz steht still, obwohl die Route weiterläuft. „▶ Weiter“: Die Benachrichtigung ist wieder da, die Distanz wächst weiter.
- `& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" shell am force-stop de.touchgrass` (so, als hätte Android den Dienst beendet): Die Benachrichtigung verschwindet. App öffnen: Der Timer läuft, die Benachrichtigung ist wieder da, die Distanz wächst weiter.
- Benachrichtigungen für TouchGrass in den Einstellungen ausschalten, App öffnen: „Ohne Benachrichtigungen siehst du die Aufzeichnung nicht in der Statusleiste.“, die Distanz wächst trotzdem. Benachrichtigungen wieder einschalten.
- Profil → Einstellungen → „Abmelden“: Die Benachrichtigung verschwindet, `& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" shell run-as de.touchgrass ls no_backup` nennt kein `track.json`. Wieder anmelden: Die Karte erscheint, nicht der Timer (die Benachrichtigung wurde vorher angetippt). ➕ Aktivität: Der Timer läuft weiter, ohne Zeile „📍 …“. „⏹ Stopp“, „Verwerfen“.
- Standort für TouchGrass auf ungefähr stellen (Einstellungen → Apps → TouchGrass → Berechtigungen → Standort, „Genauen Standort verwenden“ aus), „🚴 Radfahren“, „▶ Start“, die Frage nach dem genauen Standort ablehnen: Der Timer läuft, „Ohne genauen Standort keine Strecke.“, keine Benachrichtigung. Danach wieder auf genau stellen und den Timer verwerfen.
- Am Handy mit Schrittzähler zusätzlich: Beim Start von „🏃 Joggen“ fragt Android nach „Körperliche Aktivität“. Unter der Zeit steht „👟 0 Schritte“, nach etwa 20 Schritten „👟 20 Schritte“ (der Zähler meldet sich mit bis zu 10 Sekunden Verzögerung). Danach „⏹ Stopp“, „Verwerfen“, in den Einstellungen „Körperliche Aktivität“ auf „Nicht zulassen“, „🏃 Joggen“, „▶ Start“, die Frage ablehnen → „Ohne „Körperliche Aktivität“ keine Schritte.“. In den Einstellungen erlauben und zurück zu TouchGrass → der Hinweis ist sofort weg, „👟 0 Schritte“ steht da und zählt.

- [ ] **Step 11: Projekttagebuch**

In `docs/projektdoku/projekttagebuch.md` diesen Punkt als letzte Zeile ans Ende des Abschnitts des Arbeitstags (`## TT.MM.JJJJ – …`) setzen. Nennt die Überschrift dieses Abschnitts M9 noch nicht, `, M9 Strecke und Schritte` an sie anhängen. Gibt es für den Arbeitstag noch keinen Abschnitt, zuerst am Dateiende nach einer Leerzeile `## [Datum des Arbeitstags] – M9 Strecke und Schritte` anlegen (Datum als `TT.MM.JJJJ`) und den Punkt darunter setzen:
```markdown
- **M9 Strecke und Schritte, App – Timer:** Nach Wahl der Sportart steht unter ihr, was aufgezeichnet wird. Beim „▶ Start“ fragt die App nur nach dem, was die Sportart braucht: genauer Standort, „Körperliche Aktivität“ und Benachrichtigungen. Der Timer startet in jedem Fall; fehlt eine Berechtigung oder der Schrittzähler, steht unter der Zeit ein Hinweis. Kommt man aus den Einstellungen zurück, prüft der Timer die Berechtigungen neu. Während der Aufzeichnung zeigt der Timer Distanz und Schritte live aus dem Zwischenspeicher. „Pause“ und „Stopp“ beenden den Hintergrunddienst, „Weiter“ startet ihn neu, und es beginnt ein neuer Abschnitt. App 179 Tests.
```

- [ ] **Step 12: Commit**

Im Wurzelordner; vorher prüfen, dass `git status --short` nur Dateien dieser Aufgabe nennt (neue Ordner als `??`):
```bash
git add app/src/main/java/de/touchgrass/ui/record/RecordingFormat.kt app/src/main/java/de/touchgrass/ui/record/TimerViewModel.kt app/src/main/java/de/touchgrass/ui/record/TimerScreen.kt app/src/main/java/de/touchgrass/ui/Navigation.kt app/src/test/java/de/touchgrass/testing/Fakes.kt app/src/test/java/de/touchgrass/ui/record/TimerViewModelTest.kt app/src/test/java/de/touchgrass/ui/record/RecordingFormatTest.kt docs/projektdoku/projekttagebuch.md
git commit -m "App: Timer zeichnet Strecke und Schritte auf, mit Berechtigungen und Hinweisen" -m "Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
```

---

### Task 8: App – Formular mit Distanz, Schritten und Startpunkt

**Files:**
- Modify: `app/src/main/java/de/touchgrass/ui/record/RecordViewModel.kt`, `app/src/main/java/de/touchgrass/ui/record/RecordScreen.kt`
- Modify: `app/src/main/java/de/touchgrass/ui/Navigation.kt`
- Test: `app/src/test/java/de/touchgrass/ui/record/RecordViewModelTest.kt` (ergänzen)
- Modify: `docs/projektdoku/projekttagebuch.md`

**Tests:** `RecordViewModelTest` +6 (26 → 32, die 27 bestehenden Aufrufe mechanisch angepasst). App 179 → 185.

**Interfaces:**
- Consumes:
  - aus Task 4: `CreateActivityRequest(…, route: List<List<List<Double>>>? = null, steps: Int? = null)`, `fun formatKm(meters: Int, decimals: Int): String`, `fun formatCount(value: Int): String` (Paket `de.touchgrass.ui.activities`).
  - aus Task 5: `Track` mit `fun route(): List<List<List<Double>>>?`, `fun distanceM(): Int`, `fun startPoint(): List<Double>?`, `fun stepsToSend(): Int?`, `resume()`, `pause()`, `withLocation(…)`, `withStepCounter(…)`; `TrackStore(file: File, onWriteError: (IOException) -> Unit = {})` mit `track`, `start`, `update`, `clear`.
  - aus Task 6: `container.trackStore`.
  - aus Task 7: `TimerViewModel.stop()` beendet den Dienst und pausiert die Aufzeichnung, bevor das Formular aufgeht; der Zwischenspeicher ändert sich danach nicht mehr.
- Produces:
  - `RecordUiState.distanceM: Int? = null` (fest aus der Aufzeichnung, `null` ohne gesendete Strecke) und `RecordUiState.steps: Int? = null` (`null` ohne gesendete Schritte), beide als letzte Felder.
  - `class RecordViewModel(api: SportApi, timerStore: TimerStore, fromTimer: Boolean, photos: PhotoPreparer, pending: PendingPhotos, tracks: TrackStore, savedState: SavedStateHandle, clock: Clock = Clock.systemDefaultZone())`. `save()` schickt mit `fromTimer` `route = track.route()` und `steps = track.stepsToSend()` und löscht den Zwischenspeicher nach Erfolg; `discard()` löscht ihn sofort; nachgetragene Aktivitäten lesen und löschen ihn nie.

- [ ] **Step 1: Tests schreiben**

In `app/src/test/java/de/touchgrass/ui/record/RecordViewModelTest.kt`:

Erstens mechanisch (Abschnitt 11 des Schnittstellenvertrags): mit `replace_all` `pending, ` (mit dem Leerzeichen danach) durch `pending, tracks, ` ersetzen, genau 25 Stellen, die einzeiligen Aufrufe. Dann mit `replace_all`

Alt (genau 2 Stellen, die mehrzeiligen Aufrufe):
```kotlin
            pending,
```
Neu:
```kotlin
            pending,
            tracks,
```
Danach steht `pending, tracks, ` genau 25-mal in der Datei und die Zeile `            tracks,` genau 2-mal.

Zweitens die Importe ersetzen:

Alt:
```kotlin
import de.touchgrass.data.TimerStore
```
Neu:
```kotlin
import de.touchgrass.data.TimerStore
import de.touchgrass.data.Track
import de.touchgrass.data.TrackStore
```

Drittens die Testhelfer ersetzen:

Alt:
```kotlin
    private fun photoFile(): File = folder.newFile().apply { writeText("jpeg") }
```
Neu:
```kotlin
    private fun photoFile(): File = folder.newFile().apply { writeText("jpeg") }

    private val tracks by lazy { TrackStore(File(folder.root, "track.json")) }

    private val joggingTimer = pausedTimer.copy(sportCode = "RUNNING")

    // Wie nach „Stopp“: Strecke von [48.0, 11.0] nach [48.1, 11.0] (11119 m), 3120 Schritte, pausiert.
    private fun recordTrack() {
        tracks.start(Track("🏃 Joggen", tracksRoute = true, countsSteps = true))
        tracks.update {
            it.resume().withLocation(48.0, 11.0, 5f).withLocation(48.1, 11.0, 5f).withStepCounter(1000f).withStepCounter(4120f).pause()
        }
    }
```

Viertens am Ende der Klasse ersetzen (das Ende des letzten Tests `Verwerfen löscht das Foto, bevor der Timer zurückgesetzt ist` und die schließende Klammer der Klasse):

Alt:
```kotlin
        assertFalse(photo.exists())
    }
}
```
Neu:
```kotlin
        assertFalse(photo.exists())
    }

    @Test
    fun `vom Timer kommen Distanz, Schritte und der Startpunkt als Ort`() {
        recordTrack()

        val viewModel = RecordViewModel(Api(), FakeTimerStore(joggingTimer), fromTimer = true, noPhoto, pending, tracks, SavedStateHandle(), clock)

        val state = viewModel.state.value
        assertEquals("RUNNING", state.sportCode)
        assertEquals("40", state.duration)
        assertEquals(11119, state.distanceM)
        assertEquals(3120, state.steps)
        assertEquals(GeoPoint(48.0, 11.0), state.location)
    }

    @Test
    fun `Speichern schickt Strecke und Schritte und löscht danach den Zwischenspeicher`() {
        recordTrack()
        val api = Api()
        val store = FakeTimerStore(joggingTimer)
        val viewModel = RecordViewModel(api, store, fromTimer = true, noPhoto, pending, tracks, SavedStateHandle(), clock)

        viewModel.save()

        assertEquals(
            CreateActivityRequest(
                sportCode = "RUNNING",
                startedAt = "2026-10-05T09:30:00+02:00",
                durationMin = 40,
                latitude = 48.0,
                longitude = 11.0,
                route = listOf(listOf(listOf(48.0, 11.0), listOf(48.1, 11.0))),
                steps = 3120,
            ),
            api.sent,
        )
        assertNull(tracks.track.value)
        assertFalse(File(folder.root, "track.json").exists())
        assertNull(store.current.value)
        assertNull(viewModel.state.value.distanceM)
        assertNull(viewModel.state.value.steps)
    }

    @Test
    fun `scheitert das Speichern, bleibt der Zwischenspeicher für den nächsten Versuch`() {
        recordTrack()
        val recorded = tracks.track.value
        var fail = true
        val api = object : Api() {
            override suspend fun createActivity(body: CreateActivityRequest): CreateActivityResponse {
                if (fail) throw httpError(500, """{"error":"INTERNAL_ERROR","message":"Unerwarteter Fehler."}""")
                return super.createActivity(body)
            }
        }
        val viewModel = RecordViewModel(api, FakeTimerStore(joggingTimer), fromTimer = true, noPhoto, pending, tracks, SavedStateHandle(), clock)

        viewModel.save()
        val afterError = viewModel.state.value
        val kept = tracks.track.value
        val fileKept = File(folder.root, "track.json").exists()
        fail = false
        viewModel.save()

        assertEquals("Unerwarteter Fehler.", afterError.error)
        assertEquals(11119, afterError.distanceM)
        assertEquals(3120, afterError.steps)
        assertEquals(recorded, kept)
        assertTrue(fileKept)
        assertEquals(recorded?.route(), api.sent?.route)
        assertEquals(3120, api.sent?.steps)
        assertNull(tracks.track.value)
    }

    @Test
    fun `Verwerfen löscht den Zwischenspeicher`() {
        recordTrack()
        val store = FakeTimerStore(joggingTimer)
        val viewModel = RecordViewModel(Api(), store, fromTimer = true, noPhoto, pending, tracks, SavedStateHandle(), clock)

        viewModel.discard()

        assertNull(tracks.track.value)
        assertFalse(File(folder.root, "track.json").exists())
        assertNull(store.current.value)
        assertTrue(viewModel.state.value.discarded)
    }

    @Test
    fun `Nachtragen schickt nie Strecke oder Schritte`() {
        recordTrack()
        val recorded = tracks.track.value
        val api = Api()
        val viewModel = RecordViewModel(api, FakeTimerStore(joggingTimer), fromTimer = false, noPhoto, pending, tracks, SavedStateHandle(), clock)
        val opened = viewModel.state.value

        viewModel.onSportChange("RUNNING")
        viewModel.onDurationChange("45")
        viewModel.save()

        assertNull(opened.location)
        assertNull(opened.distanceM)
        assertNull(opened.steps)
        assertEquals(CreateActivityRequest("RUNNING", "2026-10-05T10:15:00+02:00", 45), api.sent)
        assertEquals(recorded, tracks.track.value)
        assertTrue(File(folder.root, "track.json").exists())
    }

    @Test
    fun `nach dem Beenden der App kommen Distanz und Schritte wieder, der Ort bleibt wie gesichert`() {
        recordTrack()
        val handle = SavedStateHandle(mapOf("fromTimer" to true))
        val before = RecordViewModel(Api(), FakeTimerStore(joggingTimer), fromTimer = true, noPhoto, pending, tracks, handle, clock)
        before.onLocationChange(GeoPoint(48.1642, 11.6056))

        val restarted = TrackStore(File(folder.root, "track.json"))
        val after = RecordViewModel(Api(), FakeTimerStore(joggingTimer), fromTimer = true, noPhoto, pending, restarted, handle, clock)

        val state = after.state.value
        assertEquals(GeoPoint(48.1642, 11.6056), state.location)
        assertEquals(11119, state.distanceM)
        assertEquals(3120, state.steps)
        assertEquals(before.state.value, state)
    }
}
```

Die Prüfwerte: `pausedTimer` startet um 07:30:20 UTC, also 09:30 in Berlin, und dauert ohne Pausen 40 Minuten; das Formular von Hand steht auf 10:15 Uhr. Der letzte Test liest den Zwischenspeicher mit einem neuen `TrackStore` aus derselben Datei wie nach einem Neustart der App, das Formular selbst kommt aus dem `SavedStateHandle`. Distanz und Schritte stehen nicht im Handle, sie kommen aus der Datei.

- [ ] **Step 2: Tests ausführen, sie müssen scheitern**

Run (Wurzelordner): `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest --tests 'de.touchgrass.ui.record.RecordViewModelTest'`
Expected: BUILD FAILED mit Kompilierfehlern in `RecordViewModelTest.kt`: Der Konstruktor von `RecordViewModel` hat noch keinen Parameter für den Zwischenspeicher (zu viele Argumente), `distanceM` und `steps` gibt es in `RecordUiState` noch nicht.

- [ ] **Step 3: Formular liest die Aufzeichnung und schickt sie mit**

`app/src/main/java/de/touchgrass/ui/record/RecordViewModel.kt` komplett:
```kotlin
package de.touchgrass.ui.record

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.touchgrass.data.ApiException
import de.touchgrass.data.PendingPhotos
import de.touchgrass.data.SportApi
import de.touchgrass.data.TimerState
import de.touchgrass.data.TimerStore
import de.touchgrass.data.TrackStore
import de.touchgrass.data.apiCall
import de.touchgrass.data.dto.AchievementDto
import de.touchgrass.data.dto.CreateActivityRequest
import de.touchgrass.data.dto.SportDto
import de.touchgrass.data.dto.Visibility
import de.touchgrass.ui.activities.describe
import de.touchgrass.ui.map.GeoPoint
import de.touchgrass.ui.photo.PhotoException
import de.touchgrass.ui.photo.PhotoPreparer
import de.touchgrass.ui.photo.UNSUPPORTED_PHOTO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

private const val PHOTO_UPLOAD_FAILED =
    "Gespeichert, aber das Foto konnte nicht hochgeladen werden. Du kannst es in den Details erneut hinzufügen."

private const val KEY_SPORT = "sportCode"
private const val KEY_DATE = "date"
private const val KEY_TIME = "time"
private const val KEY_DURATION = "duration"
private const val KEY_LATITUDE = "latitude"
private const val KEY_LONGITUDE = "longitude"
private const val KEY_DESCRIPTION = "description"
private const val KEY_VISIBILITY = "visibility"
private const val KEY_PHOTO = "photoPath"
private const val KEY_FROM_TIMER = "formFromTimer"

data class RecordUiState(
    val sports: List<SportDto> = emptyList(),
    val sportsError: String? = null,
    val sportCode: String? = null,
    val date: LocalDate,
    val time: LocalTime,
    val duration: String = "",
    val location: GeoPoint? = null,
    val description: String = "",
    val visibility: Visibility = Visibility.PRIVATE,
    val photoPath: String? = null,
    val photoBusy: Boolean = false,
    val fromTimer: Boolean = false,
    val saving: Boolean = false,
    val fieldErrors: Map<String, String> = emptyMap(),
    val error: String? = null,
    val savedMessage: String? = null,
    val newAchievements: List<AchievementDto> = emptyList(),
    val discarded: Boolean = false,
    val distanceM: Int? = null,
    val steps: Int? = null,
)

class RecordViewModel(
    private val api: SportApi,
    private val timerStore: TimerStore,
    fromTimer: Boolean,
    private val photos: PhotoPreparer,
    private val pending: PendingPhotos,
    private val tracks: TrackStore,
    private val savedState: SavedStateHandle,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {
    private val _state = MutableStateFlow(emptyForm())
    val state: StateFlow<RecordUiState> = _state.asStateFlow()

    init {
        val saved = savedForm()
        val track = if (fromTimer) tracks.track.value else null
        if (saved != null) {
            _state.value = saved
        } else if (fromTimer) {
            // Sofort und nicht erst nach dem Lesen des Timers: Die Karte des Formulars nimmt ihren Ausschnitt nur beim ersten Zeichnen aus dem Ort.
            track?.startPoint()?.let { start -> _state.update { it.copy(location = GeoPoint(start[0], start[1])) } }
            viewModelScope.launch { timerStore.state.first()?.let(::fillFromTimer) }
        }
        if (track != null) {
            val distanceM = track.route()?.let { track.distanceM() }
            val steps = track.stepsToSend()
            _state.update { it.copy(distanceM = distanceM, steps = steps) }
        }
        loadSports()
        viewModelScope.launch { _state.collect { keepForm(it) } }
    }

    fun loadSports() {
        viewModelScope.launch {
            try {
                val sports = apiCall { api.sports() }
                _state.update { it.copy(sports = sports, sportsError = null) }
            } catch (e: ApiException) {
                _state.update { it.copy(sportsError = e.message) }
            }
        }
    }

    fun onSportChange(code: String) = edit("sportCode") { copy(sportCode = code) }

    fun onDateChange(date: LocalDate) = edit("startedAt") { copy(date = date) }

    fun onTimeChange(time: LocalTime) = edit("startedAt") { copy(time = time) }

    fun onDurationChange(value: String) = edit("durationMin") { copy(duration = value) }

    fun onLocationChange(location: GeoPoint?) = edit("latitude", "longitude") { copy(location = location) }

    fun onDescriptionChange(value: String) = edit("description") { copy(description = value) }

    fun onVisibilityChange(value: Visibility) = edit("visibility") { copy(visibility = value) }

    fun onPhotoPicked(source: String) {
        edit("photo") { copy(photoBusy = true) }
        viewModelScope.launch {
            try {
                val file = photos.prepare(source)
                _state.update { it.copy(photoPath = file.path, photoBusy = false) }
            } catch (e: PhotoException) {
                _state.update { it.copy(photoBusy = false) }
                showFieldError("photo", e.message ?: UNSUPPORTED_PHOTO)
            }
        }
    }

    fun onPhotoError(message: String) = showFieldError("photo", message)

    fun removePhoto() {
        _state.value.photoPath?.let { File(it).delete() }
        edit("photo") { copy(photoPath = null) }
    }

    fun save() {
        val current = _state.value
        if (current.saving || current.photoBusy) return
        val sportCode = current.sportCode ?: return showFieldError("sportCode", "Bitte eine Sportart wählen.")
        val duration = current.duration.trim().toIntOrNull()
            ?: return showFieldError("durationMin", "Bitte die Dauer in ganzen Minuten angeben.")
        val track = if (current.fromTimer) tracks.track.value else null
        val request = CreateActivityRequest(
            sportCode = sportCode,
            startedAt = ZonedDateTime.of(current.date, current.time, clock.zone)
                .toOffsetDateTime()
                .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
            durationMin = duration,
            latitude = current.location?.latitude,
            longitude = current.location?.longitude,
            description = current.description.trim().ifEmpty { null },
            visibility = current.visibility,
            route = track?.route(),
            steps = track?.stepsToSend(),
        )
        _state.update { it.copy(saving = true, fieldErrors = emptyMap(), error = null, savedMessage = null) }
        viewModelScope.launch {
            try {
                val response = apiCall { api.createActivity(request) }
                if (current.fromTimer) {
                    tracks.clear()
                    timerStore.clear()
                }
                val photoUploaded = current.photoPath == null || tryUploadPhoto(response.activity.id, File(current.photoPath))
                val points = response.pointsBreakdown
                _state.value = emptyForm().copy(
                    sports = current.sports,
                    savedMessage = if (photoUploaded) {
                        "Gespeichert! ~${response.activity.caloriesKcal} kcal · +${points.total} Punkte (${points.describe()})"
                    } else {
                        PHOTO_UPLOAD_FAILED
                    },
                    newAchievements = response.newAchievements,
                )
            } catch (e: ApiException) {
                _state.update { it.copy(saving = false) }
                if (e.field != null) showFieldError(e.field, e.message) else _state.update { it.copy(error = e.message) }
            }
        }
    }

    fun onAchievementsSeen() = _state.update { it.copy(newAchievements = emptyList()) }

    fun discard() {
        _state.value.photoPath?.let { File(it).delete() }
        tracks.clear()
        viewModelScope.launch {
            timerStore.clear()
            _state.update { it.copy(photoPath = null, discarded = true) }
        }
    }

    private suspend fun tryUploadPhoto(activityId: Long, file: File): Boolean =
        try {
            pending.upload(api, activityId, file)
            true
        } catch (e: ApiException) {
            false
        }

    private fun fillFromTimer(timer: TimerState) {
        val start = LocalDateTime.ofInstant(timer.startedAt, clock.zone).truncatedTo(ChronoUnit.MINUTES)
        _state.update {
            it.copy(
                sportCode = timer.sportCode,
                date = start.toLocalDate(),
                time = start.toLocalTime(),
                duration = timer.durationMinutes(clock.instant()).toString(),
                fromTimer = true,
            )
        }
    }

    private fun emptyForm(): RecordUiState {
        val now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.MINUTES)
        return RecordUiState(date = now.toLocalDate(), time = now.toLocalTime())
    }

    // Während des Speicherns steht kein Formular im Handle. Endet das Speichern im Hintergrund und beendet Android danach die App, käme sonst das schon gespeicherte Formular zurück, obwohl sein Foto nicht mehr am alten Ort liegt.
    private fun keepForm(form: RecordUiState) {
        if (form.saving) {
            savedState.remove<String>(KEY_DATE)
            return
        }
        savedState[KEY_SPORT] = form.sportCode
        savedState[KEY_DATE] = form.date.toString()
        savedState[KEY_TIME] = form.time.toString()
        savedState[KEY_DURATION] = form.duration
        savedState[KEY_LATITUDE] = form.location?.latitude
        savedState[KEY_LONGITUDE] = form.location?.longitude
        savedState[KEY_DESCRIPTION] = form.description
        savedState[KEY_VISIBILITY] = form.visibility.name
        savedState[KEY_PHOTO] = form.photoPath
        savedState[KEY_FROM_TIMER] = form.fromTimer
    }

    // Im Handle stehen auch die Argumente der Route. Ein gesichertes Formular erkennt man deshalb erst am Datum.
    private fun savedForm(): RecordUiState? {
        val date = savedState.get<String>(KEY_DATE) ?: return null
        val time = savedState.get<String>(KEY_TIME) ?: return null
        val latitude = savedState.get<Double>(KEY_LATITUDE)
        val longitude = savedState.get<Double>(KEY_LONGITUDE)
        return RecordUiState(
            sportCode = savedState.get<String>(KEY_SPORT),
            date = LocalDate.parse(date),
            time = LocalTime.parse(time),
            duration = savedState.get<String>(KEY_DURATION).orEmpty(),
            location = if (latitude != null && longitude != null) GeoPoint(latitude, longitude) else null,
            description = savedState.get<String>(KEY_DESCRIPTION).orEmpty(),
            visibility = savedState.get<String>(KEY_VISIBILITY)?.let(Visibility::valueOf) ?: Visibility.PRIVATE,
            photoPath = savedState.get<String>(KEY_PHOTO),
            fromTimer = savedState.get<Boolean>(KEY_FROM_TIMER) == true,
        )
    }

    private fun edit(vararg fields: String, change: RecordUiState.() -> RecordUiState) =
        _state.update { it.change().copy(fieldErrors = it.fieldErrors - fields.toSet(), error = null, savedMessage = null) }

    private fun showFieldError(field: String, message: String) =
        _state.update { it.copy(fieldErrors = it.fieldErrors + (field to message)) }
}
```
Neu sind der Import `TrackStore`, die Felder `distanceM` und `steps`, der Parameter `tracks`, die Zeilen in `init` mit `track`, `route` und `steps` im Request, `tracks.clear()` in `save()` und `discard()`; alles andere ist unverändert. Festlegungen dieser Aufgabe:
- Distanz und Schritte zeigt das Formular nur, wenn sie gesendet werden: `distanceM` nur mit einer Strecke (`route()` nicht `null`), `steps` wie `stepsToSend()`. Sie stehen nicht im `SavedStateHandle`, sondern kommen nach einem Neustart wieder aus `track.json`; der Ort bleibt dann so, wie er gesichert war, auch wenn ihn jemand geändert oder entfernt hat.
- Nach erfolgreichem Speichern löscht das ViewModel den Zwischenspeicher vor dem Timer, gleich zu Beginn und ohne zu warten, wie bei „Verwerfen“. So bleiben die Standorte nicht auf dem Handy liegen, falls Android die App während des Zurücksetzens des Timers beendet.
- Nach einem Fehler bleiben Zwischenspeicher, Distanz und Schritte, der nächste Versuch schickt dieselbe Strecke. Ob die Sportart etwas aufzeichnet, prüft das Formular nicht; es schickt, was im Zwischenspeicher steht (wie das Backend, Abschnitt „Regeln“ der Entscheidungen).
- Feldfehler des Servers zu `route` und `steps` landen wie alle Feldfehler in `fieldErrors`; erst das nächste Speichern leert sie, weil sich die Werte im Formular nicht ändern lassen.

- [ ] **Step 4: Navigation**

In `app/src/main/java/de/touchgrass/ui/Navigation.kt` (Anker aus Abschnitt 11 des Schnittstellenvertrags) ersetzen:

Alt:
```kotlin
                                container.pendingPhotos,
                                createSavedStateHandle(),
```
Neu:
```kotlin
                                container.pendingPhotos,
                                container.trackStore,
                                createSavedStateHandle(),
```

- [ ] **Step 5: Tests ausführen**

Run (Wurzelordner): `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest --tests 'de.touchgrass.ui.record.RecordViewModelTest'`
Expected: keine Ausgabe, `TEST-de.touchgrass.ui.record.RecordViewModelTest.xml` meldet `tests="32" skipped="0" failures="0" errors="0"`. Die 26 bestehenden Tests bleiben grün, auch `nach dem Beenden der App stellt das SavedStateHandle Formular und Foto wieder her` ohne Aufzeichnung.

- [ ] **Step 6: Distanz und Schritte im Formular**

In `app/src/main/java/de/touchgrass/ui/record/RecordScreen.kt` ersetzen:

Alt:
```kotlin
import de.touchgrass.ui.activities.formatDate
import de.touchgrass.ui.activities.formatTime
```
Neu:
```kotlin
import de.touchgrass.ui.activities.formatCount
import de.touchgrass.ui.activities.formatDate
import de.touchgrass.ui.activities.formatKm
import de.touchgrass.ui.activities.formatTime
```

Alt:
```kotlin
        FormField(state.duration, viewModel::onDurationChange, "Dauer in Minuten", state.fieldErrors["durationMin"], KeyboardType.Number)
```
Neu:
```kotlin
        FormField(state.duration, viewModel::onDurationChange, "Dauer in Minuten", state.fieldErrors["durationMin"], KeyboardType.Number)
        state.distanceM?.let { Text("📍 Strecke: ${formatKm(it, 2)}") }
        state.fieldErrors["route"]?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        state.steps?.let { Text("👟 Schritte: ${formatCount(it)}") }
        state.fieldErrors["steps"]?.let { Text(it, color = MaterialTheme.colorScheme.error) }
```
Die Werte sind reiner Text, nicht änderbar. Die Karte von `LocationPicker` startet auf dem vorbelegten Startpunkt, weil `rememberCameraState` den Ort beim ersten Zeichnen liest und das ViewModel ihn schon im `init` setzt. Die Rückfrage „Aktivität verwerfen?“ mit „Der Timer wird zurückgesetzt, die gemessene Zeit geht verloren.“ bleibt wörtlich.

- [ ] **Step 7: Build und Lint**

Run (Wurzelordner): `.\gradlew.bat --no-daemon -q assembleDebug :app:lintDebug`
Expected: keine Ausgabe. Die letzte Zeile von `app\build\reports\lint-results-debug.txt` lautet `0 errors, N warnings` mit N mindestens so groß wie nach Task 7.

- [ ] **Step 8: Alle App-Tests**

Run (Wurzelordner): `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest`
Expected: keine Ausgabe, 185 Tests grün, in keiner `TEST-*.xml` `failures` oder `errors` über 0.

- [ ] **Step 9: Prüfung von Hand (Team, kein Teil des automatischen Ablaufs)**

Voraussetzung: Emulator mit Android 14 oder neuer (Standard-Image, ohne Schrittzähler), die neue App und das Backend mit V9 bei Render, Benachrichtigungen und genauer Standort erlaubt. Wie alle Schritte „Prüfung von Hand“ führt diesen bei der Umsetzung niemand aus, auch nicht mit einem lokalen Backend (Ausführungshinweise): Die Punkte sind die Vorlage für die Testcheckliste aus Task 11, geprüft wird nach der Auslieferung (Backend zuerst). Der Commit wartet nicht auf diese Prüfung.
- „🏃 Joggen“ starten, eine Route von etwa 1 km abspielen, „⏹ Stopp“: Unter „Dauer in Minuten“ steht „📍 Strecke: …“ (am Emulator ohne Zeile „👟 Schritte: …“). Die Karte steht auf dem Start der Route, dort sitzt der Marker, darunter „📍 …“ mit seinen Koordinaten. Ein Tipp auf die Karte ändert den Ort wie bisher.
- Flugmodus einschalten, „Speichern“: „Server nicht erreichbar“, Distanz und Ort stehen noch da, `& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" shell run-as de.touchgrass ls no_backup` nennt `track.json`. Flugmodus aus, „Speichern“: „Gespeichert! …“, `track.json` fehlt, der Timer ist zurückgesetzt.
- Neue Aufzeichnung, „⏹ Stopp“, „Verwerfen“ und bestätigen: `track.json` fehlt, der Timer ist zurückgesetzt.
- Neue Aufzeichnung, „⏹ Stopp“, „← Zurück“, „Ohne Timer nachtragen“: kein „📍 Strecke: …“, die Karte zeigt Deutschland. Sportart und Dauer wählen, „Speichern“: „Gespeichert! …“, `track.json` ist noch da. Danach „⏹ Stopp“ und „Verwerfen“.
- Am Handy mit Schrittzähler zusätzlich: Nach einem kurzen Spaziergang steht im Formular „👟 Schritte: …“ mit Tausenderpunkt ab 1.000.

- [ ] **Step 10: Projekttagebuch**

In `docs/projektdoku/projekttagebuch.md` diesen Punkt als letzte Zeile ans Ende des Abschnitts des Arbeitstags (`## TT.MM.JJJJ – …`) setzen. Nennt die Überschrift dieses Abschnitts M9 noch nicht, `, M9 Strecke und Schritte` an sie anhängen. Gibt es für den Arbeitstag noch keinen Abschnitt, zuerst am Dateiende nach einer Leerzeile `## [Datum des Arbeitstags] – M9 Strecke und Schritte` anlegen (Datum als `TT.MM.JJJJ`) und den Punkt darunter setzen:
```markdown
- **M9 Strecke und Schritte, App – Formular:** Nach „Stopp“ zeigt das Formular Distanz und Schritte als feste Werte, der Ort ist mit dem Startpunkt der Strecke vorbelegt, und die Karte des Formulars startet dort. „Speichern“ schickt Strecke und Schritte mit und löscht danach den Zwischenspeicher; scheitert es, bleibt alles für den nächsten Versuch. „Verwerfen“ löscht die Aufzeichnung mit dem Timer, nachgetragene Aktivitäten schicken nie Strecke oder Schritte. Feldfehler des Servers zu Strecke und Schritten stehen direkt unter den Werten. App 185 Tests.
```

- [ ] **Step 11: Commit**

Im Wurzelordner; vorher prüfen, dass `git status --short` nur Dateien dieser Aufgabe nennt (neue Ordner als `??`):
```bash
git add app/src/main/java/de/touchgrass/ui/record/RecordViewModel.kt app/src/main/java/de/touchgrass/ui/record/RecordScreen.kt app/src/main/java/de/touchgrass/ui/Navigation.kt app/src/test/java/de/touchgrass/ui/record/RecordViewModelTest.kt docs/projektdoku/projekttagebuch.md
git commit -m "App: Formular schickt Strecke und Schritte mit, Startpunkt als Ort" -m "Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
```

---

### Task 9: App – Strecke in Details und Karten-Fenster

**Files:**
- Create: `app/src/main/java/de/touchgrass/ui/map/RouteMap.kt`
- Modify: `app/src/main/java/de/touchgrass/ui/map/Markers.kt`, `app/src/main/java/de/touchgrass/ui/map/MapViewModel.kt`, `app/src/main/java/de/touchgrass/ui/map/MapScreen.kt`
- Modify: `app/src/main/java/de/touchgrass/ui/activities/ActivityDetailViewModel.kt`, `app/src/main/java/de/touchgrass/ui/activities/ActivityDetailScreen.kt`
- Modify: `app/src/test/java/de/touchgrass/testing/Fakes.kt`
- Create: `app/src/test/java/de/touchgrass/ui/map/RouteDataTest.kt`
- Test: `app/src/test/java/de/touchgrass/ui/activities/ActivityDetailViewModelTest.kt`, `app/src/test/java/de/touchgrass/ui/map/MapViewModelTest.kt`, `app/src/test/java/de/touchgrass/ui/map/MapDataTest.kt`
- Modify: `docs/projektdoku/projekttagebuch.md`

**Interfaces:**
- Consumes: aus Task 4 `@Serializable data class RouteDto(val segments: List<List<List<Double>>>)` (`de.touchgrass.data.dto`), `ActivityDto.distanceM: Int? = null`, `ActivityDto.steps: Int? = null`, `ActivityDto.hasRoute: Boolean = false`, in `SportApi` `@GET("activities/{id}/route") suspend fun route(@Path("id") id: Long): RouteDto`, im `FakeSportApi` `override suspend fun route(id: Long): RouteDto = notExpected("route")` samt Import `de.touchgrass.data.dto.RouteDto` in `Fakes.kt`, `fun formatKm(meters: Int, decimals: Int): String` und `fun stepsLabel(steps: Int): String` in `de.touchgrass.ui.activities`. Vorhanden seit M8: `apiCall`, `ApiException`, `UiState`, `GeoPoint`, `fun GeoPoint.toPosition(): Position`, `MAP_STYLE_URL`, `ActivityPhoto(activity: ActivityDto, modifier: Modifier = Modifier)`, `MainDispatcherRule`, `httpError`, `testActivity`.
- Produces: in `ui/map/RouteMap.kt` `const val ROUTE_FAILED = "Strecke konnte nicht geladen werden."`, `suspend fun SportApi.routeState(id: Long): UiState<RouteDto>`, `fun RouteDto.lines(): FeatureCollection<LineString, JsonObject?>`, `fun RouteDto.boundingBox(): BoundingBox?`, `fun RouteDto.startPoint(): GeoPoint?`, `fun RouteDto.endPoint(): GeoPoint?`, `@Composable fun RouteSection(route: UiState<RouteDto>?)`; `ActivityDetailUiState.route: UiState<RouteDto>? = null` (letztes Feld); in `MapViewModel.kt` `data class SheetRoute(val activityId: Long, val route: UiState<RouteDto>)`, in `MapViewModel` `val route: StateFlow<SheetRoute?>` und `fun loadRoute(activityId: Long)`; in `Markers.kt` `fun ActivityDto.sheetFacts(): String`; in `Fakes.kt` `val testRoute: RouteDto`. `MapScreen` und `ActivityDetailScreen` zeigen die Strecke mit `RouteSection`. `Navigation.kt` bleibt unverändert, beide ViewModels behalten ihre Konstruktoren.
- Neue Tests: `RouteDataTest` +2 (neu), `ActivityDetailViewModelTest` +3 (13 → 16), `MapViewModelTest` +2 (2 → 4), `MapDataTest` +1 (5 → 6). App 185 → 193, Backend bleibt bei 159.

Die Aufgabe baut auf dem Stand nach Task 8 auf. Karte, Details und Karten-Fenster laufen in keinem JVM-Test; die Logik dahinter (`lines`, `boundingBox`, `startPoint`, `endPoint`, `routeState`, `sheetFacts`, beide ViewModels) liegt in testbaren Funktionen, das Aussehen prüft Step 12 von Hand.

- [ ] **Step 1: Testdaten und Tests schreiben**

In `app/src/test/java/de/touchgrass/testing/Fakes.kt` ersetze am Dateiende (Ende von `testStats`):
```kotlin
        MonthKcalDto(YearMonth.of(2026, 5).plusMonths(month.toLong()).toString(), kcal)
    },
)
```
durch:
```kotlin
        MonthKcalDto(YearMonth.of(2026, 5).plusMonths(month.toLong()).toString(), kcal)
    },
)

val testRoute = RouteDto(
    listOf(
        listOf(listOf(48.0, 11.0), listOf(48.01, 11.0)),
        listOf(listOf(48.1, 11.0), listOf(48.11, 11.02)),
    ),
)
```
Der Import `de.touchgrass.data.dto.RouteDto` steht seit Task 4 in der Datei. `testSports` und `testActivity` bleiben unverändert.

`app/src/test/java/de/touchgrass/ui/map/RouteDataTest.kt` neu. Der erste Test wandelt die Linien wie MapLibre über den statischen Typ `GeoJsonObject` in JSON um (vgl. `MapDataTest`), so fällt auch ein Fehler bei Features ohne Eigenschaften auf:
```kotlin
package de.touchgrass.ui.map

import de.touchgrass.data.dto.RouteDto
import de.touchgrass.testing.testRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.maplibre.spatialk.geojson.BoundingBox
import org.maplibre.spatialk.geojson.GeoJsonObject
import org.maplibre.spatialk.geojson.Position
import org.maplibre.spatialk.geojson.toJson

class RouteDataTest {
    @Test
    fun `Abschnitte werden zu Linien aus Länge und Breite`() {
        val withLonePoint = RouteDto(listOf(listOf(listOf(47.9, 10.9)), testRoute.segments[0], emptyList()))
        val forMapLibre: GeoJsonObject = testRoute.lines()

        assertEquals(
            listOf(
                listOf(Position(longitude = 11.0, latitude = 48.0), Position(longitude = 11.0, latitude = 48.01)),
                listOf(Position(longitude = 11.0, latitude = 48.1), Position(longitude = 11.02, latitude = 48.11)),
            ),
            testRoute.lines().features.map { it.geometry.coordinates },
        )
        assertEquals(
            listOf(listOf(Position(longitude = 11.0, latitude = 48.0), Position(longitude = 11.0, latitude = 48.01))),
            withLonePoint.lines().features.map { it.geometry.coordinates },
        )
        assertTrue(forMapLibre.toJson().contains("[[11.0,48.0],[11.0,48.01]]"))
    }

    @Test
    fun `Ausschnitt, Start und Ziel umfassen die ganze Strecke`() {
        val withEmptySegments = RouteDto(listOf(emptyList(), testRoute.segments[0], emptyList()))
        val withoutPoints = RouteDto(listOf(emptyList()))

        assertEquals(BoundingBox(west = 11.0, south = 48.0, east = 11.02, north = 48.11), testRoute.boundingBox())
        assertEquals(GeoPoint(48.0, 11.0), testRoute.startPoint())
        assertEquals(GeoPoint(48.11, 11.02), testRoute.endPoint())
        assertEquals(GeoPoint(48.0, 11.0), withEmptySegments.startPoint())
        assertEquals(GeoPoint(48.01, 11.0), withEmptySegments.endPoint())
        assertNull(withoutPoints.boundingBox())
        assertNull(withoutPoints.startPoint())
        assertNull(withoutPoints.endPoint())
    }
}
```

In `app/src/test/java/de/touchgrass/ui/map/MapDataTest.kt` ersetze das Ende der Klasse:
```kotlin
        assertEquals(listOf("von dir", "von tom_b · 👥 Freund", "von lisa"), listOf(own, friend, other).map { it.ownerLabel() })
    }
}
```
durch:
```kotlin
        assertEquals(listOf("von dir", "von tom_b · 👥 Freund", "von lisa"), listOf(own, friend, other).map { it.ownerLabel() })
    }

    @Test
    fun `Fenster nennt Minuten, Kilometer, Schritte und kcal`() {
        val tracked = own.copy(distanceM = 2430, steps = 3120, hasRoute = true)

        assertEquals("45 Minuten · 2,43 km · 3.120 Schritte · ~480 kcal", tracked.sheetFacts())
        assertEquals("45 Minuten · 1 Schritt · ~480 kcal", own.copy(steps = 1).sheetFacts())
        assertEquals("45 Minuten · ~480 kcal", own.sheetFacts())
    }
}
```

In `app/src/test/java/de/touchgrass/ui/map/MapViewModelTest.kt` ersetze die Importe:
```kotlin
import de.touchgrass.data.dto.ActivityDto
import de.touchgrass.data.dto.SportDto
import de.touchgrass.testing.FakeSportApi
import de.touchgrass.testing.MainDispatcherRule
import de.touchgrass.testing.testActivity
import de.touchgrass.testing.testSports
import de.touchgrass.ui.UiState
import org.junit.Assert.assertEquals
```
durch:
```kotlin
import de.touchgrass.data.dto.ActivityDto
import de.touchgrass.data.dto.RouteDto
import de.touchgrass.data.dto.SportDto
import de.touchgrass.testing.FakeSportApi
import de.touchgrass.testing.MainDispatcherRule
import de.touchgrass.testing.httpError
import de.touchgrass.testing.testActivity
import de.touchgrass.testing.testRoute
import de.touchgrass.testing.testSports
import de.touchgrass.ui.UiState
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
```
und das Ende der Klasse:
```kotlin
        viewModel.refresh()

        assertEquals(UiState.Error("Server nicht erreichbar"), viewModel.state.value)
    }
}
```
durch:
```kotlin
        viewModel.refresh()

        assertEquals(UiState.Error("Server nicht erreichbar"), viewModel.state.value)
    }

    @Test
    fun `Karten-Fenster lädt die Strecke der angetippten Aktivität`() {
        val loading = mapOf(7L to CompletableDeferred<RouteDto>(), 8L to CompletableDeferred<RouteDto>())
        val api = object : FakeSportApi() {
            override suspend fun route(id: Long): RouteDto = loading.getValue(id).await()
        }
        val viewModel = MapViewModel(api)

        viewModel.loadRoute(8)
        viewModel.loadRoute(7)
        val whileLoading = viewModel.route.value
        loading.getValue(7).complete(testRoute)
        loading.getValue(8).complete(RouteDto(emptyList()))

        assertEquals(SheetRoute(7, UiState.Loading), whileLoading)
        assertEquals(SheetRoute(7, UiState.Content(testRoute)), viewModel.route.value)
    }

    @Test
    fun `scheitert das Laden im Karten-Fenster, erscheint der Hinweis`() {
        val api = object : FakeSportApi() {
            override suspend fun route(id: Long): RouteDto =
                if (id == 7L) throw IOException("kein Netz") else throw httpError(404, """{"error":"NOT_FOUND","message":"Strecke nicht gefunden."}""")
        }
        val viewModel = MapViewModel(api)

        viewModel.loadRoute(7)
        val offline = viewModel.route.value
        viewModel.loadRoute(8)

        assertEquals(SheetRoute(7, UiState.Error("Strecke konnte nicht geladen werden.")), offline)
        assertEquals(SheetRoute(8, UiState.Error("Strecke konnte nicht geladen werden.")), viewModel.route.value)
    }
}
```
Der erste Test tippt erst Aktivität 8, dann 7 an, bevor eine Antwort da ist. Die späte Antwort für 8 darf das Fenster von 7 nicht überschreiben. Der zweite prüft, dass Netzfehler und 404 denselben festen Hinweis ergeben.

In `app/src/test/java/de/touchgrass/ui/activities/ActivityDetailViewModelTest.kt` ersetze die Importe:
```kotlin
import de.touchgrass.data.PendingPhotos
import de.touchgrass.data.dto.ActivityDto
import de.touchgrass.data.dto.SportDto
import de.touchgrass.testing.FakePhotoPreparer
import de.touchgrass.testing.FakeSportApi
import de.touchgrass.testing.MainDispatcherRule
import de.touchgrass.testing.httpError
import de.touchgrass.testing.testActivity
import de.touchgrass.testing.testSports
import de.touchgrass.ui.UiState
import de.touchgrass.ui.photo.PhotoException
import de.touchgrass.ui.photo.UNSUPPORTED_PHOTO
import okhttp3.RequestBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
```
durch:
```kotlin
import de.touchgrass.data.PendingPhotos
import de.touchgrass.data.dto.ActivityDto
import de.touchgrass.data.dto.RouteDto
import de.touchgrass.data.dto.SportDto
import de.touchgrass.testing.FakePhotoPreparer
import de.touchgrass.testing.FakeSportApi
import de.touchgrass.testing.MainDispatcherRule
import de.touchgrass.testing.httpError
import de.touchgrass.testing.testActivity
import de.touchgrass.testing.testRoute
import de.touchgrass.testing.testSports
import de.touchgrass.ui.UiState
import de.touchgrass.ui.photo.PhotoException
import de.touchgrass.ui.photo.UNSUPPORTED_PHOTO
import kotlinx.coroutines.CompletableDeferred
import okhttp3.RequestBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
```
In der inneren Klasse `Api` ersetze:
```kotlin
        val deletedPhotos = mutableListOf<Long>()
        override suspend fun sports(): List<SportDto> = testSports
```
durch:
```kotlin
        val deletedPhotos = mutableListOf<Long>()
        val routeCalls = mutableListOf<Long>()
        override suspend fun sports(): List<SportDto> = testSports
```
und:
```kotlin
        override suspend fun deletePhoto(id: Long) {
            deletedPhotos += id
        }
    }
```
durch:
```kotlin
        override suspend fun deletePhoto(id: Long) {
            deletedPhotos += id
        }
        override suspend fun route(id: Long): RouteDto {
            routeCalls += id
            return testRoute
        }
    }
```
Die bisherigen 13 Tests laden Aktivitäten ohne Strecke und rufen `route` deshalb nie auf. Nach dem Helfer `waitingPhoto` einen Helfer für eine Aktivität mit Strecke ergänzen, also ersetze:
```kotlin
    private fun waitingPhoto(activityId: Long): File =
        pending.file(activityId).apply {
            parentFile?.mkdirs()
            writeText("wartet")
        }
```
durch:
```kotlin
    private fun waitingPhoto(activityId: Long): File =
        pending.file(activityId).apply {
            parentFile?.mkdirs()
            writeText("wartet")
        }

    private fun withRoute(id: Long): ActivityDto = testActivity(id = id).copy(distanceM = 2430, steps = 3120, hasRoute = true)
```
Zum Schluss ersetze den letzten Test samt Klassenende:
```kotlin
    @Test
    fun `Löschen der Aktivität löscht auch das wartende Foto`() {
        waitingPhoto(7)
        val viewModel = ActivityDetailViewModel(Api(), id = 7, noPhoto, pending)

        viewModel.delete()

        assertTrue(viewModel.state.value.deleted)
        assertFalse(pending.has(7))
    }
}
```
durch:
```kotlin
    @Test
    fun `Löschen der Aktivität löscht auch das wartende Foto`() {
        waitingPhoto(7)
        val viewModel = ActivityDetailViewModel(Api(), id = 7, noPhoto, pending)

        viewModel.delete()

        assertTrue(viewModel.state.value.deleted)
        assertFalse(pending.has(7))
    }

    @Test
    fun `Aktivität mit Strecke lädt die Strecke`() {
        val loaded = CompletableDeferred<RouteDto>()
        val api = object : Api() {
            override suspend fun activity(id: Long): ActivityDto = withRoute(id)
            override suspend fun route(id: Long): RouteDto {
                routeCalls += id
                return loaded.await()
            }
        }
        val viewModel = ActivityDetailViewModel(api, id = 7, noPhoto, pending)
        val whileLoading = viewModel.state.value

        loaded.complete(testRoute)

        assertEquals(UiState.Content(withRoute(7)), whileLoading.activity)
        assertEquals(UiState.Loading, whileLoading.route)
        assertEquals(UiState.Content(testRoute), viewModel.state.value.route)
        assertEquals(listOf(7L), api.routeCalls)
    }

    @Test
    fun `scheitert das Laden der Strecke, erscheint der Hinweis`() {
        val api = object : Api() {
            override suspend fun activity(id: Long): ActivityDto = withRoute(id)
            override suspend fun route(id: Long): RouteDto = throw IOException("offline")
        }
        val viewModel = ActivityDetailViewModel(api, id = 7, noPhoto, pending)

        val state = viewModel.state.value
        assertEquals(UiState.Error("Strecke konnte nicht geladen werden."), state.route)
        assertEquals(UiState.Content(withRoute(7)), state.activity)
        assertNull(state.error)
    }

    @Test
    fun `ohne Strecke wird nichts geladen`() {
        val api = Api()
        val viewModel = ActivityDetailViewModel(api, id = 7, noPhoto, pending)

        assertNull(viewModel.state.value.route)
        assertEquals(emptyList<Long>(), api.routeCalls)
    }
}
```
`CompletableDeferred` hält das Laden der Strecke an, so sieht der erste Test den Zwischenstand „Aktivität da, Strecke lädt“. Mit dem `UnconfinedTestDispatcher` der `MainDispatcherRule` läuft der Rest bei `complete` sofort weiter, wie in `RecordViewModelTest`.

- [ ] **Step 2: Tests ausführen, sie müssen scheitern**

Run (Wurzelordner): `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest --tests 'de.touchgrass.ui.map.RouteDataTest' --tests 'de.touchgrass.ui.map.MapDataTest' --tests 'de.touchgrass.ui.map.MapViewModelTest' --tests 'de.touchgrass.ui.activities.ActivityDetailViewModelTest'`
Expected: BUILD FAILED in `:app:compileDebugUnitTestKotlin`, Meldungen `Unresolved reference` für `lines`, `boundingBox`, `startPoint` und `endPoint` (`RouteDataTest.kt`), `sheetFacts` (`MapDataTest.kt`), `loadRoute`, `route` und `SheetRoute` (`MapViewModelTest.kt`) sowie `route` (`ActivityDetailViewModelTest.kt`). `testRoute` und `FakeSportApi.route` kennt der Compiler schon.

- [ ] **Step 3: Strecke laden und als starre Karte zeigen**

`app/src/main/java/de/touchgrass/ui/map/RouteMap.kt` neu. `routeState` macht aus jedem Fehler (Netz, 404, Serverfehler) den festen Hinweis, deshalb bleibt die Aktivität in Details und Fenster stehen. Die Karte setzt ihren Ausschnitt erst in `onMapLoadFinished`, läuft unter einem eigenen LifecycleOwner und nimmt über durchsichtige Flächen keine Berührungen an, außer in der Ecke mit dem „i“; jede dieser Begründungen steht einmal als Kommentar im Code. **Festlegung im Plan:** Hat eine Strecke keinen Punkt, zeigt `RouteSection` an ihrer Stelle nichts (das Backend lässt solche Strecken nicht zu). Die GeoJSON-Daten merkt sich die Karte mit `remember` je Strecke bzw. Punkt wie `ActivityMarkers`, damit MapLibre sie nicht bei jedem Neuzeichnen neu bekommt.
```kotlin
package de.touchgrass.ui.map

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import de.touchgrass.data.ApiException
import de.touchgrass.data.SportApi
import de.touchgrass.data.apiCall
import de.touchgrass.data.dto.RouteDto
import de.touchgrass.ui.UiState
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.camera.rememberCameraState
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.expressions.value.LineCap
import org.maplibre.compose.expressions.value.LineJoin
import org.maplibre.compose.layers.CircleLayer
import org.maplibre.compose.layers.LineLayer
import org.maplibre.compose.map.GestureOptions
import org.maplibre.compose.map.MapOptions
import org.maplibre.compose.map.MaplibreMap
import org.maplibre.compose.map.RenderOptions
import org.maplibre.compose.sources.GeoJsonData
import org.maplibre.compose.sources.rememberGeoJsonSource
import org.maplibre.compose.style.BaseStyle
import org.maplibre.spatialk.geojson.BoundingBox
import org.maplibre.spatialk.geojson.Feature
import org.maplibre.spatialk.geojson.FeatureCollection
import org.maplibre.spatialk.geojson.LineString
import org.maplibre.spatialk.geojson.Point
import org.maplibre.spatialk.geojson.Position

const val ROUTE_FAILED = "Strecke konnte nicht geladen werden."

suspend fun SportApi.routeState(id: Long): UiState<RouteDto> =
    try {
        UiState.Content(apiCall { route(id) })
    } catch (e: ApiException) {
        UiState.Error(ROUTE_FAILED)
    }

fun RouteDto.lines(): FeatureCollection<LineString, JsonObject?> =
    FeatureCollection(
        segments.filter { it.size >= 2 }.map { segment ->
            Feature(geometry = LineString(segment.map { Position(longitude = it[1], latitude = it[0]) }), properties = null)
        }
    )

fun RouteDto.boundingBox(): BoundingBox? {
    val points = segments.flatten()
    if (points.isEmpty()) return null
    return BoundingBox(
        west = points.minOf { it[1] },
        south = points.minOf { it[0] },
        east = points.maxOf { it[1] },
        north = points.maxOf { it[0] },
    )
}

fun RouteDto.startPoint(): GeoPoint? = segments.firstOrNull { it.isNotEmpty() }?.first()?.let { GeoPoint(it[0], it[1]) }

fun RouteDto.endPoint(): GeoPoint? = segments.lastOrNull { it.isNotEmpty() }?.last()?.let { GeoPoint(it[0], it[1]) }

@Composable
fun RouteSection(route: UiState<RouteDto>?) {
    when (route) {
        null -> {}
        UiState.Loading -> Box(Modifier.fillMaxWidth().aspectRatio(4f / 3f).background(MaterialTheme.colorScheme.surfaceVariant))
        is UiState.Error -> Text(route.message, color = MaterialTheme.colorScheme.error)
        is UiState.Content -> RouteMap(route.data)
    }
}

private class MapLifecycle : LifecycleOwner {
    val registry = LifecycleRegistry(this)
    override val lifecycle: Lifecycle get() = registry
}

@Composable
private fun RouteMap(route: RouteDto) {
    val bounds = route.boundingBox() ?: return
    val start = route.startPoint() ?: return
    val end = route.endPoint() ?: return
    val scope = rememberCoroutineScope()
    val cameraState = rememberCameraState(firstPosition = CameraPosition(target = start.toPosition(), zoom = 14.0))
    val color = MaterialTheme.colorScheme.primary
    val lineData = remember(route) { GeoJsonData.Features(route.lines()) }
    val startData = remember(start) { GeoJsonData.Features(Point(start.toPosition())) }
    val endData = remember(end) { GeoJsonData.Features(Point(end.toPosition())) }
    val parent = LocalLifecycleOwner.current.lifecycle
    val mapLifecycle = remember { MapLifecycle() }
    DisposableEffect(parent) {
        val follow = LifecycleEventObserver { _, event ->
            if (mapLifecycle.registry.currentState != Lifecycle.State.DESTROYED) mapLifecycle.registry.handleLifecycleEvent(event)
        }
        parent.addObserver(follow)
        onDispose { parent.removeObserver(follow) }
    }
    CompositionLocalProvider(LocalLifecycleOwner provides mapLifecycle) {
        Box(Modifier.fillMaxWidth().aspectRatio(4f / 3f)) {
            MaplibreMap(
                modifier = Modifier.matchParentSize(),
                baseStyle = BaseStyle.Uri(MAP_STYLE_URL),
                cameraState = cameraState,
                options = MapOptions(
                    renderOptions = RenderOptions(renderMode = RenderOptions.RenderMode.TextureView),
                    gestureOptions = GestureOptions.AllDisabled,
                ),
                // Der Ausschnitt kommt erst nach dem Laden, weil newLatLngBounds die Größe der Karte braucht.
                onMapLoadFinished = { scope.launch { cameraState.animateTo(boundingBox = bounds, padding = PaddingValues(24.dp)) } },
            ) {
                LineLayer(
                    id = "route-line",
                    source = rememberGeoJsonSource(lineData),
                    color = const(color),
                    width = const(4.dp),
                    cap = const(LineCap.Round),
                    join = const(LineJoin.Round),
                )
                CircleLayer(
                    id = "route-start",
                    source = rememberGeoJsonSource(startData),
                    color = const(Color.White),
                    radius = const(6.dp),
                    strokeColor = const(color),
                    strokeWidth = const(3.dp),
                )
                CircleLayer(
                    id = "route-end",
                    source = rememberGeoJsonSource(endData),
                    color = const(color),
                    radius = const(6.dp),
                    strokeColor = const(Color.White),
                    strokeWidth = const(2.dp),
                )
            }
            // Beim Start verbietet MapLibre den Eltern das Abfangen, die erste Wischgeste ginge an die starre Karte statt an Details oder Fenster. Die leeren Flächen nehmen der Karte die Berührungen ab, ohne sie zu verbrauchen; frei bleibt die Ecke mit dem „i“ der Quellenangabe.
            Box(Modifier.matchParentSize().padding(bottom = 48.dp).pointerInput(Unit) {})
            Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(48.dp).padding(end = 48.dp).pointerInput(Unit) {})
        }
    }
    // MapLibre Compose gibt eine Karte nur bei ON_DESTROY ihres LifecycleOwner frei; im Fenster ist das die weiterlaufende Activity. Effekte enden in umgekehrter Reihenfolge, die Karte hört dieses Ende also noch.
    DisposableEffect(mapLifecycle) {
        onDispose {
            if (mapLifecycle.registry.currentState.isAtLeast(Lifecycle.State.CREATED)) {
                mapLifecycle.registry.currentState = Lifecycle.State.DESTROYED
            }
        }
    }
}
```
Nachgesehen in den Quellen von MapLibre Compose 0.12.1 und spatialk 0.6.1: `LineLayer(id, source, …, color, …, width, …, cap: Expression<LineCap>, join: Expression<LineJoin>, …)` mit `const(LineCap.Round)` über `fun <T : EnumValue<T>> const(value: T)`; `CameraState.animateTo(boundingBox: BoundingBox, bearing = 0.0, tilt = 0.0, padding: PaddingValues = PaddingValues(0.dp), duration = 300.milliseconds)` wartet auf die Karte und nutzt auf Android `newLatLngBounds`; `MaplibreMap(…, options: MapOptions, …, onMapLoadFinished: () -> Unit, content)`; `GestureOptions.AllDisabled`; `BoundingBox(west, south, east, north)`; `LineString(coordinates: List<Position>)` verlangt mindestens 2 Positionen, deshalb filtert `lines()` kürzere Abschnitte heraus. Für `FeatureCollection` ohne Eigenschaften wählt der GeoJSON-Serializer `JsonObject.serializer().nullable`, das prüft der JSON-Teil von `RouteDataTest`. `RouteMap.kt` enthält nichts, was im JVM-Test Android braucht: `routeState` und die Geometrie laufen in den Tests, die Composables nicht.

Die Karte läuft unter einem eigenen LifecycleOwner, der dem umgebenden folgt und endet, sobald die Karte verschwindet; so ruft MapLibre Compose auch im Fenster und beim Verlassen der Details `onDestroy` der MapView auf. MapLibre Compose meldet sich bei `androidx.lifecycle.compose.LocalLifecycleOwner` an und gibt die Karte nur bei `ON_DESTROY` frei; verlässt sie die Komposition, entfernt es nur seinen Beobachter. Im Fenster ist der umgebende Owner die Activity, die weiterläuft, in den Details der Eintrag der Navigation, der erst nach dem Entfernen des Inhalts endet. Ohne eigenen Owner bliebe für jedes Fenster ein Thread „TextureViewRenderer“ mit Karte und Context im Speicher. Das abschließende `DisposableEffect` muss hinter der Karte stehen: Compose beendet Effekte in umgekehrter Reihenfolge, die Karte hört `ON_DESTROY` also noch. `rememberLifecycleOwner()` aus lifecycle 2.11 taugt nicht, weil sein Ende erst nach dem Entfernen des MapLibre-Beobachters käme. Die Prüfungen auf `DESTROYED` und `CREATED` verhindern Übergänge, die `LifecycleRegistry` ablehnt.

Über der Karte liegen zwei durchsichtige Flächen mit `pointerInput(Unit) {}`, zusammen über allem außer der Ecke unten rechts (48 dp). Compose prüft Geschwister von oben nach unten und hört beim ersten Treffer auf, der nicht teilt; die Karte bekommt keine Berührungen, Details und Fenster bekommen sie unverbraucht. So scrollen die Details und das Karten-Fenster lässt sich ziehen, auch beim Wischen über der Karte. `matchParentSize()` und `align()` gehören zum `BoxScope` und brauchen keinen Import; `padding` vor `pointerInput` verkleinert die Fläche, die Berührungen annimmt. Logo (unten links) und Maßstab (oben links) bleiben sichtbar und waren nie bedienbar. Das „i“ (unten rechts, 8 dp Rand, `OrnamentOptions` von MapLibre Compose) liegt in der freien Ecke und öffnet weiter die Quellenangabe. Nur eine Wischgeste, die genau dort beginnt, geht an die Karte. `MaplibreMap` hängt selbst `fillMaxSize()` an, in der `Box` füllt die Karte also den Rahmen 4:3.

- [ ] **Step 4: Angaben im Karten-Fenster**

In `app/src/main/java/de/touchgrass/ui/map/Markers.kt` ersetze:
```kotlin
import de.touchgrass.data.dto.ActivityDto
import kotlinx.serialization.json.JsonObject
```
durch:
```kotlin
import de.touchgrass.data.dto.ActivityDto
import de.touchgrass.ui.activities.formatKm
import de.touchgrass.ui.activities.stepsLabel
import kotlinx.serialization.json.JsonObject
```
und:
```kotlin
fun ActivityDto.ownerLabel(): String = when {
    mine -> "von dir"
    friend -> "von $username · 👥 Freund"
    else -> "von $username"
}
```
durch:
```kotlin
fun ActivityDto.ownerLabel(): String = when {
    mine -> "von dir"
    friend -> "von $username · 👥 Freund"
    else -> "von $username"
}

fun ActivityDto.sheetFacts(): String =
    listOfNotNull("$durationMin Minuten", distanceM?.let { formatKm(it, 2) }, steps?.let(::stepsLabel), "~$caloriesKcal kcal").joinToString(" · ")
```
Fehlende Teile fallen weg, ohne Strecke und Schritte bleibt es bei „45 Minuten · ~480 kcal“ wie bisher.

- [ ] **Step 5: MapViewModel lädt die Strecke des Fensters**

In `app/src/main/java/de/touchgrass/ui/map/MapViewModel.kt` ersetze:
```kotlin
import de.touchgrass.data.dto.ActivityDto
import de.touchgrass.data.dto.SportDto
```
durch:
```kotlin
import de.touchgrass.data.dto.ActivityDto
import de.touchgrass.data.dto.RouteDto
import de.touchgrass.data.dto.SportDto
```
dann:
```kotlin
data class MapContent(val activities: List<ActivityDto>, val sports: List<SportDto>)

class MapViewModel(private val api: SportApi) : ViewModel() {
    private val _state = MutableStateFlow<UiState<MapContent>>(UiState.Loading)
    val state: StateFlow<UiState<MapContent>> = _state.asStateFlow()
```
durch:
```kotlin
data class MapContent(val activities: List<ActivityDto>, val sports: List<SportDto>)

data class SheetRoute(val activityId: Long, val route: UiState<RouteDto>)

class MapViewModel(private val api: SportApi) : ViewModel() {
    private val _state = MutableStateFlow<UiState<MapContent>>(UiState.Loading)
    val state: StateFlow<UiState<MapContent>> = _state.asStateFlow()

    private val _route = MutableStateFlow<SheetRoute?>(null)
    val route: StateFlow<SheetRoute?> = _route.asStateFlow()
```
und das Ende der Klasse:
```kotlin
            } catch (e: ApiException) {
                UiState.Error(e.message)
            }
        }
    }
}
```
durch:
```kotlin
            } catch (e: ApiException) {
                UiState.Error(e.message)
            }
        }
    }

    fun loadRoute(activityId: Long) {
        _route.value = SheetRoute(activityId, UiState.Loading)
        viewModelScope.launch {
            val result = api.routeState(activityId)
            if (_route.value?.activityId == activityId) _route.value = SheetRoute(activityId, result)
        }
    }
}
```
`routeState` liegt im selben Paket. **Festlegung im Plan:** Das ViewModel merkt sich geladene Strecken nicht; tippt man denselben Marker erneut an, lädt das Fenster die Strecke neu.

- [ ] **Step 6: Details laden die Strecke**

In `app/src/main/java/de/touchgrass/ui/activities/ActivityDetailViewModel.kt` ersetze:
```kotlin
import de.touchgrass.data.dto.ActivityDto
import de.touchgrass.data.dto.SportDto
import de.touchgrass.ui.UiState
import de.touchgrass.ui.photo.PhotoException
```
durch:
```kotlin
import de.touchgrass.data.dto.ActivityDto
import de.touchgrass.data.dto.RouteDto
import de.touchgrass.data.dto.SportDto
import de.touchgrass.ui.UiState
import de.touchgrass.ui.map.routeState
import de.touchgrass.ui.photo.PhotoException
```
dann:
```kotlin
    val deleted: Boolean = false,
    val error: String? = null,
)
```
durch:
```kotlin
    val deleted: Boolean = false,
    val error: String? = null,
    val route: UiState<RouteDto>? = null,
)
```
und in `load()`:
```kotlin
                val activity = apiCall { api.activity(id) }
                _state.update { it.copy(sports = sports, activity = UiState.Content(activity), photoPending = pending.has(id)) }
```
durch:
```kotlin
                val activity = apiCall { api.activity(id) }
                _state.update {
                    it.copy(
                        sports = sports,
                        activity = UiState.Content(activity),
                        photoPending = pending.has(id),
                        route = if (activity.hasRoute) UiState.Loading else null,
                    )
                }
                if (activity.hasRoute) {
                    val route = api.routeState(id)
                    _state.update { it.copy(route = route) }
                }
```
`routeState` wirft keine `ApiException`, ein Fehler beim Laden der Strecke landet also nur in `route` und ändert weder `activity` noch `error`. Fotowechsel (`changePhoto`) kopieren den Zustand und lassen `route` stehen. Für die Strecke gibt es kein „Erneut versuchen“.

- [ ] **Step 7: Tests ausführen**

Run (Wurzelordner): `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest --tests 'de.touchgrass.ui.map.RouteDataTest' --tests 'de.touchgrass.ui.map.MapDataTest' --tests 'de.touchgrass.ui.map.MapViewModelTest' --tests 'de.touchgrass.ui.activities.ActivityDetailViewModelTest'`
Expected: keine Ausgabe. Unter `app\build\test-results\testDebugUnitTest\` melden `TEST-de.touchgrass.ui.map.RouteDataTest.xml` `tests="2"`, `TEST-de.touchgrass.ui.map.MapDataTest.xml` `tests="6"`, `TEST-de.touchgrass.ui.map.MapViewModelTest.xml` `tests="4"` und `TEST-de.touchgrass.ui.activities.ActivityDetailViewModelTest.xml` `tests="16"`, jeweils mit `failures="0" errors="0"`.

- [ ] **Step 8: Strecke und Werte in den Details**

In `app/src/main/java/de/touchgrass/ui/activities/ActivityDetailScreen.kt` ersetze:
```kotlin
import de.touchgrass.ui.components.LoadingIndicator
import de.touchgrass.ui.photo.PhotoPickers
```
durch:
```kotlin
import de.touchgrass.ui.components.LoadingIndicator
import de.touchgrass.ui.map.RouteSection
import de.touchgrass.ui.photo.PhotoPickers
```
und:
```kotlin
                ActivityPhoto(activity)
                Text(state.sports.labelFor(activity.sportCode), style = MaterialTheme.typography.headlineMedium)
                Text(activity.startedAtLabel())
                Text("${activity.durationMin} Minuten")
                Text("~${activity.caloriesKcal} kcal (geschätzt)")
```
durch:
```kotlin
                ActivityPhoto(activity)
                RouteSection(state.route)
                Text(state.sports.labelFor(activity.sportCode), style = MaterialTheme.typography.headlineMedium)
                Text(activity.startedAtLabel())
                Text("${activity.durationMin} Minuten")
                activity.distanceM?.let { Text(formatKm(it, 2)) }
                activity.steps?.let { Text(stepsLabel(it)) }
                Text("~${activity.caloriesKcal} kcal (geschätzt)")
```
`formatKm` und `stepsLabel` stehen im selben Paket (`ActivityFormat.kt`). Ohne Strecke ist `state.route` `null`, dann erscheint weder Fläche noch Karte; `Arrangement.spacedBy` lässt dafür keinen Abstand.

- [ ] **Step 9: Strecke im Karten-Fenster**

In `app/src/main/java/de/touchgrass/ui/map/MapScreen.kt` ersetze:
```kotlin
import de.touchgrass.data.dto.ActivityDto
import de.touchgrass.data.dto.SportDto
```
durch:
```kotlin
import de.touchgrass.data.dto.ActivityDto
import de.touchgrass.data.dto.RouteDto
import de.touchgrass.data.dto.SportDto
```
dann in `MapScreen`:
```kotlin
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refresh() }
```
durch:
```kotlin
    val state by viewModel.state.collectAsStateWithLifecycle()
    val route by viewModel.route.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refresh() }
```
und:
```kotlin
        is UiState.Content -> ActivityMap(s.data)
```
durch:
```kotlin
        is UiState.Content -> ActivityMap(s.data, route, viewModel::loadRoute)
```
In `ActivityMap` ersetze die Zeile:
```kotlin
private fun ActivityMap(content: MapContent) {
```
durch:
```kotlin
private fun ActivityMap(content: MapContent, route: SheetRoute?, onLoadRoute: (Long) -> Unit) {
```
und:
```kotlin
    selected?.let { ActivitySheet(it, content.sports, onDismiss = { selected = null }) }
```
durch:
```kotlin
    selected?.let { activity ->
        LaunchedEffect(activity.id) { if (activity.hasRoute) onLoadRoute(activity.id) }
        val sheetRoute = if (activity.hasRoute) route?.takeIf { it.activityId == activity.id }?.route ?: UiState.Loading else null
        ActivitySheet(activity, content.sports, sheetRoute, onDismiss = { selected = null })
    }
```
Zum Schluss die ganze Funktion `ActivitySheet` mit ihren beiden Annotationen:
```kotlin
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActivitySheet(activity: ActivityDto, sports: List<SportDto>, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ActivityPhoto(activity)
            Text(sports.labelFor(activity.sportCode), style = MaterialTheme.typography.headlineSmall)
            Text(activity.ownerLabel())
            Text(activity.startedAtLabel())
            Text("${activity.durationMin} Minuten · ~${activity.caloriesKcal} kcal")
            activity.description?.let { Text("„$it“") }
        }
    }
}
```
ersetzen durch:
```kotlin
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActivitySheet(activity: ActivityDto, sports: List<SportDto>, route: UiState<RouteDto>?, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ActivityPhoto(activity)
            RouteSection(route)
            Text(sports.labelFor(activity.sportCode), style = MaterialTheme.typography.headlineSmall)
            Text(activity.ownerLabel())
            Text(activity.startedAtLabel())
            Text(activity.sheetFacts())
            activity.description?.let { Text("„$it“") }
        }
    }
}
```
Bis das Ergebnis zur angetippten Aktivität da ist, zeigt das Fenster die graue Fläche, auch wenn `route` noch zu einer früher angetippten Aktivität gehört. `SheetRoute`, `RouteSection` und `sheetFacts` liegen im selben Paket. Einen anderen Marker kann man erst antippen, wenn das Fenster zu ist (der Scrim des `ModalBottomSheet` deckt die Hauptkarte ab), deshalb bekommt jede angetippte Aktivität eine neue Karte im Fenster.

- [ ] **Step 10: Alle Tests ausführen**

Run (Wurzelordner): `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest`
Expected: keine Ausgabe, 193 Tests (185 nach Task 8, dazu 2 in `RouteDataTest`, 3 in `ActivityDetailViewModelTest`, 2 in `MapViewModelTest`, 1 in `MapDataTest`). In keiner `TEST-*.xml` unter `app\build\test-results\testDebugUnitTest\` stehen `failures` oder `errors` über 0.

- [ ] **Step 11: Build und Lint**

Run (Wurzelordner): `.\gradlew.bat --no-daemon -q assembleDebug :app:lintDebug`
Expected: keine Ausgabe, Build erfolgreich. `app\build\reports\lint-results-debug.html` meldet 0 Fehler (Warnungen dürfen dazukommen).

- [ ] **Step 12: Prüfung von Hand**

Karte, Details und Fenster laufen in keinem JVM-Test. Abschnitt „9. Strecke und Schritte“ der Testcheckliste und die Prüfungen von Hand in der Übergabe aus Task 11 prüfen sie nach dem Push auf beiden Handys, die Strecke auch am Emulator mit abgespielter Route (Extended Controls → Location → Routes):
- Details einer eigenen Aktivität mit Strecke: unter dem Foto (ohne Foto ganz oben) kurz eine graue Fläche im Rahmen 4:3, dann im selben Rahmen die Karte. Die Linie ist 4 dp breit in der Hauptfarbe der App, mit runden Enden. Der Start ist ein weißer Punkt mit Rand in der Hauptfarbe, das Ziel ein Punkt in der Hauptfarbe mit weißem Rand. Der Ausschnitt zeigt die ganze Strecke mit etwas Rand. Nach einer Pause sind die Abschnitte nicht verbunden.
- Wischen, Zoomen mit zwei Fingern und Doppeltippen bewegen die Karte nicht. Wischen über der Karte scrollt die Details bzw. zieht das Karten-Fenster, auch beim ersten Mal, die Karte bewegt sich nicht. Das „i“ unten rechts öffnet die Quellenangabe. Beim Scrollen der Details wandert die Karte mit.
- Direkt unter „… Minuten“ stehen die Distanz mit zwei Nachkommastellen („2,43 km“) und die Schritte („3.120 Schritte“). Eine nachgetragene Aktivität zeigt weder Karte noch Distanz oder Schritte.
- Karten-Fenster: Foto, dieselbe starre Karte, dann Sportart, Person, Startzeit und „45 Minuten · 2,43 km · 3.120 Schritte · ~480 kcal“ (mit den Werten der Aktivität). Auf dem zweiten Handy erscheint die Strecke bei „👥 Freunde“ für einen Freund und bei „🌎 Öffentlich“ für alle.
- Hauptkarte öffnen, dann den Flugmodus einschalten und einen Marker mit Strecke antippen: Im Fenster steht „Strecke konnte nicht geladen werden.“ in der Fehlerfarbe, die Angaben darunter stehen trotzdem da.
- Das Fenster eines Markers mit Strecke fünfmal öffnen und schließen, dann fünfmal Details mit Strecke öffnen und verlassen: Im Profiler von Android Studio (Threads) bleibt höchstens ein Thread „TextureViewRenderer“.

- [ ] **Step 13: Projekttagebuch**

In `docs/projektdoku/projekttagebuch.md` diesen Punkt als letzte Zeile unter den Abschnitt des Arbeitstags (`## TT.MM.JJJJ – …`) setzen. Nennt die Überschrift M9 noch nicht, `, M9 Strecke und Schritte` anhängen. Gibt es für den Arbeitstag noch keinen Abschnitt, zuerst am Dateiende nach einer Leerzeile `## [Datum des Arbeitstags] – M9 Strecke und Schritte` anlegen (Datum als `TT.MM.JJJJ`) und den Punkt darunter setzen:
```markdown
- **M9 Strecke und Schritte, App – Strecke in Details und Karten-Fenster:** Details und das Fenster eines angetippten Markers laden die Strecke nach, wenn die Aktivität eine hat, und zeigen sie unter dem Foto auf einer starren Karte im Rahmen 4:3: Linie in der Hauptfarbe, Start als weißer und Ziel als farbiger Punkt, der Ausschnitt umfasst die ganze Strecke. Beim Laden steht dort eine graue Fläche, scheitert es, „Strecke konnte nicht geladen werden.“ Die Details nennen Distanz und Schritte unter den Minuten, das Fenster etwa „45 Minuten · 2,43 km · 3.120 Schritte · ~480 kcal“. App 193 Tests.
```

- [ ] **Step 14: Commit**

Im Wurzelordner:
```bash
git add app/src/main/java/de/touchgrass/ui/map/RouteMap.kt app/src/main/java/de/touchgrass/ui/map/Markers.kt app/src/main/java/de/touchgrass/ui/map/MapViewModel.kt app/src/main/java/de/touchgrass/ui/map/MapScreen.kt app/src/main/java/de/touchgrass/ui/activities/ActivityDetailViewModel.kt app/src/main/java/de/touchgrass/ui/activities/ActivityDetailScreen.kt app/src/test/java/de/touchgrass/testing/Fakes.kt app/src/test/java/de/touchgrass/ui/map/RouteDataTest.kt app/src/test/java/de/touchgrass/ui/map/MapDataTest.kt app/src/test/java/de/touchgrass/ui/map/MapViewModelTest.kt app/src/test/java/de/touchgrass/ui/activities/ActivityDetailViewModelTest.kt docs/projektdoku/projekttagebuch.md
git commit -m "App: Strecke in Details und Karten-Fenster" -m "Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
```

---

### Task 10: App – Verlauf, Statistik und Erfolge

**Files:**
- Modify: `app/src/main/java/de/touchgrass/ui/activities/ActivityFormat.kt`
- Modify: `app/src/main/java/de/touchgrass/ui/stats/StatsFormat.kt`, `app/src/main/java/de/touchgrass/ui/stats/ColumnChart.kt`, `app/src/main/java/de/touchgrass/ui/stats/StatsScreen.kt`
- Modify: `app/src/main/java/de/touchgrass/ui/achievements/AchievementsFormat.kt`
- Test: `app/src/test/java/de/touchgrass/ui/activities/ActivityFormatTest.kt`, `app/src/test/java/de/touchgrass/ui/stats/StatsFormatTest.kt`, `app/src/test/java/de/touchgrass/ui/achievements/AchievementsFormatTest.kt`
- Modify: `docs/projektdoku/projekttagebuch.md`

**Interfaces:**
- Consumes: aus Task 4 `fun formatKm(meters: Int, decimals: Int): String` und `fun formatCount(value: Int): String` (`de.touchgrass.ui.activities`, `ActivityFormat.kt`), `ActivityDto.distanceM: Int? = null`, `@Serializable data class WeekMetersDto(val weekStart: String, val meters: Int)`, `@Serializable data class WeekStepsDto(val weekStart: String, val steps: Int)`, `StatsDto.metersPerWeek: List<WeekMetersDto> = emptyList()`, `StatsDto.stepsPerWeek: List<WeekStepsDto> = emptyList()`. Vorhanden: `fun axisStep(max: Int): Double`, `fun weekLabel(weekStart: String): String`, `testActivity`, `testAchievement`.
- Produces: `fun ActivityDto.summary(): String` mit Distanz; `fun kmPerWeek(weeks: List<WeekMetersDto>): List<Double>` und `fun axisStep(values: List<Number>, decimals: Int): Double` in `StatsFormat.kt`; `@Composable fun ColumnChart(values: List<Number>, labels: List<String>, modifier: Modifier = Modifier, valueFormatter: CartesianValueFormatter = CartesianValueFormatter.decimal(), decimals: Int = 0)`; in `StatsScreen.kt` `@Composable private fun ChartSection(title: String, values: List<Number>, labels: List<String>, empty: String = "Noch keine Daten. Trag eine Aktivität ein, dann erscheint hier ein Diagramm.", valueFormatter: CartesianValueFormatter = CartesianValueFormatter.decimal(), decimals: Int = 0)` und die Diagramme „Kilometer pro Woche“ und „Schritte pro Woche“; `fun AchievementDto.progressLabel(): String` mit Tausenderpunkt.
- Neue Tests: `ActivityFormatTest` +1 (6 → 7), `StatsFormatTest` +1 (4 → 5), `AchievementsFormatTest` +1 (6 → 7). App 193 → 196, Backend bleibt bei 159.

Die Aufgabe baut auf dem Stand nach Task 9 auf. `CartesianValueFormatter` steht nur in `ColumnChart.kt` und `StatsScreen.kt`, die kein JVM-Test lädt (sein Companion legt einen `android.util.LruCache` an); `StatsFormat.kt` bleibt ohne Vico. Die zehn Achievement-Karten kommen ohne Änderung an der App, weil die App alle Achievements anzeigt, die das Backend liefert.

- [ ] **Step 1: Tests schreiben**

In `app/src/test/java/de/touchgrass/ui/activities/ActivityFormatTest.kt` ersetze:
```kotlin
        assertEquals("45 min · ~480 kcal · 75 Punkte", activity.summary())
    }
```
durch:
```kotlin
        assertEquals("45 min · ~480 kcal · 75 Punkte", activity.summary())
    }

    @Test
    fun `Verlauf nennt die Distanz mit einer Nachkommastelle, ohne Schritte`() {
        val tracked = testActivity().copy(distanceM = 2430, steps = 3120, hasRoute = true)

        assertEquals("45 min · 2,4 km · ~480 kcal · 75 Punkte", tracked.summary())
        assertEquals("45 min · ~480 kcal · 75 Punkte", testActivity().copy(steps = 3120).summary())
    }
```

In `app/src/test/java/de/touchgrass/ui/achievements/AchievementsFormatTest.kt` ersetze:
```kotlin
        assertEquals("7 / 10", testAchievement(code = "RUNNER_10", progress = 7, threshold = 10, unlockedAt = null).progressLabel())
    }
```
durch:
```kotlin
        assertEquals("7 / 10", testAchievement(code = "RUNNER_10", progress = 7, threshold = 10, unlockedAt = null).progressLabel())
    }

    @Test
    fun `Fortschritt mit Tausenderpunkt`() {
        assertEquals("3.120 / 10.000", testAchievement(code = "STEPS_10000", progress = 3120, threshold = 10000, unlockedAt = null).progressLabel())
        assertEquals("561 / 1.000", testAchievement(code = "KCAL_1000", progress = 561, threshold = 1000, unlockedAt = null).progressLabel())
        assertEquals("7 / 10", testAchievement(code = "RUNNER_10", progress = 7, threshold = 10, unlockedAt = null).progressLabel())
    }
```

In `app/src/test/java/de/touchgrass/ui/stats/StatsFormatTest.kt` ersetze:
```kotlin
import de.touchgrass.data.dto.WeekSummaryDto
```
durch:
```kotlin
import de.touchgrass.data.dto.WeekMetersDto
import de.touchgrass.data.dto.WeekSummaryDto
```
und das Ende der Klasse:
```kotlin
        assertEquals(500.0, axisStep(1420), 0.0)
    }
}
```
durch:
```kotlin
        assertEquals(500.0, axisStep(1420), 0.0)
    }

    @Test
    fun `Kilometer pro Woche mit einer Nachkommastelle`() {
        val weeks = listOf(2430, 2450, 0, 12346, 49, 50).map { WeekMetersDto("2026-10-05", it) }

        assertEquals(listOf(2.4, 2.5, 0.0, 12.3, 0.0, 0.1), kmPerWeek(weeks))
        assertEquals(0.1, axisStep(listOf(0.0, 0.4), 1), 1e-9)
        assertEquals(0.5, axisStep(listOf(1.5), 1), 1e-9)
        assertEquals(1.0, axisStep(listOf(2.4), 1), 1e-9)
        assertEquals(5.0, axisStep(listOf(12.3), 1), 1e-9)
        assertEquals(50.0, axisStep(listOf(0, 156), 0), 0.0)
    }
}
```
Die Werte 49 und 50 prüfen die kaufmännische Rundung an der Grenze, wie bei `formatKm(…, 1)`. `24 / 10.0` und die übrigen Quotienten ergeben genau die Literale `2.4`, `2.5`, `12.3` und `0.1`, weil die Division richtig rundet. Die Achsenschritte für Kilometer rechnen in Zehnteln: Bis 0,4 km ist der Schritt 0,1, sonst stünde unter 1 km nur „0,0“ an der Achse; 1,5 km ergeben 0,5, 2,4 km 1,0 und 12,3 km 5,0. Ganze Zahlen (`decimals = 0`) ergeben dieselben Schritte wie `axisStep(max)`.

- [ ] **Step 2: Tests ausführen, sie müssen scheitern**

Run (Wurzelordner): `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest --tests 'de.touchgrass.ui.activities.ActivityFormatTest' --tests 'de.touchgrass.ui.stats.StatsFormatTest' --tests 'de.touchgrass.ui.achievements.AchievementsFormatTest'`
Expected: BUILD FAILED in `:app:compileDebugUnitTestKotlin` mit `Unresolved reference 'kmPerWeek'` in `StatsFormatTest.kt` sowie Fehlern bei den Aufrufen `axisStep(…, 1)` und `axisStep(…, 0)` (zu viele Argumente für `fun axisStep(max: Int): Double`).

- [ ] **Step 3: Kilometer pro Woche**

In `app/src/main/java/de/touchgrass/ui/stats/StatsFormat.kt` ersetze:
```kotlin
import de.touchgrass.data.dto.SportDto
import de.touchgrass.data.dto.WeekSummaryDto
```
durch:
```kotlin
import de.touchgrass.data.dto.SportDto
import de.touchgrass.data.dto.WeekMetersDto
import de.touchgrass.data.dto.WeekSummaryDto
```
dann:
```kotlin
import kotlin.math.floor
```
durch:
```kotlin
import kotlin.math.ceil
import kotlin.math.floor
```
und:
```kotlin
fun List<SportDto>.emojiFor(code: String): String = firstOrNull { it.code == code }?.emoji ?: code
```
durch:
```kotlin
fun List<SportDto>.emojiFor(code: String): String = firstOrNull { it.code == code }?.emoji ?: code

fun kmPerWeek(weeks: List<WeekMetersDto>): List<Double> = weeks.map { ((it.meters.toLong() + 50) / 100) / 10.0 }

// Kilometer rechnet die Achse in Zehnteln, sonst stünde unter 1 km nur „0,0“ da.
fun axisStep(values: List<Number>, decimals: Int): Double {
    val scale = 10.0.pow(decimals)
    return axisStep(values.maxOfOrNull { ceil(it.toDouble() * scale).toInt() } ?: 0) / scale
}
```
und den Kommentar über `axisStep(max: Int)`:
```kotlin
// Abstand der Achsenbeschriftung in runden Schritten (1, 2, 5, 10, 20, 50 …), damit keine Werte wie 0,5 erscheinen.
```
durch:
```kotlin
// Abstand der Achsenbeschriftung in runden Schritten (1, 2, 5, 10, 20, 50 …), damit bei ganzen Zahlen keine Werte wie 0,5 erscheinen.
```
Das Backend liefert ganze Meter, `kmPerWeek` rundet sie mit ganzen Zahlen kaufmännisch auf 100 m. Es rechnet als `Long`, weil eine gekappte Woche (`Int.MAX_VALUE`) plus 50 sonst negativ würde. `axisStep(values, decimals)` rechnet mit `decimals = 1` in Zehnteln; ganze Zahlen bleiben bei `axisStep(max)`. Aus den Werten von `kmPerWeek` (Vielfache von 0,1) macht `ceil(… * 10)` genau die Zehntel, ohne Rundungsfehler nach oben.

- [ ] **Step 4: Tests erneut ausführen, zwei scheitern noch**

Run (Wurzelordner): `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest --tests 'de.touchgrass.ui.activities.ActivityFormatTest' --tests 'de.touchgrass.ui.stats.StatsFormatTest' --tests 'de.touchgrass.ui.achievements.AchievementsFormatTest'`
Expected: BUILD FAILED mit `There were failing tests`. `TEST-de.touchgrass.ui.stats.StatsFormatTest.xml` meldet `tests="5" failures="0"`. `TEST-de.touchgrass.ui.activities.ActivityFormatTest.xml` meldet `tests="7" failures="1"`: In `Verlauf nennt die Distanz mit einer Nachkommastelle, ohne Schritte` fehlt „2,4 km · “. `TEST-de.touchgrass.ui.achievements.AchievementsFormatTest.xml` meldet `tests="7" failures="1"`: `Fortschritt mit Tausenderpunkt` bekommt „3120 / 10000“ statt „3.120 / 10.000“.

- [ ] **Step 5: Distanz im Verlauf, Fortschritt mit Tausenderpunkt**

In `app/src/main/java/de/touchgrass/ui/activities/ActivityFormat.kt` ersetze:
```kotlin
fun ActivityDto.summary(): String = "$durationMin min · ~$caloriesKcal kcal · $points Punkte"
```
durch:
```kotlin
fun ActivityDto.summary(): String =
    listOfNotNull("$durationMin min", distanceM?.let { formatKm(it, 1) }, "~$caloriesKcal kcal", "$points Punkte").joinToString(" · ")
```
`formatKm` steht seit Task 4 am Ende derselben Datei. Schritte nennt der Verlauf nicht.

In `app/src/main/java/de/touchgrass/ui/achievements/AchievementsFormat.kt` ersetze:
```kotlin
import de.touchgrass.ui.activities.formatDate
```
durch:
```kotlin
import de.touchgrass.ui.activities.formatCount
import de.touchgrass.ui.activities.formatDate
```
und:
```kotlin
    unlockedAt?.let { "Freigeschaltet am ${formatDate(OffsetDateTime.parse(it).toLocalDate())}" } ?: "$progress / $threshold"
```
durch:
```kotlin
    unlockedAt?.let { "Freigeschaltet am ${formatDate(OffsetDateTime.parse(it).toLocalDate())}" } ?: "${formatCount(progress)} / ${formatCount(threshold)}"
```
Das gilt für alle Achievements, also auch „561 / 1.000“ bei `KCAL_1000`.

- [ ] **Step 6: Tests ausführen**

Run (Wurzelordner): `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest --tests 'de.touchgrass.ui.activities.ActivityFormatTest' --tests 'de.touchgrass.ui.stats.StatsFormatTest' --tests 'de.touchgrass.ui.achievements.AchievementsFormatTest'`
Expected: keine Ausgabe. `TEST-de.touchgrass.ui.activities.ActivityFormatTest.xml` `tests="7"`, `TEST-de.touchgrass.ui.stats.StatsFormatTest.xml` `tests="5"`, `TEST-de.touchgrass.ui.achievements.AchievementsFormatTest.xml` `tests="7"`, jeweils `failures="0" errors="0"`.

- [ ] **Step 7: Diagramm mit Kommazahlen und eigenem Achsenformat**

In `app/src/main/java/de/touchgrass/ui/stats/ColumnChart.kt` ersetze:
```kotlin
import com.patrykandpatrick.vico.core.cartesian.data.ColumnCartesianLayerModel

@Composable
fun ColumnChart(values: List<Int>, labels: List<String>, modifier: Modifier = Modifier) {
    val model = remember(values) { CartesianChartModel(ColumnCartesianLayerModel.build { series(values) }) }
    val step = axisStep(values.maxOrNull() ?: 0)
```
durch:
```kotlin
import com.patrykandpatrick.vico.core.cartesian.data.ColumnCartesianLayerModel

@Composable
fun ColumnChart(
    values: List<Number>,
    labels: List<String>,
    modifier: Modifier = Modifier,
    valueFormatter: CartesianValueFormatter = CartesianValueFormatter.decimal(),
    decimals: Int = 0,
) {
    val model = remember(values) { CartesianChartModel(ColumnCartesianLayerModel.build { series(values) }) }
    val step = axisStep(values, decimals)
```
und:
```kotlin
                startAxis = VerticalAxis.rememberStart(itemPlacer = itemPlacer),
```
durch:
```kotlin
                startAxis = VerticalAxis.rememberStart(valueFormatter = valueFormatter, itemPlacer = itemPlacer),
```
Nachgesehen in Vico 2.3.6: `ColumnCartesianLayerModel.BuilderScope.series(y: Collection<Number>)`, `VerticalAxis.rememberStart(…, valueFormatter: CartesianValueFormatter = CartesianValueFormatter.Default, …, itemPlacer, …)` und `CartesianValueFormatter.decimal(decimalFormat: DecimalFormat = DecimalFormat("#.##;−#.##"))`. Der bisherige Standard `CartesianValueFormatter.Default` ist ein gemerktes `decimal()` mit `@RestrictTo`, deshalb steht `decimal()` als Standard da; Minuten, Aktivitäten und kcal sehen aus wie bisher. `decimal()` vergleicht über das `DecimalFormat`, `rememberStart` legt die Achse deshalb nicht bei jedem Neuzeichnen neu an. Mit `decimals = 1` sind auch Schritte 0,1, 0,2 oder 0,5 möglich; Minuten, Aktivitäten, kcal und Schritte bleiben bei ganzen Zahlen. Vico teilt den Bereich bis zum Höchstwert durch den Schritt und beschriftet nur dessen Vielfache, mit dem Schritt 1,0 stünde bei höchstens 0,4 km also nur „0,0“ an der Achse.

- [ ] **Step 8: Kilometer und Schritte pro Woche in der Statistik**

In `app/src/main/java/de/touchgrass/ui/stats/StatsScreen.kt` ersetze:
```kotlin
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.touchgrass.ui.UiState
import de.touchgrass.ui.components.LoadingIndicator
```
durch:
```kotlin
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.patrykandpatrick.vico.core.cartesian.data.CartesianValueFormatter
import de.touchgrass.ui.UiState
import de.touchgrass.ui.components.LoadingIndicator
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
```
dann das Ende von `StatsCharts`:
```kotlin
        values = stats.kcalPerMonth.map { it.kcal },
        labels = stats.kcalPerMonth.map { monthLabel(it.month) },
    )
}
```
durch:
```kotlin
        values = stats.kcalPerMonth.map { it.kcal },
        labels = stats.kcalPerMonth.map { monthLabel(it.month) },
    )
    ChartSection(
        title = "Kilometer pro Woche",
        values = kmPerWeek(stats.metersPerWeek),
        labels = stats.metersPerWeek.map { weekLabel(it.weekStart) },
        empty = "Noch keine Strecken.",
        valueFormatter = remember { CartesianValueFormatter.decimal(DecimalFormat("0.0", DecimalFormatSymbols(Locale.GERMANY))) },
        decimals = 1,
    )
    ChartSection(
        title = "Schritte pro Woche",
        values = stats.stepsPerWeek.map { it.steps },
        labels = stats.stepsPerWeek.map { weekLabel(it.weekStart) },
        empty = "Noch keine Schritte.",
        valueFormatter = remember { CartesianValueFormatter.decimal(DecimalFormat("#,##0", DecimalFormatSymbols(Locale.GERMANY))) },
    )
}
```
und die ganze Funktion `ChartSection`:
```kotlin
@Composable
private fun ChartSection(title: String, values: List<Int>, labels: List<String>) {
    Text(title, style = MaterialTheme.typography.titleMedium)
    if (values.none { it > 0 }) {
        Text("Noch keine Daten. Trag eine Aktivität ein, dann erscheint hier ein Diagramm.")
    } else {
        ColumnChart(values, labels)
    }
}
```
durch:
```kotlin
@Composable
private fun ChartSection(
    title: String,
    values: List<Number>,
    labels: List<String>,
    empty: String = "Noch keine Daten. Trag eine Aktivität ein, dann erscheint hier ein Diagramm.",
    valueFormatter: CartesianValueFormatter = CartesianValueFormatter.decimal(),
    decimals: Int = 0,
) {
    Text(title, style = MaterialTheme.typography.titleMedium)
    if (values.none { it.toDouble() > 0 }) {
        Text(empty)
    } else {
        ColumnChart(values, labels, valueFormatter = valueFormatter, decimals = decimals)
    }
}
```
Die Achse für Kilometer zeigt „2,0“, die für Schritte „15.000“. **Festlegung im Plan:** Die Beschriftung „KW nn“ der beiden neuen Diagramme kommt aus deren eigenen Wochen (`weekStart`); laut `docs/api.md` sind es dieselben 8 Wochen wie bei „Minuten pro Woche“. Antwortet noch ein Backend ohne die neuen Felder, sind beide Listen leer und es stehen die Leertexte da. Wochen unter 50 m ergeben 0,0 km und zählen für den Leertext nicht.

- [ ] **Step 9: Alle Tests ausführen**

Run (Wurzelordner): `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest`
Expected: keine Ausgabe, 196 Tests (193 nach Task 9, dazu je 1 in `ActivityFormatTest`, `StatsFormatTest` und `AchievementsFormatTest`). In keiner `TEST-*.xml` unter `app\build\test-results\testDebugUnitTest\` stehen `failures` oder `errors` über 0.

- [ ] **Step 10: Build und Lint**

Run (Wurzelordner): `.\gradlew.bat --no-daemon -q assembleDebug :app:lintDebug`
Expected: keine Ausgabe, Build erfolgreich. `app\build\reports\lint-results-debug.html` meldet 0 Fehler (Warnungen dürfen dazukommen).

- [ ] **Step 11: Prüfung von Hand**

Diagramme und Listen laufen in keinem JVM-Test. Abschnitt „9. Strecke und Schritte“ und der Abschnitt mit den leeren Zuständen der Testcheckliste aus Task 11 prüfen nach dem Push:
- Verlauf: Ein Eintrag mit Strecke zeigt „45 min · 2,4 km · ~480 kcal · 75 Punkte“ (mit den Werten der Aktivität), ein Eintrag ohne Strecke wie bisher, Schritte nie.
- Statistik: Unter „kcal pro Monat (geschätzt)“ folgen „Kilometer pro Woche“ und „Schritte pro Woche“, beschriftet mit „KW nn“ wie „Minuten pro Woche“. Die Achse der Kilometer zeigt Werte wie „0,0“ und „5,0“, nach einem kurzen Spaziergang unter 1 km Werte wie „0,1“ bis „0,4“, die der Schritte Werte wie „2.000“ und „4.000“. Ein Konto ohne Strecke zeigt „Noch keine Strecken.“, eines ohne Schritte „Noch keine Schritte.“, die drei bisherigen Diagramme behalten ihren Leertext.
- Erfolge: zehn Achievement-Karten, der Fortschritt steht etwa als „3.120 / 10.000“ da.

- [ ] **Step 12: Projekttagebuch**

In `docs/projektdoku/projekttagebuch.md` diesen Punkt als letzte Zeile unter den Abschnitt des Arbeitstags (`## TT.MM.JJJJ – …`) setzen. Nennt die Überschrift M9 noch nicht, `, M9 Strecke und Schritte` anhängen. Gibt es für den Arbeitstag noch keinen Abschnitt, zuerst am Dateiende nach einer Leerzeile `## [Datum des Arbeitstags] – M9 Strecke und Schritte` anlegen (Datum als `TT.MM.JJJJ`) und den Punkt darunter setzen:
```markdown
- **M9 Strecke und Schritte, App – Verlauf, Statistik und Erfolge:** Der Verlauf nennt die Distanz mit einer Nachkommastelle, etwa „45 min · 2,4 km · ~480 kcal · 75 Punkte“, Schritte nicht. Die Statistik zeigt unter den bisherigen Diagrammen „Kilometer pro Woche“ und „Schritte pro Woche“ mit Achsen wie „2,0“ und „15.000“; ohne Daten steht dort „Noch keine Strecken.“ bzw. „Noch keine Schritte.“ Der Fortschritt der Achievements zeigt Zahlen ab 1000 mit Tausenderpunkt, etwa „3.120 / 10.000“. App 196 Tests.
```

- [ ] **Step 13: Commit**

Im Wurzelordner:
```bash
git add app/src/main/java/de/touchgrass/ui/activities/ActivityFormat.kt app/src/main/java/de/touchgrass/ui/stats/StatsFormat.kt app/src/main/java/de/touchgrass/ui/stats/ColumnChart.kt app/src/main/java/de/touchgrass/ui/stats/StatsScreen.kt app/src/main/java/de/touchgrass/ui/achievements/AchievementsFormat.kt app/src/test/java/de/touchgrass/ui/activities/ActivityFormatTest.kt app/src/test/java/de/touchgrass/ui/stats/StatsFormatTest.kt app/src/test/java/de/touchgrass/ui/achievements/AchievementsFormatTest.kt docs/projektdoku/projekttagebuch.md
git commit -m "App: Distanz im Verlauf, Kilometer und Schritte pro Woche, Fortschritt mit Tausenderpunkt" -m "Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
```

---

### Task 11: Doku und Abschluss

**Files:**
- Modify: `README.md` (Karte und Standort, Datenschutz mit Hinweis zu öffentlichen Strecken, neuer Abschnitt „Berechtigungen“, Bewusste Grenzen)
- Modify: `docs/testcheckliste.md` (Einleitung, Vorbereitung, Abschnitte 2, 4 und 5, neuer Abschnitt „9. Strecke und Schritte“, Umnummerierung, leere Zustände)
- Modify: `docs/superpowers/specs/2026-10-20-touchgrass-design.md` (Basisversion mit Strecke und Schritten)
- Modify: `docs/projektdoku/dokumentation.md`, `docs/uebergabe.md`, `docs/projektdoku/projekttagebuch.md`
- Test: keine neuen Tests, Gesamtlauf beider Testsuiten (Backend 159, App 205)

**Interfaces:**
- Consumes: Task 1 bis 10, die Nachbesserung M9 (Task 1 bis 4) und die Zusammenführung mit Michaels parallelem Laden (`f3f2a36`) sind umgesetzt und committet. Dieser Plan liegt committet unter `docs/superpowers/plans/2026-12-01-m9-strecke-schritte.md`, der Plan der Nachbesserung unter `docs/superpowers/plans/2026-12-02-m9-nachbesserung.md`. In die Testzahlen gehen ihre Testklassen ein, im Backend `de.touchgrass.SportRoutesTest`, `de.touchgrass.logic.AchievementRulesTest`, `de.touchgrass.activities.ActivityValidationTest`, `de.touchgrass.logic.RouteDistanceTest`, `de.touchgrass.RouteRoutesTest`, `de.touchgrass.RouteAccessTest`, `de.touchgrass.logic.StatisticsTest` und `de.touchgrass.StatsRoutesTest`, in der App `de.touchgrass.data.SportApiTest`, `de.touchgrass.ui.activities.ActivityFormatTest`, `de.touchgrass.data.TrackTest`, `de.touchgrass.data.TrackStoreTest`, `de.touchgrass.recording.RecorderTest`, `de.touchgrass.ui.record.TimerViewModelTest`, `de.touchgrass.ui.record.RecordingFormatTest`, `de.touchgrass.ui.record.RecordViewModelTest`, `de.touchgrass.ui.map.RouteDataTest`, `de.touchgrass.ui.activities.ActivityDetailViewModelTest`, `de.touchgrass.ui.map.MapViewModelTest`, `de.touchgrass.ui.map.MapDataTest`, `de.touchgrass.ui.stats.StatsFormatTest` und `de.touchgrass.ui.achievements.AchievementsFormatTest`, aus Michaels parallelem Laden zusätzlich `de.touchgrass.data.CachingSportApiTest`, `de.touchgrass.ui.activities.HistoryViewModelTest`, `de.touchgrass.ui.profile.ProfileViewModelTest` und `de.touchgrass.ui.stats.StatsViewModelTest`. Namen (`TrackStore`, `Recorder`, `RecordingService`, `track.json`, `activity_routes`, `distance_m`, `steps`, `tracks_route`, `counts_steps`, `TOTAL_DISTANCE_KM`, `TOTAL_STEPS`, `tracksRoute`, `countsSteps`, `route`, `distanceM`, `hasRoute`, `GET /api/activities/{id}/route`), Grenzen, Fehlermeldungen und UI-Texte wörtlich wie im Schnittstellenvertrag dieses Plans.
- Produces: keine Code-Schnittstellen. Der Abschnitt „9. Strecke und Schritte“ der Testcheckliste und die Prüfungen von Hand unter „Offene Punkte“ der Übergabe sind die Tests von Hand nach dem Push. Sie decken ab, was kein JVM-Test erreicht: `RecordingService`, `AndroidRecorder`, Benachrichtigung, Sensoren, Berechtigungen und die Karte in `RouteSection`. Die Logik dahinter prüfen die Tests aus Task 4 bis 10 (`Track`, `TrackStore`, `recordingParts`, `serviceTypes`, `recordingPermissions`, `recordingHints`, `routeState`, Geometrie der Strecke, Formate).

Diese Aufgabe ändert nur Doku. Jede zitierte alte Stelle kommt in ihrer Datei genau einmal vor, auch nach den Ersetzungen davor (alle 107 Ersetzungen dieser Aufgabe in ihrer Reihenfolge durchgespielt an einer Kopie der fünf Dateien im Stand `f3f2a36`). Task 1 bis 10 und die Nachbesserung ändern diese Dateien nicht, nur `docs/api.md`, Code und das Projekttagebuch. Michaels paralleles Laden hat im Hauptentwurf die Zeile „Laden“ der Tabelle „Android-App“ und einen Testpunkt der App ergänzt und in der Übergabe die Testzahl der App auf 160 gesetzt. Die alten Texte unten enthalten das schon, und keiner seiner Texte geht verloren: Die Zeile „Laden“ steht auch im neuen Text, nennt dort zusätzlich die Kennzeichen für Strecke und Schritte, sein Testpunkt bleibt unberührt, und die Testzahl ersetzt Step 9. Jede Änderung lässt sich mit dem Edit-Werkzeug umsetzen: alter Text aus dem ersten Block, neuer Text aus dem zweiten, in der Reihenfolge dieser Aufgabe. Findet das Edit-Werkzeug eine Stelle nicht, hat sich die Datei seit dem Stand `f3f2a36` geändert: dann die Stelle suchen und den neuen Text sinngemäß einsetzen. Der Hauptentwurf bleibt die Basisversion ohne Statusvermerke und ohne Historie.

Werte, die erst beim Ausführen feststehen, stehen als `<…>` im neuen Text und werden beim Einfügen ersetzt: `<Datum>`, `<n>` und `<Zeitraum>` aus Step 1, `<B-API>` bis `<A-Summe>` aus Step 8. Step 11 prüft, dass keiner übrig ist. Ist `<Datum>` der 01.12.2026, sind beim Kopf der Übergabe (Step 6) alter und neuer Text gleich. Diese Änderung entfällt dann.

- [ ] **Step 1: Werte des Arbeitstags bestimmen**

Run (PowerShell):
```powershell
$n = ((Get-Date).Date - [datetime]'2026-12-01').Days + 1
"Datum=$(Get-Date -Format 'dd.MM.yyyy')  n=$n  Zeitraum=$(if ($n -eq 1) { '01.12.' } else { '01.12. bis ' + (Get-Date -Format 'dd.MM.') })"
```
Expected am 01.12.2026: `Datum=01.12.2026  n=1  Zeitraum=01.12.`, am 02.12.2026: `Datum=02.12.2026  n=2  Zeitraum=01.12. bis 02.12.`

Dann den Push-Stand prüfen, denn das Team pusht von Hand und sagt es nicht immer an: `git log --oneline origin/master..HEAD`, `git log --oneline --merges origin/master..HEAD` und `git reflog show --date=iso refs/remotes/origin/master` ausführen und `https://touchgrass-backend-pfz7.onrender.com/api/health` aufrufen. Nennt die erste Liste alle Commits seit dem Plan dieses Meilensteins, also Task 1 bis 10 und die Nachbesserung, ist davon nichts gepusht, und die Texte dieser Aufgabe gelten wie geschrieben. Die Zusammenführung `f3f2a36` steht nicht darin, wenn der Befehl wie im Bash-Werkzeug über den rtk-Hook läuft, denn `rtk git log` zeigt bei einem Bereich keine Merge-Commits. `git log --oneline --merges origin/master..HEAD` nennt sie in jeder Shell, solange sie nicht gepusht ist. Michaels eigene Commits stehen in keiner der beiden Listen, sie sind schon in `origin/master`. Fehlen dort Commits, sind sie schon gepusht. Dann nennen „Offene Punkte“ und „Nächste Schritte“ der Übergabe (Step 6), der Punkt im Projekttagebuch (Step 10) und der Hinweis an den User (Step 13) statt „noch nicht gepusht“ den tatsächlichen Stand, etwa „bis `<Hash>` gepusht, `/api/health` nennt `<Hash>`“.

`<Datum>` ist das Datum des Arbeitstags, `<n>` die Zahl der Tage vom Plan am 01.12.2026 bis heute einschließlich (Länge des Balkens „M9 Strecke und Schritte“ in Abb. 3 der Projektdoku), `<Zeitraum>` der Eintrag in der Spalte „Datum“ der Erledigt-Tabelle in der Übergabe.

- [ ] **Step 2: README**

M9 bringt keine neue Bibliothek, und die README nennt ohnehin keine einzelnen. Neu sind die Datenschutz-Zeilen für Strecke, Schritte und den Zwischenspeicher, ein deutlicher Hinweis zu öffentlichen Strecken, ein Abschnitt „Berechtigungen“ mit Zweck und die Bewussten Grenzen aus den Entscheidungen: Lücken nach einem Neustart oder bei Akku „Eingeschränkt“ mit dem Tipp für Samsung, keine Strecke ohne genauen Standort (auch nicht bei ausgeschaltetem Standort, dann ohne Hinweis), keine Schritte ohne Sensor, höchstens 20.000 Punkte. Aus der Gesamtprüfung kommen drei dazu: Die Anmeldung kann während einer Aufzeichnung ablaufen, die Zahl der Strecken pro Konto ist nicht begrenzt, und eine neue Aktivität hat beim Anlegen keine Größengrenze. Die App zeigt zu öffentlichen Strecken keinen eigenen Hinweis. In `README.md`:

**„App starten“, Absatz „Karte und Standort“.** Ersetzen:
```markdown
**Karte und Standort:** Die Kartenbilder kommen von OpenFreeMap aus dem Internet, ohne Netz bleibt die Karte leer. Nach dem Standort fragt die App erst, wenn man „📍 Mein Standort“ oder im Formular „📍 Aktueller Standort“ antippt. Im Emulator stellt man den Standort unter **⋮ (Extended Controls) → Location** ein.
```
durch:
```markdown
**Karte und Standort:** Die Kartenbilder kommen von OpenFreeMap aus dem Internet, ohne Netz bleibt die Karte leer. Nach dem Standort fragt die App erst, wenn man „📍 Mein Standort“ oder im Formular „📍 Aktueller Standort“ antippt oder im Timer eine Sportart mit Strecke startet. Im Emulator stellt man den Standort unter **⋮ (Extended Controls) → Location** ein. Unter **Routes** spielt man dort eine Strecke ab, Schritte zählt nur ein echtes Handy.
```

**„Datenschutz“, Tabelle: drei Zeilen nach „Fotos zu Aktivitäten“.** Ersetzen:
```markdown
| Fotos zu Aktivitäten | Anzeige in Details, Verlauf und Karte | wer die Aktivität sehen darf |
| Freundschaften und Anfragen | Freunde-Funktion | die beiden Beteiligten |
```
durch:
```markdown
| Fotos zu Aktivitäten | Anzeige in Details, Verlauf und Karte | wer die Aktivität sehen darf |
| Strecke mit Distanz | Anzeige in Details und Karte, die Distanz auch in Verlauf, Statistik und Achievements | wer die Aktivität sehen darf |
| Schritte | Anzeige in Details und Karte, Statistik und Achievements | wer die Aktivität sehen darf |
| Zwischenspeicher der Aufzeichnung | Punkte und Schritte bis zum Speichern | nur die App auf dem Handy |
| Freundschaften und Anfragen | Freunde-Funktion | die beiden Beteiligten |
```

**„Datenschutz“, deutlicher Hinweis zu öffentlichen Strecken nach dem ersten Punkt.** Ersetzen:
```markdown
- Neue Aktivitäten sind privat. Auf der Karte sehen andere nur öffentliche Aktivitäten, Freunde zusätzlich die mit „👥 Freunde“.
```
durch:
```markdown
- Neue Aktivitäten sind privat. Auf der Karte sehen andere nur öffentliche Aktivitäten, Freunde zusätzlich die mit „👥 Freunde“.
- **Öffentliche Strecken sieht jeder:** Bei „🌎 Öffentlich“ sehen alle Nutzer im Fenster der Karte die ganze Strecke, auch Start und Ziel. Die liegen oft an der eigenen Wohnung. Wer das nicht will, wählt für Aktivitäten mit Strecke „🔒 Privat“ oder „👥 Freunde“.
```

**„Datenschutz“, zwei Punkte vor „Konto löschen“, das jetzt auch Strecken nennt.** Ersetzen:
```markdown
- „Konto löschen“ entfernt das Konto mit allen Aktivitäten samt Fotos, Achievements und Freundschaften (Recht auf Löschung). Die Datenbank löscht sie über `ON DELETE CASCADE` mit.
```
durch:
```markdown
- Strecke und Schritte zeichnet die App nur bei Sportarten auf, die dafür vorgesehen sind, und nur mit der nötigen Berechtigung (siehe „Berechtigungen“). Nachgetragene Aktivitäten haben nie Strecke oder Schritte. Wer eine Aktivität löscht, löscht auch ihre Strecke.
- Während der Aufzeichnung liegen Punkte und Schritte in einer Datei in der App, die nicht in die Datensicherung von Android kommt. Die App löscht sie nach dem Speichern, bei „Verwerfen“ und beim Abmelden. Abmelden beendet auch eine laufende Aufzeichnung, der Timer bleibt.
- „Konto löschen“ entfernt das Konto mit allen Aktivitäten samt Fotos und Strecken, Achievements und Freundschaften (Recht auf Löschung). Die Datenbank löscht sie über `ON DELETE CASCADE` mit.
```

**Neuer Abschnitt „Berechtigungen“ vor „Bewusste Grenzen“.** Ersetzen:
```markdown
## Bewusste Grenzen
```
durch:
```markdown
## Berechtigungen

| Berechtigung | Wozu | Wann fragt die App |
|---|---|---|
| Internet (`INTERNET`) | Backend und Kartenbilder | nie, Android erteilt sie bei der Installation |
| Netzwerk- und WLAN-Status (`ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`) | bringt die Kartenbibliothek MapLibre mit, sie prüft damit, ob eine Verbindung besteht | nie, Android erteilt sie bei der Installation |
| Standort, genau oder ungefähr (`ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`) | Ort einer Aktivität, eigener Standort auf der Karte, Strecke (nur mit genauem Standort) | beim Antippen von „📍 Mein Standort“ oder „📍 Aktueller Standort“ und beim Start einer Sportart mit Strecke |
| Körperliche Aktivität (`ACTIVITY_RECOGNITION`) | Schritte zählen | ab Android 10 beim Start einer Sportart mit Schritten, nur wenn das Handy einen Schrittzähler hat |
| Benachrichtigungen (`POST_NOTIFICATIONS`) | Benachrichtigung „TouchGrass zeichnet auf“ während der Aufzeichnung | ab Android 13 beim Start einer Sportart mit Strecke oder Schritten |
| Dienst im Vordergrund (`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_LOCATION`, `FOREGROUND_SERVICE_HEALTH`) | Strecke und Schritte auch bei ausgeschaltetem Bildschirm aufzeichnen | nie, Android erteilt sie bei der Installation |

Den Standort im Hintergrund (`ACCESS_BACKGROUND_LOCATION`) braucht TouchGrass nicht, weil die Aufzeichnung nur aus der geöffneten App startet. Für Fotos braucht die App weder Kamera- noch Speicherberechtigung.

## Bewusste Grenzen
```

**„Bewusste Grenzen“, Punkt „Ohne Server geht fast nichts“.** Ersetzen:
```markdown
- **Ohne Server geht fast nichts:** Auf dem Handy liegen nur Login-Token, Timer, Fotos bis zum Hochladen und der Zwischenspeicher der Bilder. Der Timer läuft auch ohne Netz, alles andere braucht das Backend.
```
durch:
```markdown
- **Ohne Server geht fast nichts:** Auf dem Handy liegen nur Login-Token, Timer, die laufende Aufzeichnung von Strecke und Schritten, Fotos bis zum Hochladen und der Zwischenspeicher der Bilder. Timer und Aufzeichnung laufen auch ohne Netz, alles andere braucht das Backend.
```

**„Bewusste Grenzen“, sieben neue Punkte am Ende.** Ersetzen:
```markdown
- **Formular beim Speichern verlassen:** Verlässt man das Formular während „Speichern …“, auch mit „Verwerfen“, oder wischt die App weg, kann die Aktivität trotzdem gespeichert sein, aber ohne Foto und ohne „Foto erneut hochladen“.
```
durch:
```markdown
- **Formular beim Speichern verlassen:** Verlässt man das Formular während „Speichern …“, auch mit „Verwerfen“, oder wischt die App weg, kann die Aktivität trotzdem gespeichert sein, aber ohne Foto und ohne „Foto erneut hochladen“.
- **Lücken in der Strecke:** Beendet Android den Dienst der Aufzeichnung, etwa nach einem Neustart des Handys oder bei Akku „Eingeschränkt“, startet TouchGrass ihn erst beim nächsten Öffnen der App neu, solange der Timer läuft und nicht pausiert ist. Bis dahin fehlen Punkte, die Strecke hat eine Lücke. Schon gezählte Schritte bleiben, nach einem Neustart des Handys zählt die App ab dem neuen Stand des Schrittzählers weiter. Bei Samsung hilft: Einstellungen → Apps → TouchGrass → Akku → „Nicht eingeschränkt“.
- **Strecke nur mit genauem Standort:** Ist nur der ungefähre Standort erlaubt, zeichnet TouchGrass keine Strecke auf, unter dem Timer steht „Ohne genauen Standort keine Strecke.“ Ist der Standort am Handy ganz ausgeschaltet, entsteht ebenfalls keine Strecke, dann ohne Hinweis.
- **Schritte nur mit Schrittzähler:** Hat ein Handy keinen Schrittzähler-Sensor, gibt es dort keine Schritte, unter dem Timer steht „Dieses Handy hat keinen Schrittzähler.“
- **Höchstens 20.000 Punkte je Strecke:** Bei einem Punkt alle 5 Sekunden reicht das für über 27 Stunden, also für jede Dauer, die das Backend annimmt. Danach kommen keine Punkte mehr dazu, die Schritte zählen weiter.
- **Anmeldung läuft während der Aufzeichnung ab:** Die Anmeldung gilt 30 Tage und wird nicht verlängert. Läuft sie während einer Aufzeichnung ab, meldet die nächste Anfrage die App ab, und wie bei jedem Abmelden sind Strecke und Schritte gelöscht. Der Timer bleibt, nach dem neuen Anmelden lässt sich die Aktivität mit der Dauer speichern.
- **Keine Obergrenze für Strecken pro Konto:** Wie bei den Fotos kann ein Konto beliebig viele Aktivitäten mit Strecke anlegen. Rund 1.000 absichtlich aufgeblähte Strecken mit je 20.000 Punkten in voller Genauigkeit (rund 1 MB je Strecke, aus der App höchstens rund 0,5 MB) füllen die 1 GB bei Neon. Danach scheitert für alle Konten jedes Speichern, das mehr Platz braucht.
- **Keine Größengrenze beim Anlegen:** Das Backend liest eine neue Aktivität ganz ein und prüft die 20.000 Punkte erst danach. Eine einzige manipulierte Anfrage von rund 10 MB belegt dabei über 200 MB der 256 MB Arbeitsspeicher, die das Backend bei Render für seine Daten hat. Solange sie läuft, scheitern andere Anfragen, mehrere kleinere gleichzeitig wirken genauso. Die App schickt höchstens rund 0,5 MB.
```

- [ ] **Step 3: Testcheckliste**

Der neue Abschnitt „9. Strecke und Schritte“ prüft mit zwölf Punkten, was die Entscheidungen „Von Hand“ verlangen: einen kurzen Spaziergang mit Pause, die Anzeige auf dem zweiten Handy je nach Sichtbarkeit (öffentlich mit Strecke, privat gar nicht), Statistik und Achievements, dazu unter „Nur zum Testen“ das Abmelden während der Aufzeichnung, die Hinweise bei fehlenden Berechtigungen und die Strecke im Emulator mit abgespielter Route; Schritte gibt es nur am Handy. Er steht vor „Passwort, Abmelden, Konto löschen“, weil dieser Abschnitt das Konto löscht. Er baut auf Abschnitt 2 auf, in dem „🏃 Joggen“ jetzt die Berechtigungen erhält, und auf Abschnitt 7, nach dem `lisa_k` nicht mehr befreundet ist. Weil Abschnitt 2 jetzt den Standort erlaubt, fragt „📍 Mein Standort“ in Abschnitt 4 nicht mehr nach der Berechtigung. In der Vorführung zeigt das Team von Abschnitt 9 im Raum nur kurz den Start mit Benachrichtigung, danach Details, Karten-Fenster, Statistik und Erfolge eines vorher draußen aufgezeichneten Spaziergangs von `lisa_k`, denn die Vorführung legt in Abschnitt 1 ein neues Konto an, und drinnen gibt es kaum GPS. Das sagt der erste Satz des Abschnitts, den Spaziergang verlangt die Vorbereitung. Prüfungen ohne festen Ablauf (Neustart des Handys, Akku „Eingeschränkt“, ausgeschalteter Standort, „▶ Weiter“ und sofort „⏹ Stopp“, Wegwischen und „Zuletzt verwendet“, Strecke ohne Netz im Fenster der Karte, Threads der Karte im Profiler, langsames Netz, Android 10 bis 13 ohne genauen Standort, Zwischenspeicher, Kanal der Benachrichtigung) kommen in Step 6 als Prüfungen von Hand in die Übergabe. Aus der Gesamtprüfung bekommt die Einleitung von Abschnitt 9 einen Satz zur Anmeldung, die nach 30 Tagen abläuft, und der zweite Punkt „Nur zum Testen“ prüft das Formular mit Schritten ohne Strecke; die Zahl der Prüfpunkte bleibt dabei gleich. Die übrigen Verweise auf Abschnittsnummern bleiben richtig: „Abschnitt 8“ in der Vorbereitung, „seit Abschnitt 7“ in Abschnitt 8 und „8. Fotos“ in 5.4 der Projektdoku. Andere Dateien nennen keine Nummern der Testcheckliste, außer früheren Einträgen im Projekttagebuch, die so bleiben. In `docs/testcheckliste.md`:

**Einleitungssatz oben.** Ersetzen:
```markdown
Von oben nach unten durchgehen, vor jeder Abgabe und vor der Präsentation. Die Abschnitte 1 bis 9 sind zugleich der Ablauf der Vorführung, ohne den Teil „Nur zum Testen“ in Abschnitt 8. Abschnitt 10 gehört nicht dazu.
```
durch:
```markdown
Von oben nach unten durchgehen, vor jeder Abgabe und vor der Präsentation. Die Abschnitte 1 bis 10 sind zugleich der Ablauf der Vorführung, ohne die Teile „Nur zum Testen“ in den Abschnitten 8 und 9. Abschnitt 11 gehört nicht dazu. Hat ein Handy keinen Schrittzähler, steht im Timer statt der Schritte „Dieses Handy hat keinen Schrittzähler.“, und die Prüfungen der Schritte entfallen auf diesem Handy.
```

**„Vorbereitung“, Spaziergang von `lisa_k` für die Vorführung von Abschnitt 9.** Ersetzen:
```markdown
- [ ] Ein zweites Konto `lisa_k` ist auf einem zweiten Handy angemeldet und hat zwei, drei öffentliche Aktivitäten an verschiedenen Orten, damit Karte und Leaderboard nicht leer sind.
```
durch:
```markdown
- [ ] Ein zweites Konto `lisa_k` ist auf einem zweiten Handy angemeldet und hat zwei, drei öffentliche Aktivitäten an verschiedenen Orten, damit Karte und Leaderboard nicht leer sind. Vor einer Vorführung hat `lisa_k` dazu einen draußen mit dem Timer aufgezeichneten Spaziergang mit „🚶 Gehen“ und „🌎 Öffentlich“, der nicht an einer Wohnung beginnt (siehe Abschnitt 9).
```

**„Vorbereitung“, App-Version auf beiden Handys.** Ersetzen:
```markdown
- [ ] Beide Handys haben die aktuelle App-Version, ältere zeigen keine Fotos.
```
durch:
```markdown
- [ ] Beide Handys haben die aktuelle App-Version, ältere zeigen keine Fotos, Strecken und Schritte.
```

**„Vorbereitung“, Route im Emulator.** Ersetzen:
```markdown
- [ ] Im Emulator ist ein Standort gesetzt: **⋮ (Extended Controls) → Location**.
```
durch:
```markdown
- [ ] Im Emulator ist ein Standort gesetzt: **⋮ (Extended Controls) → Location**. Für Abschnitt 9 ist dort unter **Routes** eine Route von etwa 1 km gespeichert (Start und Ziel auf der Karte wählen, dann speichern).
```

**Abschnitt 2: „🏃 Joggen“ fragt jetzt nach Berechtigungen und zeichnet auf.** Ersetzen:
```markdown
- [ ] Suchtext löschen, `jog` tippen, „🏃 Joggen“ antippen → das Feld zeigt „🏃 Joggen“, Liste und Tastatur gehen zu. „▶ Start“ → die Zeit läuft, und der ➕-Tab zeigt sie statt „Aktivität“. Mindestens eine Minute laufen lassen.
```
durch:
```markdown
- [ ] Suchtext löschen, `jog` tippen, „🏃 Joggen“ antippen → das Feld zeigt „🏃 Joggen“, Liste und Tastatur gehen zu, darunter steht „📍 Strecke und 👟 Schritte werden aufgezeichnet“. „▶ Start“ → Android fragt, soweit noch nicht erlaubt, nach dem Standort, nach „Körperliche Aktivität“ und nach Benachrichtigungen: alles erlauben, beim Standort „Genau“. Die Zeit läuft, darunter stehen „📍 … km“ und „👟 … Schritte“, die heruntergezogene Statusleiste zeigt „TouchGrass zeichnet auf“, und der ➕-Tab zeigt die Zeit statt „Aktivität“. Mindestens eine Minute laufen lassen.
```

**Abschnitt 4: Der Standort ist seit Abschnitt 2 erlaubt.** Ersetzen:
```markdown
- [ ] „📍 Mein Standort“ → die App fragt nach der Standort-Berechtigung, danach springt die Karte zum Standort.
```
durch:
```markdown
- [ ] „📍 Mein Standort“ → die Karte springt zum Standort. Nach der Berechtigung fragt die App nicht mehr, sie ist seit dem Start von „🏃 Joggen“ in Abschnitt 2 erteilt.
```

**Abschnitt 5: zehn statt sechs Achievements.** Ersetzen:
```markdown
- [ ] Achievements: Der Reiter oben zeigt „Achievements“ in einer Zeile, darunter sechs Karten.
```
durch:
```markdown
- [ ] Achievements: Der Reiter oben zeigt „Achievements“ in einer Zeile, darunter zehn Karten.
```

**Der letzte Abschnitt wird Abschnitt 11.** Ersetzen:
```markdown
## 10. Leere Zustände und Fehler (nicht vorführen)
```
durch:
```markdown
## 11. Leere Zustände und Fehler (nicht vorführen)
```

**Neuer Abschnitt 9, „Passwort, Abmelden, Konto löschen“ wird Abschnitt 10.** Ersetzen:
```markdown
## 9. Passwort, Abmelden, Konto löschen
```
durch:
```markdown
## 9. Strecke und Schritte (mit dem zweiten Handy)

Für die Vorführung zeichnet das Team den Spaziergang vorher draußen auf, mit `lisa_k` auf dem zweiten Handy (siehe Vorbereitung); im Raum zeigt es dann nur kurz den Start mit Benachrichtigung auf dem ersten Handy und danach von diesem Spaziergang die Details, das Karten-Fenster, die Statistik und die Erfolge.

Zum Durchgehen ist das erste Handy etwa zehn Minuten draußen, sein Standort ist eingeschaltet. Liegt die letzte Anmeldung auf einem der Handys fast 30 Tage zurück, dort vorher ab- und wieder anmelden, sonst kann sie während der Aufzeichnung ablaufen, und Strecke und Schritte sind weg.

- [ ] ➕ Aktivität: „🧘 Yoga“ wählen → unter dem Feld steht nichts. „▶ Start“ → Android fragt nach nichts, die Zeit läuft, darunter stehen weder „📍 …“ noch „👟 …“ noch ein Hinweis, und die heruntergezogene Statusleiste zeigt keine Benachrichtigung von TouchGrass. „⏹ Stopp“, „Verwerfen“ → „Verwerfen“. „🚶 Gehen“ wählen → unter dem Feld steht „📍 Strecke und 👟 Schritte werden aufgezeichnet“. Draußen „▶ Start“ (fragt Android nach Berechtigungen: alles erlauben, beim Standort „Genau“) → die Zeit läuft, darunter stehen „📍 0,00 km“ und „👟 0 Schritte“, aber kein Hinweis. Die heruntergezogene Statusleiste zeigt „TouchGrass zeichnet auf“ mit „🚶 Gehen“ und derselben Zeit wie der Timer.
- [ ] „Ohne Timer nachtragen“ antippen, dann den Bildschirm ausschalten, das Handy einstecken und etwa 200 m gehen. Bildschirm an, die Benachrichtigung antippen → TouchGrass zeigt den Timer, nicht das Formular. Distanz und Schritte sind gestiegen, nach 200 m steht dort etwa „📍 0,20 km“.
- [ ] „⏸ Pause“ → die Benachrichtigung verschwindet, Zeit, Distanz und Schritte stehen still. Etwa 50 m weitergehen → nichts ändert sich. „▶ Weiter“ → die Benachrichtigung ist wieder da, die Zeit läuft ohne die Pause weiter. Noch etwa 100 m gehen → Distanz und Schritte steigen wieder.
- [ ] „⏹ Stopp“ → die Benachrichtigung verschwindet. Im Formular stehen unter der Dauer „📍 Strecke: …“ und „👟 Schritte: …“ mit den letzten Werten aus dem Timer, ohne Eingabefeld. Die kleine Karte zeigt als Ort den Punkt, an dem die Aufzeichnung begann.
- [ ] „🌎 Öffentlich“, „Speichern“ → „Gespeichert! …“. 👤 Profil → 📜 Verlauf: Der Spaziergang nennt die Distanz mit einer Nachkommastelle, etwa „… min · 0,4 km · ~… kcal · … Punkte“, aber keine Schritte.
- [ ] Den Spaziergang antippen → über der Sportart steht kurz eine graue Fläche, an ihrer Stelle zeigen die Details dann eine Karte mit der Strecke als grüne Linie, mit einer Lücke für das Stück in der Pause. Der Start ist ein weißer Punkt mit grünem Rand, das Ziel ein grüner Punkt mit weißem Rand, die ganze Strecke ist zu sehen. Wischen über der Karte scrollt die Details, die Karte bewegt sich nicht, auch nicht beim Zoomen mit zwei Fingern. Das „i“ unten rechts öffnet die Quellenangabe. Unter „… Minuten“ stehen die Distanz mit zwei Nachkommastellen, etwa „0,35 km“, und die Schritte, etwa „480 Schritte“.
- [ ] Zweites Handy: 🗺️ Karte, kurz einen anderen Tab wählen und zurück. Den Marker des Spaziergangs antippen → das Fenster zeigt dieselbe starre Karte mit der Strecke, darunter „… Minuten · 0,35 km · 480 Schritte · ~… kcal“ mit den Werten aus den Details. Wischen nach oben oder unten über der Karte zieht das Fenster mit, die Karte bewegt sich nicht.
- [ ] Erstes Handy: 🏆 Erfolge → Achievements: „🗺️ Unterwegs“ zeigt die ganzen Kilometer aller Strecken, etwa „0 / 10“, „👟 Zehntausend Schritte“ die Schritte aller Aktivitäten, ab 1.000 mit Tausenderpunkt. 👤 Profil → 📊 Statistik: Unter „kcal pro Monat (geschätzt)“ stehen „Kilometer pro Woche“ mit einer Säule für die laufende Woche und Kommazahlen an der Achse, unter 1 km Werte wie „0,1“ bis „0,4“, sowie „Schritte pro Woche“ mit ganzen Zahlen an der Achse, ab 1.000 mit Tausenderpunkt. Beide sind wie „Minuten pro Woche“ mit „KW …“ beschriftet.
- [ ] ➕ Aktivität: „🚴 Radfahren“ wählen → „📍 Strecke wird aufgezeichnet“. „▶ Start“ → unter der Zeit steht nur „📍 0,00 km“, die Benachrichtigung nennt „🚴 Radfahren“. Etwa 50 m gehen, „⏹ Stopp“ → im Formular steht nur „📍 Strecke: …“. Die Sichtbarkeit bleibt „🔒 Privat“, „Speichern“. Zweites Handy: Karte neu laden → die Radfahrt fehlt.

### Nur zum Testen (nicht vorführen)

- [ ] ➕ Aktivität: „🚶 Gehen“, „▶ Start“, warten, bis die Benachrichtigung erscheint, sie antippen → der Timer erscheint. 👤 Profil → ⚙️ Einstellungen → „Abmelden“ → die Benachrichtigung verschwindet. Wieder anmelden → TouchGrass zeigt die Karte, nicht den Timer. ➕ Aktivität → der Timer läuft weiter, aber ohne „📍 …“ und „👟 …“. „⏹ Stopp“ → das Formular zeigt weder Strecke noch Schritte. „Verwerfen“ → „Verwerfen“.
- [ ] Einstellungen des Handys → Apps → TouchGrass → Berechtigungen: „Körperliche Aktivität“ auf „Nicht zulassen“, beim Standort „Genauen Standort verwenden“ ausschalten. In TouchGrass „🚶 Gehen“, „▶ Start“, fragt Android nach, ablehnen bzw. beim ungefähren Standort bleiben → die Zeit läuft, darunter stehen nur „Ohne genauen Standort keine Strecke.“ und „Ohne „Körperliche Aktivität“ keine Schritte.“, eine Benachrichtigung erscheint nicht. In den Einstellungen „Körperliche Aktivität“ erlauben und zu TouchGrass zurück → der zweite Hinweis ist weg, unter der Zeit steht „👟 0 Schritte“, die Benachrichtigung erscheint (nur am Handy mit Schrittzähler). Ein paar Schritte gehen, dann „⏹ Stopp“ → im Formular steht nur „👟 Schritte: …“, keine Strecke. „Verwerfen“ → „Verwerfen“. Dann den genauen Standort wieder erlauben und nur die Benachrichtigungen von TouchGrass ausschalten. „🚶 Gehen“, „▶ Start“, fragt Android nach Benachrichtigungen, „Nicht zulassen“ → unter „📍 0,00 km“ und „👟 0 Schritte“ steht „Ohne Benachrichtigungen siehst du die Aufzeichnung nicht in der Statusleiste.“ Etwa 20 m gehen → die Distanz steigt trotzdem. „⏹ Stopp“, „Verwerfen“ → „Verwerfen“, danach die Benachrichtigungen wieder einschalten.
- [ ] Emulator: ➕ Aktivität, „🚴 Radfahren“, „▶ Start“, den genauen Standort erlauben. Unter **⋮ (Extended Controls) → Location → Routes** die gespeicherte Route abspielen → „📍 …“ steigt. Nach dem Ende der Route „⏹ Stopp“ → im Formular steht „📍 Strecke: …“, etwa so lang wie die Route. „Speichern“, dann 👤 Profil → 📜 Verlauf → die Radfahrt antippen → die Karte zeigt die Route.

## 10. Passwort, Abmelden, Konto löschen
```

**Abschnitt 11, leere Statistik mit den zwei neuen Diagrammen.** Ersetzen:
```markdown
- [ ] Frisch registriertes Konto: Die Statistik zeigt dreimal „Noch keine Daten. Trag eine Aktivität ein, dann erscheint hier ein Diagramm.“, der Verlauf „Noch keine Aktivitäten in diesem Zeitraum.“
```
durch:
```markdown
- [ ] Frisch registriertes Konto: Die Statistik zeigt dreimal „Noch keine Daten. Trag eine Aktivität ein, dann erscheint hier ein Diagramm.“, darunter „Noch keine Strecken.“ und „Noch keine Schritte.“, der Verlauf „Noch keine Aktivitäten in diesem Zeitraum.“
```

Run:
```bash
grep -c '^- \[ \]' docs/testcheckliste.md
grep '^## ' docs/testcheckliste.md
```
Expected: `68` (bisher 56), danach `## Vorbereitung`, `## 1. Konto anlegen` bis `## 8. Fotos (mit dem zweiten Handy)`, dann `## 9. Strecke und Schritte (mit dem zweiten Handy)`, `## 10. Passwort, Abmelden, Konto löschen`, `## 11. Leere Zustände und Fehler (nicht vorführen)`.

- [ ] **Step 4: Hauptentwurf auf den Stand bringen**

Weil es für M9 keinen eigenen Entwurf gibt, übernimmt der Hauptentwurf alle Entscheidungen aus dem Abschnitt „Entscheidungen“ dieses Plans. Aus dem Stretch Goal „GPS-Tracking“ wird die Erweiterung „Strecke und Schritte“, M9 ersetzt die Zeile „danach | Stretch Goals“. Der Hintergrunddienst ersetzt die Festlegung „ohne Foreground Service“, `activity_routes` ersetzt die vorgeplante Tabelle `gps_points`, und „DataStore nur für Token und Timer“ nennt jetzt auch die Datei der Aufzeichnung. Aus der Gesamtprüfung kommen drei Bewusste Grenzen und zwei genauere Sätze unter „Strecke und Schritte“ dazu. Michaels Zeile „Laden“ bleibt und nennt zusätzlich die Kennzeichen für Strecke und Schritte, denn auch sie kommen mit den Sportarten aus dem Speicher; sein Testpunkt zum Zwischenspeicher für Sportarten bleibt unverändert. In `docs/superpowers/specs/2026-10-20-touchgrass-design.md`:

**Abschnitt 1: Aus dem Stretch Goal wird die Erweiterung Strecke und Schritte.** Ersetzen:
```markdown
**Stretch Goals** (Architektur berücksichtigt sie, gebaut wird erst nach dem MVP, jeweils mit eigenem Entwurf)

- GPS-Tracking während der Aktivität

**Nicht geplant:** Höhenmeter, Navigation/Routenplanung, Offline-Betrieb.
```
durch:
```markdown
**Erweiterung Strecke und Schritte** (kein eigener Entwurf, Details in diesem Entwurf und im Plan `docs/superpowers/plans/2026-12-01-m9-strecke-schritte.md`)

- Der Timer zeichnet je nach Sportart die Strecke per GPS und die Schritte per Schrittzähler auf, auch bei ausgeschaltetem Bildschirm
- Distanz und Schritte in Timer, Formular, Details, Karte und Statistik, die Distanz auch im Verlauf, dazu vier Achievements
- Die Strecke sieht, wer die Aktivität sehen darf: in den eigenen Details und im Fenster der Karte

**Nicht geplant:** Höhenmeter, Navigation/Routenplanung, Offline-Betrieb, Tempo (min/km), Strecke nachträglich hinzufügen, kürzen oder bearbeiten, GPX-Import, Live-Karte während der Aufzeichnung, Health Connect, Google-Play-Dienste, Akku-Hinweise in der App.
```

**Abschnitt 2, Tabelle „Android-App“.** Ersetzen:
```markdown
| Abhängigkeiten | Kein DI-Framework, ein `AppContainer` erzeugt OkHttp-Client, API-Client, Bildlader, `TokenStore` und `TimerStore` einmal |
| HTTP | Retrofit + kotlinx.serialization, ein OkHttp-Interceptor setzt `Authorization: Bearer <JWT>` |
| Laden | Braucht ein Screen mehrere Antworten, stellt er die Anfragen gleichzeitig. Die Sportarten holt die App einmal pro Start und behält sie im Speicher, eine neue Sportart erscheint also nach dem nächsten Start |
| Lokale Daten | DataStore nur für Token und Timer-Zustand, keine lokale Datenbank. Fotos liegen bis zum erfolgreichen Hochladen als Datei in der App |
| Karte | MapLibre Compose mit OpenFreeMap-Style (OSM-Daten, kostenlos, kein API-Key) |
| Diagramme | Vico |
| Bilder | Coil 3.3.0 über den OkHttp-Client der App, damit das Login mitgeht |
```
durch:
```markdown
| Abhängigkeiten | Kein DI-Framework, ein `AppContainer` erzeugt OkHttp-Client, API-Client, Bildlader, `TokenStore`, `TimerStore`, `TrackStore` und `Recorder` einmal |
| HTTP | Retrofit + kotlinx.serialization, ein OkHttp-Interceptor setzt `Authorization: Bearer <JWT>` |
| Laden | Braucht ein Screen mehrere Antworten, stellt er die Anfragen gleichzeitig. Die Sportarten holt die App einmal pro Start und behält sie im Speicher, eine neue Sportart und geänderte Kennzeichen für Strecke und Schritte erscheinen also nach dem nächsten Start |
| Lokale Daten | DataStore nur für Token und Timer-Zustand, keine lokale Datenbank. Als Datei in der App liegen Fotos bis zum erfolgreichen Hochladen und die laufende Aufzeichnung von Strecke und Schritten bis zum Speichern |
| Karte | MapLibre Compose mit OpenFreeMap-Style (OSM-Daten, kostenlos, kein API-Key), auch für die Strecke |
| Diagramme | Vico |
| Bilder | Coil 3.3.0 über den OkHttp-Client der App, damit das Login mitgeht |
| Aufzeichnung | Foreground Service mit dem `LocationManager` und dem Schrittzähler (`Sensor.TYPE_STEP_COUNTER`) von Android, ohne Google-Play-Dienste und ohne weitere Bibliothek |
```

**Abschnitt 2, „Betrieb“: Reihenfolge der Auslieferung.** Ersetzen:
```markdown
- Die App spricht in allen Builds `https://touchgrass-backend-pfz7.onrender.com/api/` an. HTTPS stellt Render bereit.
```
durch:
```markdown
- Die App spricht in allen Builds `https://touchgrass-backend-pfz7.onrender.com/api/` an. HTTPS stellt Render bereit.
- Neue Felder der API kommen zuerst mit dem Backend in die Cloud, danach die App auf die Handys: Ein altes Backend lehnt unbekannte Felder mit 400 „Ungültige Anfrage.“ ab, eine alte App ignoriert neue Felder.
```

**Abschnitt 3, Datenmodell, `sport_types`.** Ersetzen:
```text
sport_types                       (per Flyway befüllt)
├─ code    VARCHAR PK
├─ name    VARCHAR
├─ emoji   VARCHAR
└─ met     NUMERIC(4,1)
```
durch:
```text
sport_types                       (per Flyway befüllt)
├─ code          VARCHAR PK
├─ name          VARCHAR
├─ emoji         VARCHAR
├─ met           NUMERIC(4,1)
├─ tracks_route  BOOLEAN  (zeichnet die Strecke auf, Standard: FALSE)
└─ counts_steps  BOOLEAN  (zählt die Schritte, Standard: FALSE)
```

**Abschnitt 3, Datenmodell, Ende von `activities`.** Ersetzen:
```text
├─ created_at     TIMESTAMPTZ
└─ photo_version  BIGINT NULL  (Nummer aus der Sequenz photo_versions, NULL ohne Foto)
```
durch:
```text
├─ created_at     TIMESTAMPTZ
├─ photo_version  BIGINT NULL  (Nummer aus der Sequenz photo_versions, NULL ohne Foto)
├─ distance_m     INT NULL  (Distanz der Strecke in Metern, NULL ohne Strecke)
└─ steps          INT NULL  (NULL ohne Schritte)
```

**Abschnitt 3, Datenmodell, Regeltypen der Achievements.** Ersetzen:
```text
├─ requirement  VARCHAR  TOTAL_ACTIVITIES | TOTAL_MINUTES | TOTAL_KCAL | SPORT_ACTIVITIES | STREAK_DAYS
```
durch:
```text
├─ requirement  VARCHAR  TOTAL_ACTIVITIES | TOTAL_MINUTES | TOTAL_KCAL | SPORT_ACTIVITIES | STREAK_DAYS | TOTAL_DISTANCE_KM | TOTAL_STEPS
```

**Abschnitt 3, Datenmodell, neue Tabelle am Ende des Diagramms.** Ersetzen:
```text
activity_photos
├─ activity_id  PK, FK → activities ON DELETE CASCADE
└─ image        BYTEA  (JPEG, höchstens 512 Pixel und 200 KB)
```
durch:
```text
activity_photos
├─ activity_id  PK, FK → activities ON DELETE CASCADE
└─ image        BYTEA  (JPEG, höchstens 512 Pixel und 200 KB)

activity_routes
├─ activity_id  PK, FK → activities ON DELETE CASCADE
└─ segments     TEXT  (JSON [[[lat, lon], …], …], ein Abschnitt je Stück zwischen Pausen)
```

**Abschnitt 3, „Startdaten“: welche Sportart was aufzeichnet.** Ersetzen:
```markdown
| YOGA | Yoga | 🧘 | 2,5 |
```
durch:
```markdown
| YOGA | Yoga | 🧘 | 2,5 |

Strecke und Schritte (`tracks_route`, `counts_steps`) zeichnen Gehen, Joggen, Wandern und Golf auf, nur die Strecke Radfahren, Reiten, Rudern und Skifahren, die übrigen 17 Sportarten nichts.
```

**Abschnitt 3, „Startdaten“: vier neue Achievements.** Ersetzen:
```markdown
| MARATHON | 🏆 Marathon | TOTAL_MINUTES ≥ 2520 (42 h) |
```
durch:
```markdown
| MARATHON | 🏆 Marathon | TOTAL_MINUTES ≥ 2520 (42 h) |
| DISTANCE_10 | 🗺️ Unterwegs | TOTAL_DISTANCE_KM ≥ 10 |
| DISTANCE_100 | 🛣️ Hundert Kilometer | TOTAL_DISTANCE_KM ≥ 100 |
| STEPS_10000 | 👟 Zehntausend Schritte | TOTAL_STEPS ≥ 10000 |
| STEPS_100000 | 🦶 Hunderttausend Schritte | TOTAL_STEPS ≥ 100000 |
```

**Abschnitt 3, „Entscheidungen“, Regeltypen.** Ersetzen:
```markdown
- Sportarten und Achievements liegen in der Datenbank. Eine neue Sportart oder ein neues Achievement mit einem der fünf Regeltypen ist eine SQL-Zeile in einer neuen Flyway-Migration und braucht weder Code-Änderung noch App-Update.
```
durch:
```markdown
- Sportarten und Achievements liegen in der Datenbank. Eine neue Sportart oder ein neues Achievement mit einem der sieben Regeltypen ist eine SQL-Zeile in einer neuen Flyway-Migration und braucht weder Code-Änderung noch App-Update. Dasselbe gilt dafür, welche Sportart Strecke oder Schritte aufzeichnet.
```

**Abschnitt 3, „Entscheidungen“, Aktivitäten bleiben unverändert.** Ersetzen:
```markdown
- Aktivitäten werden nicht bearbeitet, nur angelegt und gelöscht. Nur das Foto lässt sich nach dem Speichern noch hinzufügen, ändern und entfernen.
```
durch:
```markdown
- Aktivitäten werden nicht bearbeitet, nur angelegt und gelöscht. Nur das Foto lässt sich nach dem Speichern noch hinzufügen, ändern und entfernen. Strecke und Schritte gehen nur beim Anlegen mit und lassen sich danach nicht ändern.
```

**Abschnitt 3, „Entscheidungen“: Strecke als JSON-Text, „Erweiterungen für die Stretch Goals“ mit `gps_points` fällt weg.** Ersetzen:
```markdown
- `photo_version` steht in `activities`, deshalb laden Verlauf, Karte, Statistik und Erfolge nie Bilddaten. Hochladen schreibt Bild und neue Nummer aus der Sequenz `photo_versions` in einer Transaktion, Entfernen löscht das Bild aus `activity_photos` und setzt die Spalte auf NULL. Die Nummer wiederholt sich also nie, auch nicht nach Entfernen und erneutem Hochladen.

### Erweiterungen für die Stretch Goals

Jede Erweiterung ist eine neue Flyway-Migration. Bestehende Migrationen werden nie verändert.

- GPS-Tracking: Tabelle `gps_points` (activity_id, seq, latitude, longitude, recorded_at)
```
durch:
```markdown
- `photo_version` steht in `activities`, deshalb laden Verlauf, Karte, Statistik und Erfolge nie Bilddaten. Hochladen schreibt Bild und neue Nummer aus der Sequenz `photo_versions` in einer Transaktion, Entfernen löscht das Bild aus `activity_photos` und setzt die Spalte auf NULL. Die Nummer wiederholt sich also nie, auch nicht nach Entfernen und erneutem Hochladen.
- Die Strecke liegt als JSON-Text in `activity_routes`, eine Zeile je Aktivität statt einer Zeile je Punkt. Das ist rund fünfmal kleiner, etwa 20 Byte je Punkt, und braucht nur einen Lesezugriff je Aktivität. Das Backend speichert Aktivität und Strecke in einer Transaktion. `distance_m` steht in `activities`, deshalb laden Verlauf, Karte, Statistik und Erfolge nie Punkte.
```

**Abschnitt 4, „Punkte“ und neuer Unterabschnitt „Distanz“.** Ersetzen:
```markdown
Die Antwort auf `POST /activities` enthält die Aufschlüsselung (Minuten, Aktivität, neue Sportart, Wochenziel).
```
durch:
```markdown
Die Antwort auf `POST /activities` enthält die Aufschlüsselung (Minuten, Aktivität, neue Sportart, Wochenziel).

Strecke und Schritte ändern weder Punkte noch kcal, Wochenziel oder Leaderboard. Sie zählen nur für Statistik und Achievements.

### Distanz

- Das Backend rechnet die Distanz beim Anlegen aus den Punkten der Strecke und speichert sie in `distance_m`: Summe der Abstände aufeinanderfolgender Punkte nach der Haversine-Formel mit Erdradius 6.371.000 m, Abschnitte werden nicht verbunden, mit `Math.round` auf ganze Meter gerundet.
- Die App rechnet die Live-Distanz im Timer mit derselben Formel.
```

**Abschnitt 4, „Achievements“.** Ersetzen:
```markdown
1. `UserStats` ermitteln: Anzahl Aktivitäten, Summe Minuten, Summe kcal, Anzahl je Sportart, längste Serie.
```
durch:
```markdown
1. `UserStats` ermitteln: Anzahl Aktivitäten, Summe Minuten, Summe kcal, Anzahl je Sportart, längste Serie, Summe der Distanz in ganzen Kilometern (abgerundet) und Summe der Schritte. Aktivitäten ohne Strecke oder Schritte zählen dabei 0.
```

**Abschnitt 4, „Statistiken“.** Ersetzen:
```markdown
| Minuten pro Woche | letzte 8 Wochen |
```
durch:
```markdown
| Minuten pro Woche | letzte 8 Wochen |
| Kilometer pro Woche (aus `distance_m`) | dieselben 8 Wochen |
| Schritte pro Woche | dieselben 8 Wochen |
```

**Abschnitt 4, „Bewusste Grenzen (für die Doku)“.** Ersetzen:
```markdown
- Wird das Formular während des Speicherns verlassen, auch mit „Verwerfen“, oder die App weggewischt, kann die Aktivität trotzdem gespeichert sein, aber ohne Foto und ohne „Foto erneut hochladen“.
```
durch:
```markdown
- Wird das Formular während des Speicherns verlassen, auch mit „Verwerfen“, oder die App weggewischt, kann die Aktivität trotzdem gespeichert sein, aber ohne Foto und ohne „Foto erneut hochladen“.
- Beendet Android den Dienst der Aufzeichnung, etwa nach einem Neustart des Handys oder bei Akku „Eingeschränkt“, startet ihn die App erst beim nächsten Öffnen neu. Die Strecke hat dann eine Lücke, gezählte Schritte bleiben. Bei Samsung hilft Einstellungen → Apps → TouchGrass → Akku → „Nicht eingeschränkt“.
- Ohne genauen Standort entsteht keine Strecke. Ist der Standort am Handy ausgeschaltet, entsteht ebenfalls keine, dann ohne Hinweis.
- Ohne Schrittzähler-Sensor gibt es keine Schritte.
- Eine Strecke hat höchstens 20.000 Punkte. Bei einem Punkt alle 5 Sekunden reicht das für über 27 Stunden, mehr als die 1440 Minuten, die das Backend annimmt.
- Die App weist nicht eigens darauf hin, dass bei öffentlichen Aktivitäten alle die Strecke sehen (siehe Abschnitt 7).
- Die Anmeldung gilt 30 Tage und wird nicht verlängert. Läuft sie während einer Aufzeichnung ab, meldet die nächste Anfrage die App ab, und wie bei jedem Abmelden sind Strecke und Schritte gelöscht. Der Timer bleibt, nach dem neuen Anmelden lässt sich die Aktivität mit der Dauer speichern.
- Wie bei den Fotos kann ein Konto beliebig viele Aktivitäten mit Strecke anlegen. Rund 1.000 absichtlich aufgeblähte Strecken mit je 20.000 Punkten in voller Genauigkeit (rund 1 MB je Strecke, aus der App höchstens rund 0,5 MB) füllen die 1 GB bei Neon. Danach scheitert für alle Konten jedes Speichern, das mehr Platz braucht.
- Das Backend liest eine neue Aktivität ganz ein und prüft die 20.000 Punkte erst danach. Eine einzige manipulierte Anfrage von rund 10 MB belegt dabei über 200 MB der 256 MB Arbeitsspeicher, die das Backend bei Render für seine Daten hat. Solange sie läuft, scheitern andere Anfragen, mehrere kleinere gleichzeitig wirken genauso. Die App schickt höchstens rund 0,5 MB.
```

**Abschnitt 5, Tabelle „Aktivitäten“: Sportarten und Anlegen.** Ersetzen:
```markdown
| GET | `/sports` | Sportarten (`code`, `name`, `emoji`, `met`) |
| POST | `/activities` | Anlegen, liefert `activity`, `pointsBreakdown`, `newAchievements` |
```
durch:
```markdown
| GET | `/sports` | Sportarten (`code`, `name`, `emoji`, `met`, `tracksRoute`, `countsSteps`) |
| POST | `/activities` | Anlegen, optional mit `route` und `steps`, liefert `activity`, `pointsBreakdown`, `newAchievements` |
```

**Abschnitt 5, Tabelle „Aktivitäten“: Strecke abrufen.** Ersetzen:
```markdown
| GET | `/activities/{id}/photo?v={photoVersion}` | Das Foto als JPEG für alle, die die Aktivität sehen dürfen |
```
durch:
```markdown
| GET | `/activities/{id}/photo?v={photoVersion}` | Das Foto als JPEG für alle, die die Aktivität sehen dürfen |
| GET | `/activities/{id}/route` | Die Strecke (`segments`) für alle, die die Aktivität sehen dürfen |
```

**Abschnitt 5, neuer Absatz zu Strecke, Distanz und Statistik.** Ersetzen:
```markdown
`GET` antwortet mit `Cache-Control: private, max-age=31536000, immutable`, `v` dient nur dem Zwischenspeicher der App. Ein Foto, das man nicht sehen darf, ergibt 404, nie 401.
```
durch:
```markdown
`GET` antwortet mit `Cache-Control: private, max-age=31536000, immutable`, `v` dient nur dem Zwischenspeicher der App. Ein Foto, das man nicht sehen darf, ergibt 404, nie 401.

`route` ist eine Liste von Abschnitten, jeder Abschnitt eine Liste von Punkten `[Breite, Länge]`. Abschnitte entstehen durch Pausen und werden nicht verbunden. Verletzt eine Strecke oder die Zahl der Schritte die Prüfregeln, antwortet das Backend mit 400 `VALIDATION_ERROR` und `field` `route` bzw. `steps`; hat der Body nicht die erwartete JSON-Form, etwa `NaN` als Koordinate oder Schritte mit Nachkommastellen, wie bei allen Feldern mit 400 „Ungültige Anfrage.“ ohne `field`. Jede Aktivität enthält `hasRoute`, mit Strecke dazu `distanceM`, mit Schritten `steps`. Die Punkte liefert nur `GET /activities/{id}/route`, die App ruft es nur in den Details und im Fenster der Karte auf. Gibt es die Aktivität nicht, darf man sie nicht sehen, hat sie keine Strecke oder ist die Id keine Zahl, antwortet das Backend mit 404 „Strecke nicht gefunden.“, nie mit 401. `GET /stats` liefert dazu Meter und Schritte pro Woche für dieselben 8 Wochen wie die Minuten.
```

**Abschnitt 5, „Prüfregeln“.** Ersetzen:
```markdown
| photo | JPEG, höchstens 200 KB, längste Seite höchstens 512 Pixel |
```
durch:
```markdown
| photo | JPEG, höchstens 200 KB, längste Seite höchstens 512 Pixel |
| route | optional; mindestens ein Abschnitt, höchstens 20.000 Punkte, jeder Abschnitt mindestens 2 Punkte, jeder Punkt genau Breite und Länge mit −90…90 / −180…180 |
| steps | optional; 0–300.000 |
```

**Abschnitt 6, „🗺️ Karte“.** Ersetzen:
```markdown
Hat die Aktivität ein Foto, zeigt das Bottom Sheet es unbeschnitten in einem Rahmen 4:3 über die volle Breite.
```
durch:
```markdown
Hat die Aktivität ein Foto, zeigt das Bottom Sheet es unbeschnitten in einem Rahmen 4:3 über die volle Breite. Hat sie eine Strecke, folgt darunter die starre Karte mit der Strecke (siehe „Strecke und Schritte“), und die Angaben lauten etwa „45 Minuten · 2,43 km · 3.120 Schritte · ~480 kcal“.
```

**Abschnitt 6, „Timer-Screen“.** Ersetzen:
```markdown
- Sportart-Auswahl, große Zeitanzeige, ▶ Start / ⏸ Pause / ▶ Weiter / ⏹ Stopp.
```
durch:
```markdown
- Sportart-Auswahl, große Zeitanzeige, ▶ Start / ⏸ Pause / ▶ Weiter / ⏹ Stopp.
- Nach Wahl der Sportart steht vor dem Start, was aufgezeichnet wird: „📍 Strecke und 👟 Schritte werden aufgezeichnet“, „📍 Strecke wird aufgezeichnet“ oder „👟 Schritte werden aufgezeichnet“, sonst nichts. Während der Aufzeichnung stehen unter der Zeit „📍 2,43 km“ und „👟 3.120 Schritte“, vor dem ersten Wert „📍 0,00 km“ und „👟 0 Schritte“. In der Pause stehen sie still. Darunter erscheinen bei Bedarf die Hinweise aus „Strecke und Schritte“.
```

**Abschnitt 6, „Timer-Logik (nur App)“: statt „ohne Foreground Service“.** Ersetzen:
```markdown
- Die angezeigte Dauer ist `jetzt − Start − Pausen`. Der Timer übersteht dadurch App-Schließen und Neustart ohne Foreground Service.
```
durch:
```markdown
- Die angezeigte Dauer ist `jetzt − Start − Pausen`. Der Timer übersteht dadurch App-Schließen und Neustart, für die Zeit allein braucht er keinen Hintergrunddienst. Den Foreground Service gibt es nur für Strecke und Schritte (siehe „Strecke und Schritte“).
```

**Abschnitt 6, „Speichern-Formular“.** Ersetzen:
```markdown
| Dauer | vom Timer vorausgefüllt, änderbar |
| Ort | auf kleiner Karte tippen, „📍 Aktueller Standort“ oder „Ohne Standort“ |
```
durch:
```markdown
| Dauer | vom Timer vorausgefüllt, änderbar |
| Strecke, Schritte | vom Timer, nicht änderbar: „📍 Strecke: 2,43 km“ und „👟 Schritte: 3.120“, nur wenn sie mitgehen |
| Ort | auf kleiner Karte tippen, „📍 Aktueller Standort“ oder „Ohne Standort“; kommt vom Timer eine Strecke, mit ihrem Startpunkt vorbelegt |
```

**Abschnitt 6, „🏆 Erfolge“, Achievements.** Ersetzen:
```markdown
- **Achievements:** Raster, gesperrte ausgegraut mit Fortschritt
```
durch:
```markdown
- **Achievements:** Raster mit zehn Karten, gesperrte ausgegraut mit Fortschritt „x / y“, Zahlen ab 1.000 mit Tausenderpunkt („3.120 / 10.000“)
```

**Abschnitt 6, „👤 Profil“, Statistik.** Ersetzen:
```markdown
- **Statistik:** die Zahlen der laufenden Woche als Text, dazu drei Säulendiagramme mit Vico (Minuten pro Woche, Aktivitäten je Sportart, kcal pro Monat)
```
durch:
```markdown
- **Statistik:** die Zahlen der laufenden Woche als Text, dazu fünf Säulendiagramme mit Vico (Minuten pro Woche, Aktivitäten je Sportart, kcal pro Monat, Kilometer pro Woche mit einer Nachkommastelle, Schritte pro Woche; die Wochen wie bei den Minuten mit „KW nn“). Ohne Strecken bzw. Schritte steht dort „Noch keine Strecken.“ bzw. „Noch keine Schritte.“
```

**Abschnitt 6, „👤 Profil“, Verlauf und Details.** Ersetzen:
```markdown
- **Verlauf:** Liste mit Filtern (Sportart-Auswahl mit „Alle Sportarten“, Zeitraum), Aktivitäten mit Foto haben links ein kleines quadratisches Vorschaubild. Tippen öffnet die Details mit dem Foto, unbeschnitten in einem Rahmen 4:3 über die volle Breite.
```
durch:
```markdown
- **Verlauf:** Liste mit Filtern (Sportart-Auswahl mit „Alle Sportarten“, Zeitraum), Aktivitäten mit Foto haben links ein kleines quadratisches Vorschaubild. Die Zusammenfassung nennt eine Distanz mit einer Nachkommastelle, Schritte nicht: „45 min · 2,4 km · ~480 kcal · 75 Punkte“. Tippen öffnet die Details mit dem Foto, unbeschnitten in einem Rahmen 4:3 über die volle Breite, darunter bei einer Strecke die starre Karte mit der Strecke. Nach „… Minuten“ stehen dann Distanz und Schritte („2,43 km“, „3.120 Schritte“).
```

**Abschnitt 6, neuer Unterabschnitt „Strecke und Schritte“ vor „Gemeinsame Muster“.** Ersetzen:
```markdown
### Gemeinsame Muster
```
durch:
```markdown
### Strecke und Schritte

- **Auswahl:** Was aufgezeichnet wird, legt die Sportart fest (`tracksRoute`, `countsSteps` aus `/sports`, siehe Startdaten), ohne Schalter in der App. Nachgetragene Aktivitäten haben nie Strecke oder Schritte.
- **Start:** Zeichnet die Sportart etwas auf, fragt die App beim Tippen auf „▶ Start“ nur nach dem Nötigen: genauer Standort für die Strecke (`ACCESS_FINE_LOCATION` zusammen mit `ACCESS_COARSE_LOCATION`), „Körperliche Aktivität“ für die Schritte ab Android 10 und nur mit Schrittzähler, Benachrichtigungen ab Android 13. Der Timer startet in jedem Fall. Fehlt etwas, entfällt nur der betroffene Teil, und unter dem Timer steht ein Hinweis: „Ohne genauen Standort keine Strecke.“, „Dieses Handy hat keinen Schrittzähler.“, „Ohne „Körperliche Aktivität“ keine Schritte.“ oder „Ohne Benachrichtigungen siehst du die Aufzeichnung nicht in der Statusleiste.“ Die App prüft die Berechtigungen beim Öffnen des Timers, bei jeder Rückkehr in den Timer (etwa aus den Einstellungen), beim Start und bei „▶ Weiter“.
- **Hintergrunddienst:** Ein Foreground Service zeichnet auf, auch bei ausgeschaltetem Bildschirm, mit dem Typ `location` für die Strecke und `health` für die Schritte. Er läuft, solange der Timer läuft und nicht pausiert ist, und startet nur, wenn Strecke oder Schritte möglich sind. Die Benachrichtigung zeigt „TouchGrass zeichnet auf“, die Sportart mit Emoji und die laufende Zeit, im Kanal „Aufzeichnung“ ohne Ton. Ein Tipp darauf öffnet den Timer, auch wenn darüber das Formular zum Nachtragen offen war. Beendet Android den Dienst, startet die App ihn beim nächsten Öffnen neu, solange der Timer läuft und nicht pausiert ist.
- **Messen:** Den Standort liefert der `LocationManager` von Android alle 5 Sekunden mit hoher Genauigkeit, ab Android 12 über `FUSED_PROVIDER`, wenn das Handy ihn hat, sonst über `GPS_PROVIDER`. Punkte mit mehr als 25 m Ungenauigkeit verwirft die App, ebenso Punkte weniger als 5 m neben dem letzten behaltenen. Breite und Länge rundet sie auf 6 Nachkommastellen. Die Schritte liefert `Sensor.TYPE_STEP_COUNTER` als Differenz zum ersten Wert nach dem Start oder nach „▶ Weiter“. Springt der Zähler nach einem Neustart des Handys zurück, zählt die App ab dem neuen Wert weiter. Der Schrittzähler meldet gebündelt bis zu 5 Sekunden später, Schritte unmittelbar vor „⏸ Pause“ und „⏹ Stopp“ können deshalb fehlen.
- **Pause:** „⏸ Pause“ beendet den Dienst, die Benachrichtigung verschwindet. In der Pause entstehen weder Punkte noch Schritte. „▶ Weiter“ startet den Dienst neu und beginnt einen neuen Abschnitt der Strecke.
- **Zwischenspeicher:** Punkte und Schritte landen laufend in `track.json` in einem Ordner der App, der nicht in die Datensicherung von Android geht. Die Datei übersteht App-Ende und Prozess-Tod. Gelöscht wird sie nach erfolgreichem Speichern, bei „Verwerfen“ und beim Abmelden. Abmelden beendet auch eine laufende Aufzeichnung, egal ob von Hand, durch Konto löschen oder durch ein 401, der Timer bleibt.
- **Stopp und Formular:** „⏹ Stopp“ beendet die Aufzeichnung. Das Formular zeigt Strecke und Schritte als feste Werte, nur wenn sie mitgehen. Der Ort ist mit dem Startpunkt der Strecke vorbelegt und bleibt änderbar. „Speichern“ schickt Strecke und Schritte mit, scheitert es, bleibt alles für den nächsten Versuch. „Verwerfen“ löscht die Aufzeichnung mit dem Timer.
- **Anzeige:** Die eigenen Details und das Fenster der Karte laden die Strecke nach und zeigen sie unter dem Foto auf einer starren Karte über die volle Breite im Rahmen 4:3, ohne Wischen und Zoomen. Die Linie ist 4 dp breit, in der Hauptfarbe der App und hat runde Enden. Der Start ist ein weißer Punkt mit Rand in der Hauptfarbe, das Ziel ein Punkt in der Hauptfarbe mit weißem Rand, der Ausschnitt zeigt die ganze Strecke. Während des Ladens steht dort eine graue Fläche, scheitert es, „Strecke konnte nicht geladen werden.“ ohne „Erneut versuchen“. Verlauf und Karte laden nie Punkte.
- **Zahlen:** Kilometer mit Komma, kaufmännisch gerundet, mit zwei Nachkommastellen in Timer, Formular, Details und Fenster der Karte, mit einer in Verlauf und Statistik. Schritte mit Tausenderpunkt, „1 Schritt“ in der Einzahl.

### Gemeinsame Muster
```

**Abschnitt 6, „Paket-Struktur“.** Ersetzen:
```text
├── data/           SportApi, dto/, TokenStore, TimerStore, wartende Fotos
```
durch:
```text
├── data/           SportApi, dto/, TokenStore, TimerStore, wartende Fotos, Aufzeichnung (Track, TrackStore)
├── recording/      Hintergrunddienst, Benachrichtigung und Berechtigungen der Aufzeichnung
```

**Abschnitt 6, „Berechtigungen“ mit Zweck.** Ersetzen:
```markdown
- `INTERNET`
- `ACCESS_COARSE_LOCATION`, `ACCESS_FINE_LOCATION`, erst bei Bedarf zur Laufzeit angefragt
- Für Fotos keine: Die Fotoauswahl von Android und die Kamera-App liefern das Bild, die App braucht weder `CAMERA` noch eine Speicherberechtigung.
```
durch:
```markdown
| Berechtigung | Zweck | Anfrage |
|---|---|---|
| `INTERNET` | Backend und Kartenbilder | bei der Installation |
| `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE` | von MapLibre, Verbindungsstatus für die Kartenbilder | bei der Installation |
| `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` | Ort einer Aktivität, eigener Standort auf der Karte, Strecke (nur mit genauem Standort) | zur Laufzeit in einer Anfrage, erst beim Antippen von „📍 Mein Standort“ oder „📍 Aktueller Standort“ oder beim Start einer Sportart mit Strecke |
| `ACTIVITY_RECOGNITION` („Körperliche Aktivität“) | Schrittzähler | zur Laufzeit ab Android 10, beim Start einer Sportart mit Schritten und nur, wenn das Handy einen Schrittzähler hat |
| `POST_NOTIFICATIONS` | Benachrichtigung „TouchGrass zeichnet auf“ | zur Laufzeit ab Android 13, beim Start einer Sportart mit Strecke oder Schritten |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_LOCATION`, `FOREGROUND_SERVICE_HEALTH` | Foreground Service der Aufzeichnung, Typ `location` für die Strecke und `health` für die Schritte | bei der Installation |

Nicht verwendet werden `ACCESS_BACKGROUND_LOCATION` (die Aufzeichnung startet nur aus der geöffneten App), `WAKE_LOCK` und `HIGH_SAMPLING_RATE_SENSORS`. Für Fotos braucht die App keine Berechtigung: Die Fotoauswahl von Android und die Kamera-App liefern das Bild, die App braucht weder `CAMERA` noch eine Speicherberechtigung.
```

**Abschnitt 7, Punkte mit Hinweis zu öffentlichen Strecken.** Ersetzen:
```markdown
- Ein Foto sieht nur, wer auch die Aktivität sehen darf. Beim Verkleinern fallen alle Zusatzdaten weg, auch der Aufnahmeort. Die Fotos, die die App auf dem Handy speichert, gehen nicht in die Datensicherung von Android. Abmelden leert den Bildzwischenspeicher und löscht sie.
```
durch:
```markdown
- Ein Foto sieht nur, wer auch die Aktivität sehen darf. Beim Verkleinern fallen alle Zusatzdaten weg, auch der Aufnahmeort. Die Fotos, die die App auf dem Handy speichert, gehen nicht in die Datensicherung von Android. Abmelden leert den Bildzwischenspeicher und löscht sie.
- Strecke und Schritte zeichnet die App nur bei Sportarten auf, die dafür vorgesehen sind, und nur mit der nötigen Berechtigung. Eine Strecke sieht nur, wer auch die Aktivität sehen darf. Sie wird mit der Aktivität oder dem Konto gelöscht.
- **Öffentliche Strecken:** Bei „🌎 Öffentlich“ sehen alle die ganze Strecke, auch Start und Ziel, die oft an der Wohnung liegen. Wer das nicht will, wählt „🔒 Privat“ oder „👥 Freunde“. Dieser Hinweis steht in README, Entwurf und Projektdokumentation, die App zeigt keinen eigenen.
- Während der Aufzeichnung liegen Punkte und Schritte in einer Datei der App, die nicht in die Datensicherung von Android geht. Sie wird nach erfolgreichem Speichern, bei „Verwerfen“ und beim Abmelden gelöscht.
```

**Abschnitt 7, Tabelle.** Ersetzen:
```markdown
| Fotos zu Aktivitäten | Anzeige in Details, Verlauf und Karte | wer die Aktivität sehen darf |
| Freundschaften und Anfragen | Freunde-Funktion | die beiden Beteiligten |
```
durch:
```markdown
| Fotos zu Aktivitäten | Anzeige in Details, Verlauf und Karte | wer die Aktivität sehen darf |
| Strecke mit Distanz | Anzeige in Details und Karte, die Distanz auch in Verlauf, Statistik und Achievements | wer die Aktivität sehen darf |
| Schritte | Anzeige in Details und Karte, Statistik und Achievements | wer die Aktivität sehen darf |
| Zwischenspeicher der Aufzeichnung | Punkte und Schritte bis zum Speichern | nur die App auf dem Handy |
| Freundschaften und Anfragen | Freunde-Funktion | die beiden Beteiligten |
```

**Abschnitt 8, Backend, Unit-Tests.** Ersetzen:
```markdown
Wochengrenzen inkl. Zeitumstellung, Prüfung der Fotos (JPEG-Kennung, Seitenlänge aus dem Kopf).
```
durch:
```markdown
Wochengrenzen inkl. Zeitumstellung, Prüfung der Fotos (JPEG-Kennung, Seitenlänge aus dem Kopf), Prüfregeln für Strecke und Schritte, Distanz nach Haversine, Kilometer und Schritte pro Woche, Regeltypen für Kilometer und Schritte.
```

**Abschnitt 8, Backend, API-Tests.** Ersetzen:
```markdown
  - Foto hochladen, ersetzen, abrufen und entfernen, abrufen nur mit Sicht auf die Aktivität, zu große oder ungültige Fotos ergeben 413 oder 400
```
durch:
```markdown
  - Foto hochladen, ersetzen, abrufen und entfernen, abrufen nur mit Sicht auf die Aktivität, zu große oder ungültige Fotos ergeben 413 oder 400
  - Aktivität mit Strecke und Schritten anlegen, Strecke abrufen nur mit Sicht auf die Aktivität (privat, Freunde, öffentlich, sonst 404), ungültige Strecken oder Schritte ergeben 400 am Feld, Löschen der Aktivität oder des Kontos löscht die Strecke, Kennzeichen der Sportarten
```

**Abschnitt 8, App.** Ersetzen:
```markdown
- Unit-Tests der Größenberechnung und der Wahl der JPEG-Qualität für Fotos, Tests der wartenden Fotos mit Dateien in einem Testordner, ViewModel-Tests für das Hochladen nach dem Speichern und für Ändern, Entfernen und erneutes Hochladen in den Details.
```
durch:
```markdown
- Unit-Tests der Größenberechnung und der Wahl der JPEG-Qualität für Fotos, Tests der wartenden Fotos mit Dateien in einem Testordner, ViewModel-Tests für das Hochladen nach dem Speichern und für Ändern, Entfernen und erneutes Hochladen in den Details.
- Unit-Tests der Aufzeichnung ohne Android (Filter für Genauigkeit und Mindestabstand, Abschnitte bei Pause, Schritte auch nach einem Neustart des Zählers, Live-Distanz), Tests des Zwischenspeichers der Aufzeichnung mit einer Datei in einem Testordner, ViewModel-Tests für Timer, Formular, Details und Karten-Fenster mit Strecke und Schritten, Tests der Formate für Kilometer und Schritte. Dienst, Sensoren, Berechtigungen und Benachrichtigung prüft die Test-Checkliste von Hand.
```

**Abschnitt 9, Meilensteine: M9 statt „danach | Stretch Goals“.** Ersetzen:
```markdown
| danach | Stretch Goals | GPS-Tracking mit eigenem Entwurf |
```
durch:
```markdown
| M9 | Strecke und Schritte | Strecke per GPS und Schritte per Schrittzähler je nach Sportart in einem Foreground Service, auch bei ausgeschaltetem Bildschirm; Distanz und Schritte in Timer, Formular, Details, Karte und Statistik, die Distanz auch im Verlauf, vier Achievements |
```

Danach prüfen, dass der Entwurf keinen Statusvermerk bekommen hat und nichts Altes übrig ist:
Run: `grep -n -i -E "umgesetzt|erledigt|abgenommen|künftig|Stretch|gps_points|ohne Foreground Service" docs/superpowers/specs/2026-10-20-touchgrass-design.md`
Expected: keine Treffer.

- [ ] **Step 5: Projektdokumentation**

In der Projektdoku gilt GPS-Tracking als umgesetzt, der Schrittzähler kommt als Wunschkriterium seit dem 01.12.2026 dazu. Datenmodell (Abb. 1), Testzahlen (Step 9) und Gantt (Abb. 3) werden aktualisiert, der Hinweis zu öffentlichen Strecken steht in 3.6. Kapitel 1 bis 7 bleiben bei rund 5.000 Wörtern: Die Änderungen dieses Steps bringen zusammen 140 Wörter dazu (vorher 5.055, danach 5.195, gezählt wie bei der Kürzung: Fließtext, Tabellen, Beschriftungen und JSON, ohne die Diagramme). Darin ausgeglichen sind 32 Wörter durch zwei Kürzungen von Wiederholungen, in 5.4 und in 7.2. Step 9 ändert die Wortzahl nicht. Nichts darüber hinaus ergänzen, auch nicht zur Gesamtprüfung oder zu Michaels parallelem Laden. Die Diagramme Abb. 1 bis 5 bekommen nur Zeilen im Stil der vorhandenen. Tab. 5 und der Absatz darunter zählen diesen Plan und den Plan der Nachbesserung mit: 12 Pläne mit 84 Aufgaben. Testgetrieben sind Task 1 bis 10 dieses Plans und Task 3 bis 5 der Nachbesserung, also 67; Task 1 und 2 der Nachbesserung ergänzen nur Tests zu bestehendem Code, wie Task 1 und 3 der Nachbesserung von M8. Mit `GET /activities/{id}/route` hat die API 26 Endpunkte. Neue Abkürzungen kommen nicht hinzu, GPS steht schon im Verzeichnis. In `docs/projektdoku/dokumentation.md`, `<Datum>` und `<n>` durch die Werte aus Step 1 ersetzen:

**1 Einleitung, zweiter Absatz.** Ersetzen:
```markdown
und kann ihr optional ein Foto beifügen. Sechs Achievements (Auszeichnungen) belohnen erreichte Ziele,
```
durch:
```markdown
und kann ihr optional ein Foto beifügen. Je nach Sportart, etwa beim Gehen oder Joggen, zeichnet die App zudem Strecke und Schritte auf. Zehn Achievements (Auszeichnungen) belohnen erreichte Ziele,
```

**3.1, Wunschkriterien ohne „mit jeweils eigenem Entwurf“.** Ersetzen:
```markdown
Wunschkriterien sind die Stretch Goals: Erweiterungen, die erst nach dem MVP mit jeweils eigenem Entwurf entstehen.
```
durch:
```markdown
Wunschkriterien sind die Stretch Goals: Erweiterungen, die erst nach dem MVP entstehen.
```

**3.1, Tab. 1: GPS-Tracking umgesetzt, neue Zeile Schrittzähler.** Ersetzen:
```markdown
| Wunsch | GPS-Tracking: Strecke während der Aktivität aufzeichnen | geplant |
```
durch:
```markdown
| Wunsch | GPS-Tracking: Strecke während der Aktivität aufzeichnen | umgesetzt |
| Wunsch (seit 01.12.2026) | Schrittzähler: Schritte während der Aktivität zählen | umgesetzt |
```

**3.1, Beschriftung von Tab. 1.** Ersetzen:
```markdown
Tab. 1: Zielbestimmung, Stand 30.11.2026 (Eigendarstellung)
```
durch:
```markdown
Tab. 1: Zielbestimmung, Stand <Datum> (Eigendarstellung)
```

**3.2, Betriebsbedingungen: Die Aufzeichnung läuft auch ohne Netz.** Ersetzen:
```markdown
Ohne Netz läuft nur ein gestarteter Timer weiter, die übrigen Funktionen und die Kartenbilder brauchen das Internet.
```
durch:
```markdown
Ohne Netz laufen nur ein gestarteter Timer und seine Aufzeichnung weiter, die übrigen Funktionen und die Kartenbilder brauchen das Internet.
```

**3.4, erster Absatz.** Ersetzen:
```markdown
entsteht aus den Migrationen V1 bis V8.
```
durch:
```markdown
entsteht aus den Migrationen V1 bis V9.
```

**3.4, Abb. 1, Beziehungen.** Ersetzen:
```text
    activities ||--o| activity_photos : "hat Foto"
```
durch:
```text
    activities ||--o| activity_photos : "hat Foto"
    activities ||--o| activity_routes : "hat Strecke"
```

**3.4, Abb. 1, Tabelle `sport_types`.** Ersetzen:
```text
        NUMERIC met
    }
```
durch:
```text
        NUMERIC met
        BOOLEAN tracks_route "Strecke aufzeichnen"
        BOOLEAN counts_steps "Schritte zählen"
    }
```

**3.4, Abb. 1, Tabelle `activities`.** Ersetzen:
```text
        BIGINT photo_version "optional, Version des Fotos"
    }
```
durch:
```text
        BIGINT photo_version "optional, Version des Fotos"
        INT distance_m "optional, Distanz in Metern"
        INT steps "optional"
    }
```

**3.4, Abb. 1, neue Tabelle `activity_routes` nach `activity_photos`.** Ersetzen:
```text
    activity_photos {
        BIGINT activity_id PK, FK
        BYTEA image "JPEG, höchstens 512 Pixel"
    }
```
durch:
```text
    activity_photos {
        BIGINT activity_id PK, FK
        BYTEA image "JPEG, höchstens 512 Pixel"
    }
    activity_routes {
        BIGINT activity_id PK, FK
        TEXT segments "Strecke als JSON"
    }
```

**3.4, Beschriftung von Abb. 1.** Ersetzen:
```markdown
Abb. 1: Datenmodell nach den Migrationen V1 bis V8 (Eigendarstellung)
```
durch:
```markdown
Abb. 1: Datenmodell nach den Migrationen V1 bis V9 (Eigendarstellung)
```

**3.4, Absatz nach Abb. 1.** Ersetzen:
```markdown
damit Verlauf, Karte und Statistik keine Bilddaten laden. Löscht eine Person ihr Konto, entfernt die Datenbank über die Regel ON DELETE CASCADE ihre Aktivitäten samt Fotos, freigeschalteten Achievements und Freundschaften mit.
```
durch:
```markdown
damit Verlauf, Karte und Statistik keine Bilddaten laden. Ebenso steht eine Strecke als JSON-Text in `activity_routes`. Löscht eine Person ihr Konto, entfernt die Datenbank über die Regel ON DELETE CASCADE ihre Aktivitäten samt Fotos und Strecken, freigeschalteten Achievements und Freundschaften mit.
```

**3.5, Systemfunktionen.** Ersetzen:
```markdown
Es entscheidet nach der Sichtbarkeit, wer eine Aktivität und ihr Foto sehen darf, und berechnet die Kennzahlen nach Tab. 3.
```
durch:
```markdown
Es entscheidet nach der Sichtbarkeit, wer eine Aktivität, ihr Foto und ihre Strecke sehen darf, und berechnet die Kennzahlen nach Tab. 3.
```

**3.5, Tab. 3.** Ersetzen:
```markdown
| Achievements | freigeschaltet, sobald ein Wert (Anzahl, Minuten, kcal, Anzahl je Sportart, längste Serie) den Schwellenwert erreicht; bleiben auch nach dem Löschen der auslösenden Aktivität erhalten |
| Leaderboard | Summe der Punkte oder Minuten in Woche oder Monat, wahlweise nur unter Freunden; gleicher Wert, gleicher Rang (1, 2, 2, 4); die besten 50 und der eigene Rang |
| Statistik | Zahlen der laufenden Woche, Minuten pro Woche über acht Wochen, Aktivitäten je Sportart, kcal pro Monat über sechs Monate |
```
durch:
```markdown
| Achievements | freigeschaltet, sobald ein Wert (Anzahl, Minuten, kcal, Anzahl je Sportart, längste Serie, Kilometer, Schritte) den Schwellenwert erreicht; bleiben auch nach dem Löschen der auslösenden Aktivität erhalten |
| Leaderboard | Summe der Punkte oder Minuten in Woche oder Monat, wahlweise nur unter Freunden; gleicher Wert, gleicher Rang (1, 2, 2, 4); die besten 50 und der eigene Rang |
| Distanz | Summe der Abstände aufeinanderfolgender Punkte auf der Erdkugel ohne die Lücken in Pausen, auf Meter gerundet |
| Statistik | Zahlen der laufenden Woche, Minuten, Kilometer und Schritte pro Woche über acht Wochen, Aktivitäten je Sportart, kcal pro Monat über sechs Monate |
```

**3.5, Absatz unter Tab. 3.** Ersetzen:
```markdown
Das Leaderboard wertet keine kcal, weil sonst das Körpergewicht den Rang mitbestimmen würde.
```
durch:
```markdown
Das Leaderboard wertet keine kcal, weil sonst das Körpergewicht den Rang mitbestimmen würde. Strecke und Schritte zählen nur für Statistik und Achievements.
```

**3.5, Administratorfunktionen.** Ersetzen:
```markdown
mit einer der fünf Regeln ergänzt das Team
```
durch:
```markdown
mit einer der sieben Regeln ergänzt das Team
```

**3.6, Datenschutz mit Hinweis zu öffentlichen Strecken.** Ersetzen:
```markdown
Die Standortberechtigung fragt die App erst beim Antippen von „Mein Standort“ oder „Aktueller Standort“ ab. Fotos verlieren beim Verkleinern Zusatzdaten wie den Aufnahmeort.
```
durch:
```markdown
Die Standortberechtigung fragt die App erst bei Bedarf ab, für Schritte die Berechtigung „Körperliche Aktivität“. Fotos verlieren beim Verkleinern Zusatzdaten wie den Aufnahmeort. Bei „Öffentlich“ sieht jede angemeldete Person die Strecke mit Start und Ziel, die oft an der Wohnung liegen. Wer das nicht will, wählt „Privat“ oder „Freunde“.
```

**3.6, Tab. 4.** Ersetzen:
```markdown
| Fotos zu Aktivitäten | Anzeige in Details, Verlauf und Karte | wer die Aktivität sehen darf |
```
durch:
```markdown
| Fotos zu Aktivitäten | Anzeige in Details, Verlauf und Karte | wer die Aktivität sehen darf |
| Strecken und Schritte | Anzeige in Details, Karte und Statistik, die Distanz auch im Verlauf | wer die Aktivität sehen darf |
| Zwischenspeicher der Aufzeichnung | Punkte und Schritte bis zum Speichern | nur die App auf dem Handy |
```

**3.7, Zahl der Endpunkte (bisher 25, dazu `GET /activities/{id}/route`).** Ersetzen:
```markdown
Sie bietet 25 Endpunkte unter
```
durch:
```markdown
Sie bietet 26 Endpunkte unter
```

**3.7, Abb. 2: Die Benachrichtigung öffnet den Timer.** Ersetzen:
```text
    A --> TI[Timer]
```
durch:
```text
    A --> TI[Timer]
    BN([Benachrichtigung der Aufzeichnung]) -->|antippen| TI
```

**4.1, Tab. 5.** Ersetzen:
```markdown
| Definition | Hauptentwurf vom 20.10.2026 mit MVP, Erweiterungen, Abgrenzung, Architektur, Datenmodell und Schnittstelle; eigene Entwürfe für Freunde (02.11.2026) und Fotos (18.11.2026) |
| Planung | je Meilenstein ein Umsetzungsplan, für die Fotos dazu einer zur Nachbesserung, insgesamt 10 Pläne mit 68 Aufgaben |
```
durch:
```markdown
| Definition | Hauptentwurf vom 20.10.2026 mit MVP, Erweiterungen, Abgrenzung, Architektur, Datenmodell und Schnittstelle; eigene Entwürfe für Freunde (02.11.2026) und Fotos (18.11.2026); Entscheidungen zu Strecke und Schritten im Umsetzungsplan (01.12.2026) |
| Planung | je Meilenstein ein Umsetzungsplan, für die Fotos und für Strecke und Schritte je einer zur Nachbesserung, insgesamt 12 Pläne mit 84 Aufgaben |
```

**4.1, Absatz unter Tab. 5.** Ersetzen:
```markdown
Für 54 der 68 Aufgaben sehen die Pläne testgetriebenes Vorgehen vor
```
durch:
```markdown
Für 67 der 84 Aufgaben sehen die Pläne testgetriebenes Vorgehen vor
```

**4.2, Abb. 3.** Ersetzen:
```text
    M8 Fotos                     :done, 2026-11-18, 13d
```
durch:
```text
    M8 Fotos                     :done, 2026-11-18, 13d
    M9 Strecke und Schritte      :done, 2026-12-01, <n>d
```

**4.3, Kostenplanung: Platz für Strecken in der Datenbank.** Ersetzen:
```markdown
fasst 1 GB rechnerisch mehr als eine Million Aktivitäten oder je nach Größe 5.000 bis 15.000 Fotos.
```
durch:
```markdown
fasst 1 GB rechnerisch mehr als eine Million Aktivitäten, je nach Größe 5.000 bis 15.000 Fotos oder über 60.000 Strecken von einer Stunde.
```

**5.1.** Ersetzen:
```markdown
Im Projektverlauf kamen der Cloud-Betrieb als M6, die Freunde-Funktion als M7 und die Fotos als M8 hinzu (siehe 4.2). Wie vorgesehen erhielten die Stretch Goals „Freunde“ (02.11.2026) und „Fotos“ (18.11.2026) eigene Entwürfe. Für das dritte, das GPS-Tracking, fehlt der Entwurf noch.
```
durch:
```markdown
Im Projektverlauf kamen die Meilensteine M6 bis M9 hinzu (siehe 4.2). Die Stretch Goals „Freunde“ (02.11.2026) und „Fotos“ (18.11.2026) erhielten wie vorgesehen eigene Entwürfe. Für Strecke und Schritte hielt das Team die Entscheidungen am 01.12.2026 direkt im Umsetzungsplan fest.
```

**5.2, was auf dem Handy liegt.** Ersetzen:
```markdown
Auf dem Handy speichert die App nur das Anmeldetoken, den Zustand des Timers, Fotos bis zum Hochladen und zwischengespeicherte Bilder.
```
durch:
```markdown
Auf dem Handy speichert die App nur das Anmeldetoken, den Zustand des Timers, die laufende Aufzeichnung, Fotos bis zum Hochladen und zwischengespeicherte Bilder.
```

**5.2, Abb. 4.** Ersetzen:
```text
        store[("DataStore<br/>Token, Timer")]
        screens <--> vms
        vms --> retrofit
        vms --> store
```
durch:
```text
        store[("DataStore<br/>Token, Timer")]
        rec["RecordingService<br/>(GPS, Schrittzähler)"]
        files[("Dateien<br/>Aufzeichnung, Fotos")]
        screens <--> vms
        vms --> retrofit
        vms --> store
        vms --> rec
        rec --> files
        vms --> files
```

**5.2, Abb. 5, Anfrage vom Timer mit Strecke und Schritten.** Ersetzen:
```text
    VM->>API: createActivity(request)
```
durch:
```text
    VM->>API: createActivity(request), vom Timer mit Strecke und Schritten
```

**5.2, Abb. 5, Distanz und Strecke im Backend.** Ersetzen:
```text
        AS->>AS: kcal, Wochenziel-Bonus und Punkte berechnen
        AS->>DB: Aktivität mit kcal und Punkten speichern
```
durch:
```text
        AS->>AS: kcal, Wochenziel-Bonus, Punkte und Distanz berechnen
        AS->>DB: Aktivität mit kcal und Punkten, dazu die Strecke, in einer Transaktion speichern
```

**5.2, Abb. 5, Aufzeichnung zurücksetzen.** Ersetzen:
```text
        VM->>VM: Timer zurücksetzen (falls vom Timer)
```
durch:
```text
        VM->>VM: Timer und Aufzeichnung zurücksetzen (falls vom Timer)
```

**5.2, Timer und Hintergrunddienst.** Ersetzen:
```markdown
So bleibt die Zeitmessung auch nach dem Schließen der App erhalten, ohne dauerhaft laufenden Hintergrunddienst.
```
durch:
```markdown
So bleibt die Zeitmessung auch nach dem Schließen der App erhalten. Strecke und Schritte misst dagegen ein Hintergrunddienst mit dauerhafter Benachrichtigung, auch bei ausgeschaltetem Bildschirm.
```

**5.3.** Ersetzen:
```markdown
die Karte, Detail-Screen und Fotos gemeinsam nutzen.
```
durch:
```markdown
die Karte, Detail-Screen, Fotos und Strecken gemeinsam nutzen.
```

**5.4, Ausgleich: Der Satz zu den Testbibliotheken entfällt, Tab. 8 nennt sie in der Spalte „Werkzeuge“.** Ersetzen:
```markdown
Für die automatisierten Tests nutzte das Team die Testbibliotheken kotlin.test im Backend und JUnit 4 in der App. Tab. 8 fasst die Tests zusammen.
```
durch:
```markdown
Tab. 8 fasst die Tests zusammen.
```

**6.1, Tab. 9.** Ersetzen:
```markdown
| MapLibre Compose 0.12.1 | Karte mit Markierungen | kostenlose Kartendaten von OpenFreeMap (siehe 2.3) |
```
durch:
```markdown
| MapLibre Compose 0.12.1 | Karte mit Markierungen und Strecken | kostenlose Kartendaten von OpenFreeMap (siehe 2.3) |
```

**7.1.** Ersetzen:
```markdown
Den Test mit zwei Handys bestand die App am 04.11.2026, die Foto-Funktion am 01.12.2026.
```
durch:
```markdown
Den Test mit zwei Handys bestand die App am 04.11.2026, die Foto-Funktion am 01.12.2026. Strecke und Schritte sind umgesetzt und automatisiert getestet, ihr Test mit zwei Handys steht noch aus.
```

**7.2, Ausgleich: Die Einzelheiten zu den Tarifen stehen schon in 3.2 und 4.3.** Ersetzen:
```markdown
Drittens setzen die kostenlosen Tarife Grenzen. Der Server wechselt nach 15 Minuten ohne Anfrage in einen Ruhezustand, die erste Anfrage danach dauert etwa eine Minute, und die Datenbank fasst höchstens 1 GB (siehe 3.2 und 4.3).
```
durch:
```markdown
Drittens setzen die kostenlosen Tarife Grenzen, etwa den Ruhezustand des Servers und 1 GB Speicher für die Datenbank (siehe 3.2 und 4.3).
```

**7.3.** Ersetzen:
```markdown
Als Nächstes bereitet das Team die Präsentation vor. Danach ist das GPS-Tracking vorgesehen, für das noch ein eigener Entwurf nötig ist.
```
durch:
```markdown
Als Nächstes testet das Team Strecke und Schritte mit zwei Handys und bereitet die Präsentation vor.
```

- [ ] **Step 6: Übergabe**

In `docs/uebergabe.md`, `<Datum>` und `<Zeitraum>` durch die Werte aus Step 1 ersetzen. Liegt dieser Plan nicht unter `docs/superpowers/plans/2026-12-01-m9-strecke-schritte.md`, hier und im Hauptentwurf (Step 4, Abschnitt 1) den tatsächlichen Dateinamen eintragen. Die Entscheidungen zu M9 kommen als eigene Zeilen vor „Arbeitsweise“: Hintergrunddienst, Bordmittel, Zuordnung per Migration, Strecke als JSON, Wertung nur nach Dauer, Zwischenspeicher, Auslieferung erst des Backends und kein eigener Entwurf. Unter „Offene Punkte“ stehen die Prüfungen von Hand, die weder Tests noch Testcheckliste abdecken, darunter die Handtests 1 bis 5 der Gesamtprüfung, dazu der Fall, dass das Backend nach dem Push nicht startet, und ein seltener Randfall. Die Erledigt-Zeile und „Relevante Dateien“ nennen auch den Plan der Nachbesserung, „Stand in Kürze“ nennt Michaels paralleles Laden vom 01.12.

**Kopf (entfällt, wenn `<Datum>` der 01.12.2026 ist).** Ersetzen:
```markdown
Stand: 01.12.2026.
```
durch:
```markdown
Stand: <Datum>.
```

**„Ziel“.** Ersetzen:
```markdown
- Ein Foto pro Aktivität aus Galerie oder Kamera, sichtbar für alle, die die Aktivität sehen dürfen
```
durch:
```markdown
- Ein Foto pro Aktivität aus Galerie oder Kamera, sichtbar für alle, die die Aktivität sehen dürfen
- Strecke per GPS und Schritte per Schrittzähler je nach Sportart, auch bei ausgeschaltetem Bildschirm, mit Kilometern und Schritten pro Woche und vier Achievements
```

**„Stand in Kürze“.** Ersetzen:
```markdown
- **Fertig und auf zwei Handys getestet:** das MVP aus Konten, Aktivitäten, Timer und Karte, Erfolgen, Statistik und Betrieb in der Cloud, dazu die Erweiterungen Freunde und Fotos.
```
durch:
```markdown
- **Fertig und auf zwei Handys getestet:** das MVP aus Konten, Aktivitäten, Timer und Karte, Erfolgen, Statistik und Betrieb in der Cloud, dazu die Erweiterungen Freunde und Fotos.
- **Gebaut, noch nicht auf den Handys getestet:** Strecke und Schritte (M9), zusammengeführt mit Michaels Änderung vom 01.12.: Screens laden ihre Daten gleichzeitig, die Sportarten einmal pro Start.
```

**„Erledigt“, neue Zeile für M9.** Ersetzen:
```markdown
| M8 Fotos | 18.11. bis 30.11. | Ein Foto pro Aktivität aus Galerie oder Kamera, verkleinert auf höchstens 512 Pixel, in der Datenbank, sichtbar in Details, Verlauf und Karte; nach der Gesamtprüfung nachgebessert, ein Foto wartet nach Netz- oder Serverfehlern auf „Foto erneut hochladen“ | `plans/2026-11-18-m8-fotos.md`, `plans/2026-11-25-m8-nachbesserung.md` |
```
durch:
```markdown
| M8 Fotos | 18.11. bis 30.11. | Ein Foto pro Aktivität aus Galerie oder Kamera, verkleinert auf höchstens 512 Pixel, in der Datenbank, sichtbar in Details, Verlauf und Karte; nach der Gesamtprüfung nachgebessert, ein Foto wartet nach Netz- oder Serverfehlern auf „Foto erneut hochladen“ | `plans/2026-11-18-m8-fotos.md`, `plans/2026-11-25-m8-nachbesserung.md` |
| M9 Strecke und Schritte | <Zeitraum> | Strecke per GPS und Schritte per Schrittzähler je nach Sportart in einem Hintergrunddienst mit Benachrichtigung, Migration V9, Distanz und Schritte in Timer, Formular, Details, Karte, Verlauf und Statistik, vier neue Achievements; ohne eigenen Entwurf, die Entscheidungen stehen im Plan; nach der Gesamtprüfung nachgebessert: Karten-Fenster gibt die Karte frei, ein verspäteter Start des Dienstes zeichnet nicht weiter, Tests geschärft | `plans/2026-12-01-m9-strecke-schritte.md`, `plans/2026-12-02-m9-nachbesserung.md` |
```

**„Architektur“, App.** Ersetzen:
```markdown
MapLibre Compose für die Karte, Vico für die Diagramme, Coil für die Fotos.
```
durch:
```markdown
MapLibre Compose für die Karte, Vico für die Diagramme, Coil für die Fotos. Strecke und Schritte zeichnet ein Foreground Service mit dem Standortdienst und dem Schrittzähler von Android auf und puffert sie in `track.json`.
```

**„Entscheidungen und Begründungen“, Sichtbarkeit.** Ersetzen:
```markdown
| Karte, Details und Fotos können nicht voneinander abweichen. |
```
durch:
```markdown
| Karte, Details, Fotos und Strecken können nicht voneinander abweichen. |
```

**„Entscheidungen und Begründungen“, neue Zeilen zu M9 vor „Arbeitsweise“.** Ersetzen:
```markdown
| Arbeitsweise: Entwurf, Plan, Umsetzung mit Tests zuerst, ein Commit pro Aufgabe, alles direkt auf `master`. Gepusht wird von Hand. | Kleine, nachvollziehbare Schritte. Jeder Push mit Änderungen unter `backend/` löst einen Deploy aus, das soll bewusst geschehen. |
```
durch:
```markdown
| Strecke und Schritte zeichnet ein Foreground Service mit dauerhafter Benachrichtigung auf, auch bei ausgeschaltetem Bildschirm. Den Timer selbst rechnet die App weiter ohne Dienst aus den gespeicherten Zeitpunkten. | Ohne Dienst bekommt eine App im Hintergrund nur wenige Standorte pro Stunde, und der Schrittzähler zählt nur, solange eine App bei ihm angemeldet ist. |
| Standort über den `LocationManager` von Android, Schritte über `Sensor.TYPE_STEP_COUNTER`, ohne Google-Play-Dienste, ohne Health Connect und ohne neue Bibliothek. | Keine weitere Abhängigkeit, und die Bibliotheken bleiben passend zu Kotlin 2.2.10. |
| Welche Sportart Strecke und Schritte aufzeichnet, steht per Migration in `sport_types`: Gehen, Joggen, Wandern und Golf beides, Radfahren, Reiten, Rudern und Skifahren nur die Strecke. Es gibt keine Schalter, nachgetragene Aktivitäten haben nie Strecke oder Schritte. | Eine andere Zuordnung braucht nur eine neue Migration, kein App-Update. |
| Die Strecke geht mit `POST /api/activities` mit. Das Backend prüft sie, rechnet die Distanz und speichert sie als JSON-Text in `activity_routes`, eine Zeile je Aktivität. Danach lässt sie sich nicht mehr ändern. | Rund fünfmal kleiner als eine Zeile je Punkt, ein Lesezugriff je Aktivität, die Statistik nutzt `distance_m`. Aktivitäten bleiben unveränderlich. |
| Punkte, kcal, Wochenziel und Leaderboard zählen weiter nur die Dauer. Strecke und Schritte zählen für „Kilometer pro Woche“, „Schritte pro Woche“ und vier Achievements. | So entschieden am 01.12.2026. Die Wertung bleibt für Sportarten ohne Aufzeichnung gleich. |
| Während der Aufzeichnung puffert die App Punkte und Schritte in `noBackupFilesDir/track.json`. Gelöscht wird die Datei nach erfolgreichem Speichern, bei „Verwerfen“ und beim Abmelden. | Die Aufzeichnung übersteht App-Ende und Prozess-Tod, und ein gescheitertes Speichern verliert nichts, außer ein 401 meldet die App dabei ab. |
| Für M9 kommt erst das Backend in die Cloud, dann die App auf die Handys. | Ein altes Backend lehnt die neuen Felder mit 400 „Ungültige Anfrage.“ ab, alte Apps laufen mit dem neuen Backend weiter. |
| M9 hat keinen eigenen Entwurf. Alle Entscheidungen stehen im Plan `plans/2026-12-01-m9-strecke-schritte.md`, den Stand beschreibt der Hauptentwurf. | Wunsch des Teams vom 01.12.2026. |
| Arbeitsweise: Entwurf, Plan, Umsetzung mit Tests zuerst, ein Commit pro Aufgabe, alles direkt auf `master`. Gepusht wird von Hand. | Kleine, nachvollziehbare Schritte. Jeder Push mit Änderungen unter `backend/` löst einen Deploy aus, das soll bewusst geschehen. |
```

**„Offene Punkte“, Strecke und Schritte mit den Prüfungen von Hand.** Ersetzen:
```markdown
- **GPS-Tracking und Schrittzähler:** nächste Erweiterungen nach Freunden und Fotos, brauchen einen eigenen Entwurf.
```
durch:
```markdown
- **Strecke und Schritte (M9):** gebaut und automatisch getestet, noch nicht gepusht. Nach dem Push zuerst prüfen, dass `/api/health` den gepushten Commit nennt: Render baut das Backend neu, und Flyway spielt V9 bei Neon ein. Erst dann die neue App auf beide Handys bringen, denn das alte Backend lehnt Strecke und Schritte mit 400 ab. Bleibt unter `commit` der alte Stand, weil die neue Version nicht startet, kann Flyway V9 trotzdem schon eingespielt haben. Dann scheitert das alte Backend an den neuen Achievements („Erfolge“ und Speichern mit 500, die Aktivität ist trotzdem gespeichert). In dem Fall die Logs bei Render ansehen und die App bis zur Behebung nicht benutzen. Danach den Abschnitt „9. Strecke und Schritte“ der Testcheckliste mit zwei Handys durchgehen. Ein seltener Randfall bleibt: Endet die App genau beim Pausieren oder Stoppen, kann nach dem nächsten Öffnen der Timer laufen, ohne dass etwas aufgezeichnet wird; „⏸ Pause“ und „▶ Weiter“ beheben das. Außerdem einmal von Hand prüfen und im Projekttagebuch festhalten, was weder Tests noch Testcheckliste abdecken:
  - Neustart des Handys während der Aufzeichnung: Nach dem Öffnen von TouchGrass ist die Benachrichtigung wieder da, die Strecke hat eine Lücke, und die Schritte zählen ab dem neuen Stand weiter.
  - Samsung mit Akku „Eingeschränkt“ (Einstellungen → Apps → TouchGrass → Akku): zehn Minuten mit ausgeschaltetem Bildschirm gehen und notieren, ob die Strecke Lücken hat. Dann mit „Nicht eingeschränkt“ wiederholen.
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
```

**„Nächste Schritte“.** Ersetzen:
```markdown
1. GPS-Tracking und Schrittzähler entwerfen und umsetzen.
```
durch:
```markdown
1. Pushen, unter `/api/health` den Commit prüfen, erst dann beide Handys aktualisieren und den Abschnitt „9. Strecke und Schritte“ der Testcheckliste sowie die Prüfungen von Hand unter „Offene Punkte“ durchgehen.
```

**„Relevante Dateien“, Pläne.** Ersetzen:
```markdown
| `docs/superpowers/plans/` | Umsetzungspläne M0 bis M8 |
```
durch:
```markdown
| `docs/superpowers/plans/` | Umsetzungspläne M0 bis M9 |
| `docs/superpowers/plans/2026-12-01-m9-strecke-schritte.md` | Plan M9 Strecke und Schritte mit allen Entscheidungen dazu, einen eigenen Entwurf gibt es nicht |
| `docs/superpowers/plans/2026-12-02-m9-nachbesserung.md` | Plan der Nachbesserung M9 nach der Gesamtprüfung |
```

**„Relevante Dateien“, README.** Ersetzen:
```markdown
| `README.md` | Starten, Cloud, App auf andere Handys bringen, Datenschutz, Bewusste Grenzen |
```
durch:
```markdown
| `README.md` | Starten, Cloud, App auf andere Handys bringen, Datenschutz, Berechtigungen, Bewusste Grenzen |
```

**„Relevante Dateien“, Migrationen.** Ersetzen:
```markdown
| `backend/src/main/resources/db/migration/` | Flyway-Migrationen V1 bis V8 |
```
durch:
```markdown
| `backend/src/main/resources/db/migration/` | Flyway-Migrationen V1 bis V9 |
```

**„Relevante Dateien“, App.** Ersetzen:
```markdown
| `app/src/main/java/de/touchgrass/` | App: `data/` (API, Login, Timer, wartende Fotos), `ui/` (Screens), `ui/photo/` (Fotos auswählen und verkleinern), `ui/theme/` (Farben) |
```
durch:
```markdown
| `app/src/main/java/de/touchgrass/` | App: `data/` (API, Login, Timer, wartende Fotos, Aufzeichnung), `recording/` (Hintergrunddienst für Strecke und Schritte), `ui/` (Screens), `ui/photo/` (Fotos auswählen und verkleinern), `ui/theme/` (Farben) |
```

**„Abläufe“, Auslieferung.** Ersetzen:
```markdown
`commit` muss der gepushte sein, sonst bei Render „Manual Deploy → Deploy latest commit“.
```
durch:
```markdown
`commit` muss der gepushte sein, sonst bei Render „Manual Deploy → Deploy latest commit“. Bringt ein Meilenstein neue Felder der API, kommt die neue App erst danach auf die Handys, weil ein altes Backend unbekannte Felder mit 400 ablehnt.
```

**„Abläufe“, Fehler bei der Aufzeichnung.** Ersetzen:
```markdown
- **Fehler bei Fotos suchen:** Warum ein Foto nicht lesbar war oder das Leeren des Bildzwischenspeichers scheiterte, schreibt die App mit dem Tag `TouchGrass` ins Log von Android, in Android Studio im Fenster Logcat.
```
durch:
```markdown
- **Fehler bei Fotos suchen:** Warum ein Foto nicht lesbar war oder das Leeren des Bildzwischenspeichers scheiterte, schreibt die App mit dem Tag `TouchGrass` ins Log von Android, in Android Studio im Fenster Logcat.
- **Fehler bei der Aufzeichnung suchen:** Kann Android den Hintergrunddienst nicht starten oder die App `track.json` nicht schreiben, steht das ebenfalls mit dem Tag `TouchGrass` im Log. Die laufende Aufzeichnung liegt im Device Explorer von Android Studio unter `/data/data/de.touchgrass/no_backup/track.json`.
```

- [ ] **Step 7: Beide Testsuiten komplett ausführen**

Im Terminal-Panel, nacheinander und in einem eigenen Tab. `--rerun` erzwingt einen frischen Lauf, damit die Testberichte von heute stammen, auch wenn Gradle die Tests sonst für aktuell hielte.

Run (Backend): `$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'; Set-Location 'C:\Users\nils.appel\StudioProjects\My_Application\backend'; .\gradlew.bat --no-daemon -q test --rerun`
Expected: keine Fehlermeldung, Exit-Code 0.

Run (App): `$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'; Set-Location 'C:\Users\nils.appel\StudioProjects\My_Application'; .\gradlew.bat --no-daemon -q assembleDebug :app:testDebugUnitTest --rerun`
Expected: keine Fehlermeldung, Exit-Code 0, die APK liegt in `app\build\outputs\apk\debug\app-debug.apk`.

- [ ] **Step 8: Testzahlen aus den Testberichten ablesen**

Das Skript aus Task 8 Step 8 des Plans M8 ordnet jeden Test aus `build/test-results` der Zeile von Tab. 8 zu, in der solche Tests bisher gezählt wurden. Backend: Paket `logic` sind Rechenregeln (`B-Rechen`), `*ValidationTest` und `PhotoRulesTest` Prüfregeln (`B-Pruef`), die Pakete `auth`, `config`, `db` und der Test `Flyway legt alle Sportarten an` Konfiguration, Datenbankstart, Sicherheit (`B-Konfig`), alles andere API-Tests (`B-API`). App: `*ViewModelTest` sind ViewModels (`A-VM`), Paket `data` die Datenschicht (`A-Daten`), alles andere Rechen- und Anzeigeregeln (`A-Regeln`). Ausgenommen ist im Paket `data` wie bisher `TimerStateTest` und neu `TrackTest`: Beide prüfen eine reine Rechnung ohne Datei und Netz, deshalb zählen sie zu den Rechen- und Anzeigeregeln. `TrackTest` ist die einzige Änderung am Skript. Auf die Berichte vor M9 angewandt, liefert es genau die bisherigen Zahlen von Tab. 8 (82, 29, 14, 15, 79, 36, 37), denn `TrackTest` gab es da noch nicht.

Run (PowerShell, Wurzelordner):
```powershell
$results = foreach ($dir in 'backend\build\test-results\test', 'app\build\test-results\testDebugUnitTest') {
    foreach ($file in Get-ChildItem $dir -Filter 'TEST-*.xml') {
        $suite = ([xml](Get-Content $file.FullName -Raw -Encoding UTF8)).DocumentElement
        foreach ($case in $suite.SelectNodes('testcase')) {
            $class = $case.GetAttribute('classname')
            $key = if ($dir -like 'backend*') {
                if ($class -like 'de.touchgrass.logic.*') { 'B-Rechen' }
                elseif ($class -like '*ValidationTest' -or $class -like '*.PhotoRulesTest') { 'B-Pruef' }
                elseif ($class -match '^de\.touchgrass\.(auth|config|db)\.' -or $case.GetAttribute('name') -like 'Flyway legt alle Sportarten an*') { 'B-Konfig' }
                else { 'B-API' }
            } elseif ($class -like '*ViewModelTest') { 'A-VM' }
            elseif ($class -like 'de.touchgrass.data.*' -and $class -notin 'de.touchgrass.data.TimerStateTest', 'de.touchgrass.data.TrackTest') { 'A-Daten' }
            else { 'A-Regeln' }
            [pscustomobject]@{ Key = $key; Failed = $null -ne $case.SelectSingleNode('failure|error'); Time = $suite.GetAttribute('timestamp') }
        }
    }
}
$results | Group-Object Key | Sort-Object Name | Format-Table Name, Count -AutoSize
$results | Group-Object { $_.Key.Substring(0, 1) } | ForEach-Object {
    '{0}-Summe {1}, fehlgeschlagen {2}, letzter Lauf {3}' -f $_.Name, $_.Count, @($_.Group | Where-Object Failed).Count, ($_.Group.Time | Sort-Object)[-1]
}
```
Expected: eine Tabelle mit `A-Daten` 47, `A-Regeln` 56, `A-VM` 102, `B-API` 93, `B-Konfig` 15, `B-Pruef` 16 und `B-Rechen` 35. Darunter `B-Summe 159, fehlgeschlagen 0, letzter Lauf …` und `A-Summe 205, fehlgeschlagen 0, letzter Lauf …`, beide mit dem heutigen Datum (Uhrzeit in UTC). Die Zahlen folgen aus der Testliste des Schnittstellenvertrags (Abschnitt 12) mit dem einen neuen Test der Nachbesserung und den acht Tests aus Michaels parallelem Laden: Backend API-Tests 82 + 11 (`SportRoutesTest` 1, `RouteRoutesTest` 5, `RouteAccessTest` 4, `StatsRoutesTest` 1), Rechenregeln 29 + 6 (`AchievementRulesTest` 1, `RouteDistanceTest` 3, `StatisticsTest` 2), Prüfregeln 14 + 2 (`ActivityValidationTest`); App ViewModels 79 + 23 (`TimerViewModelTest` 6, `RecordViewModelTest` 7, davon 1 aus der Nachbesserung, `ActivityDetailViewModelTest` 4 und `MapViewModelTest` 3, davon je 1 von Michael, `HistoryViewModelTest`, `ProfileViewModelTest` und `StatsViewModelTest` je 1 von Michael), Datenschicht 36 + 11 (`SportApiTest` 3, `TrackStoreTest` 5, `CachingSportApiTest` 3 von Michael), Rechen- und Anzeigeregeln 37 + 19 (`ActivityFormatTest` 3, `TrackTest` 6, `RecorderTest` 3, `RecordingFormatTest` 2, `RouteDataTest` 2, `MapDataTest` 1, `StatsFormatTest` 1, `AchievementsFormatTest` 1). Weicht eine Zahl ab, erst den Grund klären; eingetragen werden in Step 9 immer die abgelesenen Zahlen. Ist `fehlgeschlagen` irgendwo größer als 0, hier anhalten und den Fehler beheben.

- [ ] **Step 9: Testzahlen eintragen**

Jedes `<B-…>` und `<A-…>` durch die Anzahl aus Step 8 ersetzen, `<Datum>` durch den Wert aus Step 1. Die Testcheckliste hat seit Step 3 68 Prüfpunkte. In `docs/projektdoku/dokumentation.md`:

**5.4, Tab. 8 mit Beschriftung und dem Absatz darunter.** Ersetzen:
```markdown
| Backend: API-Tests der Endpunkte | Ktor-Testumgebung, eingebettetes PostgreSQL | 82 |
| Backend: Rechenregeln | kotlin.test | 29 |
| Backend: Prüfregeln für Eingaben | kotlin.test | 14 |
| Backend: Konfiguration, Datenbankstart, Sicherheit | kotlin.test | 15 |
| App: ViewModels | JUnit 4, Fake-API | 79 |
| App: Datenschicht | JUnit 4, teils MockWebServer | 36 |
| App: Rechen- und Anzeigeregeln | JUnit 4 | 37 |
| Von Hand: Testcheckliste | zwei Handys, zwei Konten | 56 Prüfpunkte |

Tab. 8: Tests nach Art, Stand 30.11.2026 (Eigendarstellung)

Zusammen sind es 140 automatisierte Tests im Backend und 152 in der App. Laut den Testberichten des Build-Werkzeugs Gradle endeten die letzten Läufe beider Teile am 30.11.2026 ohne Fehlschlag.
```
durch:
```markdown
| Backend: API-Tests der Endpunkte | Ktor-Testumgebung, eingebettetes PostgreSQL | <B-API> |
| Backend: Rechenregeln | kotlin.test | <B-Rechen> |
| Backend: Prüfregeln für Eingaben | kotlin.test | <B-Pruef> |
| Backend: Konfiguration, Datenbankstart, Sicherheit | kotlin.test | <B-Konfig> |
| App: ViewModels | JUnit 4, Fake-API | <A-VM> |
| App: Datenschicht | JUnit 4, teils MockWebServer | <A-Daten> |
| App: Rechen- und Anzeigeregeln | JUnit 4 | <A-Regeln> |
| Von Hand: Testcheckliste | zwei Handys, zwei Konten | 68 Prüfpunkte |

Tab. 8: Tests nach Art, Stand <Datum> (Eigendarstellung)

Zusammen sind es <B-Summe> automatisierte Tests im Backend und <A-Summe> in der App. Laut den Testberichten des Build-Werkzeugs Gradle endeten die letzten Läufe beider Teile am <Datum> ohne Fehlschlag.
```

In `docs/uebergabe.md`:

**„Stand in Kürze“, Tests (heute mit der Zahl 160 aus Michaels parallelem Laden, danach erwartet „159 im Backend und 205 in der App“).** Ersetzen:
```markdown
- **Tests:** 140 im Backend und 160 in der App, alle grün.
```
durch:
```markdown
- **Tests:** <B-Summe> im Backend und <A-Summe> in der App, alle grün.
```

- [ ] **Step 10: Projekttagebuch**

In `docs/projektdoku/projekttagebuch.md` kommt der Punkt nach der Regel der Ausführungshinweise als letzte Zeile ans Ende des Abschnitts des Arbeitstags. Am 02.12.2026 ist das der letzte Abschnitt der Datei, `## 02.12.2026 – M9 Strecke und Schritte`. Der neue Punkt kommt dort ans Ende: nach dem Punkt „**Zusammengeführt mit dem parallelen Laden:** …“, im Stand `f3f2a36` die letzte Zeile der Datei, und nach den Punkten, die der Commit mit der Anpassung dieses Plans und Task 5 der Nachbesserung dahinter gesetzt haben. Gibt es für `<Datum>` noch keinen Abschnitt, etwa weil Task 11 an einem späteren Tag läuft, am Ende der Datei nach einer Leerzeile `## <Datum> – M9 Strecke und Schritte` anlegen und den Punkt darunter setzen. Alle übrigen Zeilen bleiben unverändert, auch Michaels Abschnitt `## 01.12.2026 – Schnelleres Laden der Screens`. Die Datei hat CRLF-Zeilenenden, der neue Punkt auch. Text, mit `<B-Summe>` und `<A-Summe>` aus Step 8:
```markdown
- **M9 Strecke und Schritte abgeschlossen:** README (Datenschutz mit deutlichem Hinweis zu öffentlichen Strecken, Berechtigungen mit Zweck, Bewusste Grenzen), Testcheckliste mit neuem Abschnitt „9. Strecke und Schritte“, Hauptentwurf mit allen Entscheidungen zu Strecke und Schritten, Übergabe und Projektdokumentation auf den Stand gebracht. Aus der Gesamtprüfung kamen drei Bewusste Grenzen und weitere Prüfungen von Hand dazu, die Übergabe nennt auch Michaels paralleles Laden. Beide Testsuiten komplett grün: <B-Summe> Tests im Backend, <A-Summe> in der App. Offen sind der Push mit Blick auf `/api/health`, erst danach die App auf beiden Handys, der Test mit zwei Handys und die Prüfungen von Hand aus der Übergabe.
```

- [ ] **Step 11: Kontrolle vor dem Commit**

Run:
```bash
grep -n -E "<(Datum|Zeitraum|n|[AB]-[A-Za-z]+)>" README.md docs/testcheckliste.md docs/superpowers/specs/2026-10-20-touchgrass-design.md docs/uebergabe.md docs/projektdoku/dokumentation.md docs/projektdoku/projekttagebuch.md
git status --short
git ls-files docs/superpowers/plans
```
Expected: `grep` findet nichts. `git status` zeigt die sechs Dateien dieser Aufgabe als geändert (` M`); steht dort mehr, vor dem Commit klären, woher es kommt. `git ls-files` nennt zwölf Pläne, darunter diesen Plan und den Plan der Nachbesserung unter den Namen, die Erledigt-Tabelle und „Relevante Dateien“ der Übergabe nennen. Fehlt einer, nicht committen, sondern den User fragen: Projektdoku und Übergabe zählen und verlinken beide.

- [ ] **Step 12: Commit**

```bash
F="README.md docs/testcheckliste.md docs/superpowers/specs/2026-10-20-touchgrass-design.md docs/uebergabe.md docs/projektdoku/dokumentation.md docs/projektdoku/projekttagebuch.md"
git add $F && git commit -m "Doku: Strecke und Schritte in README, Testcheckliste, Entwurf, Übergabe und Projektdoku" -m "Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>" -- $F
```

- [ ] **Step 13: Hinweis an den User**

Nicht pushen. `git rev-parse HEAD` ausführen und den Push-Stand wie in Step 1 erneut prüfen (`git log --oneline origin/master..HEAD`, `git log --oneline --merges origin/master..HEAD`, Reflog von `origin/master`, `/api/health`). Nach dem Commit dieser Aufgabe steht in `git status -sb` immer `[ahead …]`, das allein sagt also nichts. Wurde schon gepusht, den ersten Satz und Punkt 1 unten an den tatsächlichen Stand anpassen und gleich `/api/health` prüfen. Dem User schreiben, mit der Ausgabe von `git rev-parse HEAD` statt `<Hash>` und den Zahlen aus Step 8:

> M9 Strecke und Schritte ist fertig und committet, gepusht ist noch nichts. Beide Testsuiten sind grün: <B-Summe> Tests im Backend, <A-Summe> in der App.
>
> Eure Schritte, bitte in dieser Reihenfolge:
> 1. Pushen. Render baut das Backend neu, das dauert einige Minuten. Beim ersten Start spielt Flyway bei Neon die Migration V9 ein: die Kennzeichen der Sportarten, die Spalten `distance_m` und `steps`, die Tabelle `activity_routes` und die vier neuen Achievements. Bis Punkt 2 erledigt ist, die App nicht benutzen: Solange Render umschaltet, antwortet noch das alte Backend und scheitert an den neuen Achievements.
> 2. Danach https://touchgrass-backend-pfz7.onrender.com/api/health aufrufen, oder mir Bescheid geben, dann prüfe ich es. Unter `commit` muss `<Hash>` stehen. Steht dort ein älterer Commit, bei Render „Manual Deploy → Deploy latest commit“ wählen. Erst wenn der richtige Commit dasteht, die neue App installieren, denn das alte Backend lehnt Strecke und Schritte mit 400 „Ungültige Anfrage.“ ab.
> 3. Beide Handys aktualisieren: das erste per USB mit ▶ Run, das zweite per USB oder mit der neuen APK (README, „App auf andere Handys bringen“). Alte App-Versionen laufen mit dem neuen Backend weiter, zeichnen aber nichts auf.
> 4. In `docs/testcheckliste.md` die Vorbereitung prüfen (die Route im Emulator braucht nur der letzte Punkt von Abschnitt 9) und den Abschnitt „9. Strecke und Schritte“ mit beiden Handys durchgehen. Das erste Handy ist dafür etwa zehn Minuten draußen. Für eine Vorführung zeichnet `lisa_k` den Spaziergang vorher draußen auf, öffentlich und nicht an einer Wohnung beginnend; in der Vorführung zeigt ihr im Raum nur kurz den Start und danach diesen Spaziergang.
> 5. Danach die Prüfungen von Hand unter „Offene Punkte“ in `docs/uebergabe.md` einmal durchgehen und das Ergebnis im Projekttagebuch festhalten, oder es mir sagen, dann trage ich es ein.
