# TouchGrass – Entwurf „Hinweis zum Energiesparmodus“

Nachtrag zu M9 „Strecke und Schritte“. Grundlage sind der Hauptentwurf `2026-10-20-touchgrass-design.md` und die Messung der Streckenpunkte vom 09.12.2026.

## 1. Ziel und Umfang

- Der Timer zeigt einen Hinweis, wenn eine Strecke aufgezeichnet wird und der Energiesparmodus von Android den Standort einschränkt.
- Der Hinweis erscheint und verschwindet sofort, wenn der Energiesparmodus umgestellt wird, auch über die Schnellleiste.
- Backend und API bleiben unverändert. Die App liest nur den Zustand des Handys und speichert oder sendet davon nichts.

**Nicht geplant:** ein Hinweis vor dem Start oder in der Benachrichtigung, ein Knopf zu den Einstellungen, Hinweise bei Akku „Eingeschränkt“ oder ausgeschaltetem Standort, Änderungen am Filter der Strecke.

## 2. Befund

Eine Messversion der App schrieb auf dem Galaxy A34 (Android 15) die Punkte der App (FUSED, alle 5 s), reine GPS-Punkte (jede Sekunde) und den Zustand der Satelliten mit.

- **Gang mit Energiesparmodus (12:00 bis 12:22 Uhr):** Die Richtlinie des Energiesparmodus hat `location_mode=1`, also GPS aus, solange der Bildschirm aus ist. Laut `dumpsys location` lief der GPS-Anbieter nur in den ersten 4 Sekunden und am Ende, obwohl die App die ganze Zeit hohe Genauigkeit anforderte. Die 196 Punkte kamen aus WLAN und Mobilfunk, im Median 30 m ungenau, nur 20 lagen bei höchstens 10 m. Nach dem Filter der App (höchstens 10 m, Mindestabstand 5 m) blieben 2 Punkte, die Strecke war eine Gerade von 385 m.
- **Probe am Schreibtisch ohne Energiesparmodus (16:06 bis 16:08 Uhr):** Das GPS blieb auch bei ausgeschaltetem Bildschirm an, jede Sekunde kam ein Punkt.
- **Gang draußen ohne Energiesparmodus (16:14 bis 16:24 Uhr):** Das GPS war die ganze Zeit an. Die 122 Punkte der App waren im Median 3,3 m ungenau, 119 davon höchstens 10 m. Der Filter behielt 40 Punkte, und die gespeicherte Strecke folgte dem Weg.

Die Messdaten enthalten echte Orte und liegen nur lokal, nicht im Repo.

## 3. Regeln

- Der Hinweis lautet „Im Energiesparmodus wird die Strecke ungenau, solange der Bildschirm aus ist.“
- Er erscheint, wenn eine Strecke aufgezeichnet wird (Sportart mit Strecke und genauer Standort erlaubt) und der Energiesparmodus den Standort einschränkt.
- Den Standort schränkt der Energiesparmodus ein, wenn er an ist und `PowerManager.getLocationPowerSaveMode()` einen Modus liefert, der den Standort bei ausgeschaltetem Bildschirm abschaltet oder drosselt: `LOCATION_MODE_GPS_DISABLED_WHEN_SCREEN_OFF` (so beim A34), `LOCATION_MODE_ALL_DISABLED_WHEN_SCREEN_OFF` oder `LOCATION_MODE_THROTTLE_REQUESTS_WHEN_SCREEN_OFF`. `LOCATION_MODE_NO_CHANGE` und `LOCATION_MODE_FOREGROUND_ONLY` zählen nicht: Der zweite nimmt nur Apps im Hintergrund den Standort, die Aufzeichnung läuft aber als Vordergrunddienst. Auf Android 8 (API 26 und 27) gibt es die Abfrage nicht, dort zählt jeder Energiesparmodus.
- Er steht wie die anderen Hinweise im Timer unter km und Schritten, während der Aufzeichnung und in der Pause, vor den Hinweisen zu Schritten und Benachrichtigungen.
- Ohne genauen Standort bleibt es beim Hinweis „Ohne genauen Standort keine Strecke.“

## 4. App

- `RecordingAccess` in `recording/Recorder.kt` bekommt das Feld `batterySaver: Boolean = false`. Es ist `true`, wenn der Energiesparmodus den Standort einschränkt.
- Eine neue reine Funktion in `Recorder.kt`, `batterySaverLimitsLocation(powerSaveMode: Boolean, locationPowerSaveMode: Int, sdkInt: Int): Boolean`, entscheidet das nach Abschnitt 3. Sie bekommt die Android-Version als Parameter wie `recordingPermissions`.
- `AndroidRecorder.access()` liest `PowerManager.isPowerSaveMode` und ab API 28 `locationPowerSaveMode` und füllt damit `batterySaver`.
- `ui/record/RecordingFormat.kt` bekommt die Konstante `BATTERY_SAVER` mit dem Text aus Abschnitt 3. `recordingHints` fügt sie direkt nach `NO_FINE_LOCATION` ein, wenn `recordingParts(track, access).route && access.batterySaver`.
- `TimerScreen` meldet neben `LifecycleEventEffect(ON_RESUME) { refreshAccess() }` in einem `LifecycleStartEffect` einen `BroadcastReceiver` für `PowerManager.ACTION_POWER_SAVE_MODE_CHANGED` an, über `ContextCompat.registerReceiver` mit `RECEIVER_NOT_EXPORTED`; Meldungen des Systems kommen trotzdem an. Der Empfänger ruft `refreshAccess()` auf und meldet sich in `onStopOrDispose` ab, ist also nur angemeldet, solange der Timer zu sehen ist. Umstellungen in der Zwischenzeit holt das Neuprüfen bei `ON_RESUME` nach. Es ist der erste Empfänger der App.

## 5. Grenzen

- Ist der Akku für TouchGrass auf „Eingeschränkt“ gestellt oder der Standort am Handy aus, gibt es weiterhin keinen Hinweis.
- Am Start kann die Strecke einen kurzen falschen Strich haben. Beim Gang draußen lagen die ersten drei Punkte, die der Filter behielt, 20 bis 29 m neben dem GPS, obwohl FUSED sie mit höchstens 10 m Ungenauigkeit meldete. Ab etwa 30 Sekunden nach dem Start lagen die Punkte weniger als 2 m daneben.
- Langes Stehen erhöht die Distanz etwas, weil die Punkte um einige Meter wandern und jeder Sprung über 5 m zählt. Beim Gang draußen speicherte die App 306 m, laut dem Tempo des GPS waren es etwa 160 m.
- Den Empfänger und den `PowerManager` prüft kein automatischer Test, dafür gibt es den Prüfpunkt von Hand.

## 6. Tests

Tests zuerst, auf der JVM wie bisher:

- `batterySaverLimitsLocation`: aus ergibt `false`; an mit `LOCATION_MODE_GPS_DISABLED_WHEN_SCREEN_OFF`, `LOCATION_MODE_ALL_DISABLED_WHEN_SCREEN_OFF` oder `LOCATION_MODE_THROTTLE_REQUESTS_WHEN_SCREEN_OFF` ergibt `true`; an mit `LOCATION_MODE_NO_CHANGE` oder `LOCATION_MODE_FOREGROUND_ONLY` ergibt `false`; an auf API 27 ergibt `true`, egal welcher Modus übergeben wird.
- `recordingHints`: Hinweis bei Strecke und genauem Standort; keiner ohne Strecke; ohne genauen Standort nur `NO_FINE_LOCATION`; `BATTERY_SAVER` steht vor den Hinweisen zu Schritten und Benachrichtigungen.
- `TimerViewModel` mit `FakeRecorder`: Der Hinweis steht im Zustand, solange der Fake den Energiesparmodus meldet, und ist nach `refreshAccess()` ohne Energiesparmodus weg.

Von Hand, als neuer Prüfpunkt in Abschnitt 9 der Testcheckliste: Energiesparmodus an und „🚶 Gehen“ starten, der Hinweis steht unter km und Schritten. Über die Schnellleiste ausschalten, er verschwindet sofort. Wieder einschalten, er erscheint sofort. Danach verwerfen.

## 7. Doku und Auslieferung

- Plan: `docs/superpowers/plans/2026-12-09-m9-hinweis-energiesparmodus.md`, ein Commit pro Aufgabe mit Eintrag im Projekttagebuch.
- Hauptentwurf: Unter „Nicht geplant“ wird „Akku-Hinweise in der App“ zu „weitere Akku-Hinweise in der App“. Der Hinweis kommt in Abschnitt 6 „Strecke und Schritte“ dazu, die Grenzen aus Abschnitt 5 unter „Bewusste Grenzen“. Das README nennt dieselben Grenzen.
- Testcheckliste: neuer Prüfpunkt in Abschnitt 9. Die Zahl der Prüfpunkte steigt von 68 auf 69. Doku, Konzept und Folien nennen die neue Zahl dort, wo sie den Umfang der Checkliste beschreiben; Ergebnisse mit Stichtag bleiben.
- Übergabe, Projektdokumentation (Tab. 1 und 7.1), Konzept und Folien 7 und 13 samt Notizen nennen den Energiesparmodus als Ursache der ungenauen Strecke und den neuen Hinweis. In der Vorbereitung der Vorführung steht „Energiesparmodus aus“.
- Auslieferung: Vor der Installation der neuen App auf dem A34 wird die Messdatei auf dem Handy gelöscht, die neue App ersetzt die Messversion. Danach folgen der Prüfpunkt von Hand und Abschnitt 9 der Testcheckliste mit beiden Handys.
