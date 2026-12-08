# M9 Nachbesserung – Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Die Befunde der Gesamtprüfung von M9 beheben, bevor Task 11 des M9-Plans die Doku schreibt. Das Karten-Fenster vergisst die Strecke, sobald es verschwindet, und lässt keine Karte mehr im Speicher zurück. Ein verspäteter Start des Hintergrunddienstes zeichnet nicht mehr in eine gestoppte oder pausierte Aufzeichnung weiter, die Pause hebt nur noch „▶ Weiter“ auf, ein laufender Timer startet nicht noch einmal, und „Zuletzt verwendet“ öffnet nicht mehr den Timer. Backend und App bekommen die Prüfungen, die bei den Gegenproben fehlten, und `docs/api.md` beschreibt die Antwort auf einen Body in falscher JSON-Form.

**Architecture:** Das Backend bleibt unverändert, dort kommen nur Prüfungen in zwei bestehenden Tests und ein Absatz in `docs/api.md` dazu. In der App bekommt `Track` die Funktion `newSegment()`, `resume()` nutzt sie. `TimerViewModel.resume()` hebt die Pause im Zwischenspeicher selbst auf, `start()` tut bei laufendem Timer nichts. `RecordingService` beginnt beim Start nur noch einen neuen Abschnitt und beendet sich direkt nach `startForeground` mit `stopSelfResult(startId)`, wenn keine laufende, nicht pausierte Aufzeichnung da ist; `AndroidRecorder.start` startet ihn in diesem Fall gar nicht erst. `MainActivity` öffnet den Timer nicht bei einem Intent aus „Zuletzt verwendet“. `MapViewModel.clearRoute()` setzt die Strecke des Karten-Fensters zurück, `ActivityMap` ruft sie in einem `DisposableEffect` auf, sobald das Fenster verschwindet.

**Tech Stack:** wie M9: Kotlin 2.2.10, Jetpack Compose (Runtime 1.11.2, Material 3 1.4.0), androidx.core 1.19.0, MapLibre Compose 0.12.1, JUnit 4 und kotlinx-coroutines-test 1.10.2 in der App; Backend Ktor 3.6, Exposed 1.6, PostgreSQL (eingebettet im Test), kotlin.test. Keine neue Bibliothek, keine neue Berechtigung, keine Migration.

**Grundlage:** die Gesamtprüfung von M9 (Commits `fc5ea99..3fb4696`) mit ihrem Bericht `.superpowers/sdd/gesamt-m9-bericht.md` (Abschnitt „Nachbessern vor Task 11“) und den Gegenproben `.superpowers/sdd/gesamt-m9-gegenproben.md`, dazu die Entscheidungen des Controllers vom 02.12.2026 unten. Die Entscheidungen des Users vom 01.12.2026 im M9-Plan gelten weiter.

## Global Constraints

- Alle Commits direkt auf `master`, keine Branches, nicht pushen. Gepusht wird nur vom User, erst nach Task 11 des M9-Plans.
- Commit-Nachrichten auf Deutsch, als zweites `-m "Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"`, `git add` mit der Liste aller Dateien der Aufgabe, jede einzeln.
- Jede Aufgabe ergänzt im selben Commit genau einen Punkt im Projekttagebuch `docs/projektdoku/projekttagebuch.md`, Text wörtlich aus der Aufgabe, als letzte Zeile unter dem Abschnitt des Arbeitstags (Regel unter „Ausführungshinweise“).
- Kein Endpunkt, keine Antwort und keine Meldung der API ändert sich. `docs/api.md` beschreibt in Task 1 nur genauer, was das Backend schon tut. Der Produktionscode des Backends bleibt unverändert; die Gegenproben ändern ihn nur vorübergehend und setzen ihn mit `git checkout --` zurück.
- Bestehende Migrationen werden nie geändert, eine neue gibt es nicht.
- Keine sichtbare Änderung über die Entscheidungen des Users vom 01.12.2026 hinaus: Alle Texte der App bleiben, Task 3 behebt Fehler, Task 4 ändert nichts Sichtbares.
- Keine neue Bibliothek, keine neue Berechtigung. Die App bleibt bei Kotlin 2.2.10, MapLibre Compose 0.12.1, androidx.core 1.19.0, minSdk 26, targetSdk 36, compileSdk 37.1. Jede neue Android-API ist dagegen geprüft (Tabelle unter „Entscheidungen“).
- Logging (`android.util.Log`, Tag `TouchGrass`) nur in Klassen, die in keinem JVM-Test laufen. Diese Nachbesserung loggt nichts Neues.
- In Code, den JVM-Tests laden, kein `Build.VERSION.SDK_INT` (im Test 0).
- Testnamen deutsch in Backticks, Code englisch, UI-Texte deutsch, wenig Kommentare: eine Begründung an genau einer Stelle.
- Testzahlen heute: Backend 159, App 196. Nach Task 1 Backend 159, nach Task 2 App 197, nach Task 3 und 4 App 197.

## Entscheidungen

Der Controller hat am 02.12.2026 alle Empfehlungen des Berichts übernommen. Fragen an den User gibt es keine.

1. **Dienst (L2-2, m9-u, m9-o):** die kleine Lösung aus Task 3. `Recorder.stop()` bleibt in `pause()`, `stop()` und im Abmelde-Collector, der Dienst beobachtet `trackStore.track` nicht. Offen bleibt nur der theoretische Absturz, wenn `stopService` innerhalb weniger Millisekunden nach `startForegroundService` kommt (Absturzanteil von m9-o).
2. **Größengrenze für den Body von `POST /activities` (L1-2, m9-e):** keine Grenze im Code. Task 11 nimmt sie als Bewusste Grenze auf.
3. **`fsync` vor `ATOMIC_MOVE` (m9-n):** nein, auch keine Bewusste Grenze.
4. **Gedrosseltes Schreiben von `track.json` (m9-m, m9-q):** nein.
5. **Lint-Rauschen (m9-t, m9-y, m9-ai):** bleibt. `InlinedApi` und `LogNotTimber` stehen weiter im Bericht, erwartet sind 0 Fehler und 30 Warnungen.
6. **Doppelungen (m9-g, m9-h, m9-i, m9-r, m9-x, m9-ag, m9-ah):** werden jetzt nicht aufgeräumt.
7. **A15b (m9-z):** kommt als neuer Test in `RecordViewModelTest`, App 196 → 197. Kein Haken in `FakeTimerStore`.
8. **Schrittzähler (L2-3):** bleibt mit 5 s Bündelung. Task 11 schreibt dazu einen Satz in den Hauptentwurf.
9. **Karten-Fenster (L3-1, m9-ac, m9-ad):** `clearRoute()` in einem `DisposableEffect` beim Verlassen des Fensters. Keine Fensterlogik im ViewModel, kein Abbrechen von Anfragen.

`CLAUDE.md` bleibt bewusst, wie es ist: Seine Regel „Eingabefehler 400 mit Feldname“ meint nur die eigenen Prüfungen des Servers. Einen Body in falscher JSON-Form, für den `docs/api.md` nach Task 1 die Antwort 400 ohne Feldname nennt, schickt die App nie.

Nicht Teil dieses Plans sind die Befunde, die so bleiben (unter anderem L2-1, L1-1, L3-2), und die Anpassung von Task 11 im M9-Plan. Sie folgt danach in einem eigenen Schritt nach dem Abschnitt „Auswirkung auf Task 11“ des Berichts.

API-Prüfung gegen minSdk 26 und die festgelegten Versionen:

| API | verfügbar ab | Stelle |
|---|---|---|
| `Service.stopSelfResult(int): Boolean` | API 1 (`android.jar` 37.1, ohne `@CheckResult`) | `RecordingService.onStartCommand` |
| `Intent.getFlags()`, `Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY` (`0x00100000`, Teil von `@Intent.Flags`) | API 1; laut Javadoc setzt das System das Flag, wenn die Activity aus „Zuletzt verwendet“ startet | `MainActivity.onCreate` |
| `DisposableEffect(key1) { onDispose { … } }` | Compose Runtime 1.11.2, wie schon in `RouteMap.kt` | `ActivityMap` in `MapScreen.kt` |

- **Nachtrag, Task 5:** Nach der Zusammenführung mit Michaels parallelem Laden (`f3f2a36`, App 205 Tests) fand die Prüfung der Anpassung von Task 11 einen weiteren Wettlauf: In der Pause öffnet „⏹ Stopp“ das Formular erst nach dem Speichern des pausierten Timers, ein Tipp auf „▶ Weiter“ in diesem Augenblick startete die Aufzeichnung neu. Task 5 behebt das in `TimerViewModel`, ohne neue Testmethode (App bleibt bei 205).

## Ausführungshinweise

- Vor Gradle: `$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'`. Backend-Befehle im Ordner `backend`, App-Befehle im Wurzelordner.
- **Für Claude:** Gradle nur im Terminal-Panel (`run_in_terminal`), in einem eigenen Tab, nie zwei Läufe gleichzeitig. Jeder Lauf ist eine einzige ASCII-Zeile ohne Pipes und ohne eigene Variablen. Backend: `$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'; Set-Location 'C:\Users\nils.appel\StudioProjects\My_Application\backend'; <Befehl>`, App: dieselbe Zeile mit `Set-Location 'C:\Users\nils.appel\StudioProjects\My_Application'`. In `--tests` stehen nur Klassennamen, nie Testnamen mit Umlauten.
- Backend: `.\gradlew.bat --no-daemon -q test --tests 'de.touchgrass.RouteRoutesTest'`, alle Tests: `.\gradlew.bat --no-daemon -q test`.
- App: `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest --tests 'de.touchgrass.data.TrackTest'`, alle Tests: `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest`, Build und Lint: `.\gradlew.bat --no-daemon -q assembleDebug :app:lintDebug`.
- Mit `-q` heißt keine Ausgabe Erfolg. Die Zahlen stehen in den Testberichten `backend\build\test-results\test\TEST-<Klasse>.xml` und `app\build\test-results\testDebugUnitTest\TEST-<Klasse>.xml` (Attribute `tests`, `failures`, `errors`), gezählt werden nur Berichte, die der Lauf neu geschrieben hat.
- Lint gibt auch ohne Fehler eine Zeile `Wrote HTML report to file:///…/app/build/reports/lint-results-debug.html` aus, weil der Bericht Warnungen enthält. Entscheidend ist die letzte Zeile von `app\build\reports\lint-results-debug.txt`: `0 errors, 30 warnings` wie nach Task 10 des M9-Plans. Weicht die Zahl ab, die Befunde mit denen vor der Aufgabe vergleichen: Neue Hinweise auf neuere Bibliotheksversionen (`GradleDependency`, `NewerVersionAvailable`, `AndroidGradlePluginVersion`) hängen nicht an dieser Nachbesserung, jede andere neue Warnung und jeder Fehler heißt anhalten und klären.
- „Rot“ heißt bei neuem Code oft „kompiliert nicht“, weil der Test eine Funktion nutzt, die es noch nicht gibt. Das zählt als roter Schritt. Bei reinen Testergänzungen ist eine Gegenprobe der rote Schritt: Produktionscode vorübergehend genau wie in der Aufgabe angegeben ändern (Edit-Werkzeug), der Lauf zeigt genau die neuen Prüfungen rot, dann `git checkout --` auf die geänderten Produktionsdateien, `git status --short` zeigt nur noch die Dateien der Aufgabe, und der Lauf ist grün. Die Gegenprobe in Task 3 ändert Code, den Task 3 selbst schon geändert hat; sie wird mit dem Edit-Werkzeug zurückgenommen (Alt und Neu vertauscht), nicht mit `git checkout --`.
- Build und Lint laufen am Ende von Task 3 und 4 vor dem Commit. Task 1 und 2 ändern keinen Produktionscode.
- Git läuft in der Shell, nicht im Terminal-Panel. `git add` nennt jede Datei einzeln.
- Testzahlen: Start Backend 159 und App 196. Nach Task 1 Backend 159 (`RouteRoutesTest` 5, `ActivityValidationTest` 7). Nach Task 2 App 197 (`RecordViewModelTest` 32 → 33). Nach Task 3 und 4 App 197.
- Nicht in JVM-Tests prüfbar sind `RecordingService`, `AndroidRecorder`, `MainActivity` und `MapScreen`. Für sie gibt es Build und Lint und die Handtests 1 bis 3 aus dem Bericht der Gesamtprüfung, die Task 11 des M9-Plans in die Übergabe schreibt. Prüfungen von Hand führt bei der Umsetzung niemand aus.
- Reihenfolge: Task 1 bis 4 nacheinander, jede auf dem Stand nach der vorigen. `TrackTest` ändern Task 2 und 3 an verschiedenen Stellen. Danach folgt Task 11 des M9-Plans in der angepassten Fassung.
- Projekttagebuch: Der Punkt einer Aufgabe kommt als letzte Zeile ans Ende des Abschnitts des Arbeitstags (`## TT.MM.JJJJ – …`). Am 02.12.2026 ist das `## 02.12.2026 – M9 Strecke und Schritte`, heute der letzte Abschnitt der Datei. Gibt es für den Arbeitstag noch keinen Abschnitt, zuerst am Dateiende nach einer Leerzeile `## [Datum des Arbeitstags] – M9 Strecke und Schritte` anlegen (Datum als `TT.MM.JJJJ`) und den Punkt darunter setzen. Die Datei hat CRLF-Zeilenenden, der neue Punkt auch.
- Dieser Plan liegt vor Task 1 in einem eigenen Commit „Plan für die Nachbesserung von M9“ unter `docs/superpowers/plans/2026-12-02-m9-nachbesserung.md`; derselbe Commit setzt nach der Regel oben einen Punkt ins Projekttagebuch. `<HEAD>` im Ledger ist dieser Commit, danach ist `git status --short` leer. Task 11 des M9-Plans zählt diesen Plan in Tab. 5 der Projektdoku mit und verlinkt ihn in der Übergabe.
- **Für Claude, Fortschritt mit subagent-driven-development:** Im Ledger `.superpowers/sdd/progress.md` vor Task 1 die Zeile `# Fortschritt Nachbesserung M9 (Plan docs/superpowers/plans/2026-12-02-m9-nachbesserung.md, Start <HEAD>)` anhängen und jede Aufgabe als `M9N Task N: complete (commits …, review clean)` eintragen. Den Kopf dieses Plans (alles vor `### Task 1`) als `.superpowers/sdd/m9n-plan-kopf.md` ablegen, Briefs als `m9n-task-N-brief.md`, Berichte als `m9n-task-N-report.md`. `m9-plan-kopf.md` geht an keinen Subagenten dieses Plans: Seine Festlegung „Jeder Start des Dienstes beginnt einen neuen Abschnitt und hebt die Pause auf.“ widerspricht Task 3. Vor Task 11 dessen Brief und `m9-plan-kopf.md` aus dem angepassten M9-Plan neu erzeugen.
- Stand beim Schreiben: Code, Anker und Testzahlen sind gegen `HEAD` `3fb4696` abgeglichen (Backend 159, App 196 laut Grundlauf der Gegenproben). Jede Ersetzung dieses Plans, auch die vorübergehenden der Gegenproben und die Rücknahme der Gegenprobe in Task 3, findet ihren alten Text nach LF-Normalisierung genau einmal, geprüft per node-Skript gegen den Stand nach den vorigen Aufgaben. Die Ergänzung zu A15b steht wörtlich wie in den Gegenproben, wo sie mit Gradle belegt ist. Die zu A15 ist dort ohne Timer belegt (`fromTimer = false`, `MutableStateFlow(null)`), mit Timer in den JUnit-Läufen unten; die zu B11 ist dort ohne die zwei zusätzlichen Aktivitäten belegt. Außerhalb von Gradle ist mit dem Kotlin-Compiler 2.2.10 aus dem Gradle-Cache übersetzt; Stubs gab es nur für DataStore sowie für Compose- und MapLibre-Teile, die die Tests nicht berühren:
  - Die sieben betroffenen App-Testklassen (`TrackTest`, `StatsFormatTest`, `ActivityFormatTest`, `RecordViewModelTest`, `ActivityDetailViewModelTest`, `TimerViewModelTest`, `MapViewModelTest`) und dazu `TrackStoreTest` laufen mit JUnit in jedem Zwischenstand wie beschrieben: am heutigen Stand 86 grün, mit der Gegenprobe von Task 2 genau die sechs genannten Fehler mit den genannten Meldungen, mit der Gegenprobe von Task 3 genau der eine genannte Fehler, nach Task 2, 3 und 4 je 87 grün. Die roten Schritte von Task 3 und 4 scheitern wie beschrieben beim Übersetzen bzw. mit den zwei genannten Fehlern.
  - `ActivityValidationTest` läuft mit Kotlin 2.4.21 grün und scheitert mit Fehler 2 genau an der neuen Prüfung.
  - `RecordingService`, `AndroidRecorder` und die neue Bedingung von `MainActivity` übersetzen gegen `android.jar` 37.1 und androidx.core 1.19.0, der neue Block von `ActivityMap` mit dem Compose-Compiler 2.2.10 gegen Compose Runtime 1.11.2.
  - Die Zahlen für `RouteRoutesTest` sind nachgerechnet: 2.224 m, 11.119 m, zusammen 20.015 m, je Aktivität abgerundet 19 km, als `Int`-Summe mit der gekappten Strecke −2.147.463.634 m. `RouteRoutesTest`, Build und Lint sind nicht gelaufen.

---

### Task 1: Backend – Tests zu Distanz-Achievements und Koordinaten, Formfehler in api.md

**Files:**
- Test: `backend/src/test/kotlin/de/touchgrass/RouteRoutesTest.kt`, `backend/src/test/kotlin/de/touchgrass/activities/ActivityValidationTest.kt`
- Modify: `docs/api.md`, `docs/projektdoku/projekttagebuch.md`
- Nur für die Gegenprobe, danach unverändert: `backend/src/main/kotlin/de/touchgrass/achievements/AchievementService.kt`, `backend/src/main/kotlin/de/touchgrass/activities/ActivityValidation.kt`

**Interfaces:**
- Consumes: aus `TestApp.kt` `fun ApplicationTestBuilder.startApp(clock: Clock = Clock.systemUTC()): HttpClient`, `suspend fun HttpClient.register(username: String, …): AuthResponse`, `suspend fun HttpClient.createActivity(token: String, request: CreateActivityRequest = activity()): CreateActivityResponse`, `fun activity(sportCode: String = "RUNNING", startedAt: String = "2026-10-05T09:30:00+02:00", durationMin: Int = 48, …, route: List<List<List<Double>>>? = null, steps: Int? = null)`; in `RouteRoutesTest` `twoSegments` (2.224 m) und `tenKm` (11.119 m); `CreateActivityResponse.newAchievements`, `AchievementDto.code` und `progress`; `ActivityValidation.route(segments)` und in `ActivityValidationTest` `failure { … }`, `point`, `invalid`.
- Produces: keine Code-Schnittstellen. `Strecke und Schritte schalten Achievements frei` liest den Fortschritt wie bisher nach drei Aktivitäten (15 km, 13.120 Schritte), legt dann zwei Aktivitäten mehr an, liest ihn noch einmal (20 km) und prüft danach eine auf `Int.MAX_VALUE` Meter gekappte Strecke. Gelesen wird über die neue private Hilfsfunktion `HttpClient.achievementProgress(token)` in `RouteRoutesTest`. `Strecke höchstens 20000 Punkte, Abschnitte ab 2 Punkten, gültige Koordinaten` prüft zusätzlich −90,5 und −180,5. `docs/api.md` beschreibt die Antwort auf einen Body in falscher JSON-Form. Backend bleibt bei 159 (`RouteRoutesTest` 5, `ActivityValidationTest` 7).

Ids: B11 (m9-d), L4-1 (m9-b), L4-4, L1-3.

- [ ] **Step 1: Distanz-Achievements – erst summieren, dann abrunden, ohne Überlauf**

In `backend/src/test/kotlin/de/touchgrass/RouteRoutesTest.kt` ersetze:

Alt:
```kotlin
    private suspend fun HttpClient.postActivity(token: String, request: CreateActivityRequest): HttpResponse =
        post("/api/activities") { bearerAuth(token); jsonBody(request) }
```
Neu:
```kotlin
    private suspend fun HttpClient.postActivity(token: String, request: CreateActivityRequest): HttpResponse =
        post("/api/activities") { bearerAuth(token); jsonBody(request) }

    private suspend fun HttpClient.achievementProgress(token: String): Map<String, Int> =
        get("/api/achievements") { bearerAuth(token) }.body<List<AchievementDto>>().associate { it.code to it.progress }
```

In `backend/src/test/kotlin/de/touchgrass/RouteRoutesTest.kt` ersetze:

Alt:
```kotlin
        client.createActivity(token, activity(sportCode = "YOGA", route = twoSegments))
        val progress = client.get("/api/achievements") { bearerAuth(token) }.body<List<AchievementDto>>().associate { it.code to it.progress }

        assertEquals(listOf("FIRST_ACTIVITY", "DISTANCE_10", "STEPS_10000"), first.newAchievements.map { it.code })
        assertEquals(15, progress["DISTANCE_100"])
        assertEquals(13_120, progress["STEPS_100000"])
    }
```
Neu:
```kotlin
        client.createActivity(token, activity(sportCode = "YOGA", route = twoSegments))
        val progress = client.achievementProgress(token)
        repeat(2) { client.createActivity(token, activity(route = twoSegments)) }
        val laterProgress = client.achievementProgress(token)
        val poles = listOf(List(109) { if (it % 2 == 0) listOf(0.0, 0.0) else listOf(0.0, 180.0) })
        val capped = client.createActivity(token, activity(route = poles))

        assertEquals(listOf("FIRST_ACTIVITY", "DISTANCE_10", "STEPS_10000"), first.newAchievements.map { it.code })
        assertEquals(15, progress["DISTANCE_100"])
        assertEquals(13_120, progress["STEPS_100000"])
        assertEquals(20, laterProgress["DISTANCE_100"])
        assertEquals(listOf("DISTANCE_100"), capped.newAchievements.map { it.code })
    }
```
Zu den Zahlen:
- Nach den drei bisherigen Aktivitäten (`tenKm` mit 10.000 Schritten, `twoSegments` mit 3.120 Schritten, Yoga mit `twoSegments` ohne Schritte) sind es 11.119 + 2 × 2.224 = 15.567 m, abgerundet 15 km, kaufmännisch gerundet wären es 16. `STEPS_100000` steht bei 10.000 + 3.120 = 13.120.
- Die zwei neuen Aktivitäten haben eine Strecke, aber keine Schritte. Zusammen sind es dann 11.119 + 4 × 2.224 = 20.015 m, also 20 km. Würde jede Aktivität einzeln abgerundet, wären es 11 + 4 × 2 = 19. Kaufmännisch gerundet wären es ebenfalls 20, deshalb bleibt die Prüfung auf 15 nach drei Aktivitäten.
- Die 109 Punkte von `poles` wechseln zwischen [0, 0] und [0, 180]; jeder der 108 Schritte ist ein halber Erdumfang (rund 20.015 km). `RouteDistance` kappt die Distanz auf `Int.MAX_VALUE` = 2.147.483.647 m, wie in `RouteDistanceTest`. Zusammen mit den 20.015 m läuft eine Meter-Summe als `Int` über und wird negativ, dann käme `DISTANCE_100` nicht.
- `capped` entsteht erst nach beiden Lesevorgängen, sonst stünde dort die Schwelle 100. Außer `DISTANCE_100` schaltet `capped` nichts frei: `KCAL_1000` ist schon frei (448 kcal je Lauf), für `RUNNER_10` fehlen Läufe, für `MINUTES_500` Minuten (6 × 48), und alle Aktivitäten liegen am selben Tag.
- Die Hilfsfunktion `achievementProgress` liest `GET /api/achievements` wie die Hilfsfunktionen in `FriendRoutesTest`, `PhotoRoutesTest` und `RouteAccessTest`, damit die lange Lesezeile nicht doppelt im Test steht.

**Nachtrag nach der Umsetzung:** Der Code oben ist der umgesetzte Stand (`1a520d7`). Die erste Fassung dieses Steps las den Fortschritt nur einmal, nach fünf Aktivitäten, und erwartete dort 20 statt 15. Weil 20.015 m abgerundet und kaufmännisch gerundet beide 20 km ergeben, wäre ein Runden statt Abrunden dann grün geblieben; die Prüfung auf 15 bei 15.567 m war weggefallen. Nach der Prüfung von Task 1 entschied der Controller, den Fortschritt zweimal zu lesen. Belegt sind dazu drei Gegenproben in `AchievementService.statsFor` (Zeile `distanceKm = …`), jede einzeln mit `RouteRoutesTest`, rot war jeweils nur `Strecke und Schritte schalten Achievements frei`, danach `git checkout --` auf `AchievementService.kt`:
- (a) kaufmännisch runden, `distanceKm = ((all.sumOf { (it.distanceM ?: 0).toLong() } + 500) / 1000).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),`: `expected: <15> but was: <16>` an der Prüfung von `progress`,
- (b) je Aktivität abrunden (Fehler 1 in Step 3): `expected: <20> but was: <19>` an der Prüfung von `laterProgress`, die Prüfung auf 15 hält (11 + 2 + 2),
- (c) Summe als `Int` (Fehler 3 in Step 5): `expected: <[DISTANCE_100]> but was: <[]>` an der Prüfung von `capped`, 15, 13.120 und 20 halten.

Die übrigen vier Tests der Klasse blieben in allen drei Läufen grün. Step 4 und Step 5 gelten unverändert, ihre Fehler sind (b) und (c).

- [ ] **Step 2: Koordinaten unterhalb der Grenzen**

In `backend/src/test/kotlin/de/touchgrass/activities/ActivityValidationTest.kt` ersetze:

Alt:
```kotlin
        assertEquals(invalid, failure { ActivityValidation.route(listOf(listOf(point, listOf(48.16, 181.0)))) })
```
Neu:
```kotlin
        assertEquals(invalid, failure { ActivityValidation.route(listOf(listOf(point, listOf(48.16, 181.0)))) })
        assertEquals(invalid, failure { ActivityValidation.route(listOf(listOf(point, listOf(-90.5, 11.6)))) })
        assertEquals(invalid, failure { ActivityValidation.route(listOf(listOf(point, listOf(48.16, -180.5)))) })
```

- [ ] **Step 3: Gegenprobe 1 vorbereiten – zwei Stellen im Produktionscode vorübergehend kaputt machen**

Die neuen Prüfungen sichern Verhalten ab, das es schon gibt. Damit sie zeigen, dass sie einen Fehler finden, kommen zwei Fehler in den Produktionscode, jeder mit dem Edit-Werkzeug.

**Fehler 1: Kilometer je Aktivität abgerundet.** In `backend/src/main/kotlin/de/touchgrass/achievements/AchievementService.kt` vorübergehend ersetze:

Alt:
```kotlin
            distanceKm = (all.sumOf { (it.distanceM ?: 0).toLong() } / 1000).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
```
Neu:
```kotlin
            distanceKm = all.sumOf { (it.distanceM ?: 0).toLong() / 1000 }.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
```

**Fehler 2: Breite und Länge nur nach oben geprüft.** In `backend/src/main/kotlin/de/touchgrass/activities/ActivityValidation.kt` vorübergehend ersetze:

Alt:
```kotlin
        if (segments.any { segment -> segment.any { it.size != 2 || it[0] !in -90.0..90.0 || it[1] !in -180.0..180.0 } }) {
```
Neu:
```kotlin
        if (segments.any { segment -> segment.any { it.size != 2 || it[0] > 90.0 || it[1] > 180.0 } }) {
```

- [ ] **Step 4: Gegenprobe 1 ausführen, genau die neuen Prüfungen müssen scheitern**

Run (im Ordner `backend`): `.\gradlew.bat --no-daemon -q test --tests 'de.touchgrass.RouteRoutesTest' --tests 'de.touchgrass.activities.ActivityValidationTest'`
Expected: BUILD FAILED. `backend\build\test-results\test\TEST-de.touchgrass.RouteRoutesTest.xml` meldet `tests="5" skipped="0" failures="1" errors="0"`, `TEST-de.touchgrass.activities.ActivityValidationTest.xml` meldet `tests="7" skipped="0" failures="1" errors="0"`. Rot sind genau:
- `Strecke und Schritte schalten Achievements frei` mit `expected: <20> but was: <19>`,
- `Strecke höchstens 20000 Punkte, Abschnitte ab 2 Punkten, gültige Koordinaten` mit `Expected an exception of class … ApiException to be thrown, but was completed successfully.` (Punkt `[-90.5, 11.6]`).

Alle anderen Tests der beiden Klassen bleiben grün; `ungültige Strecke oder Schritte liefern 400 am Feld` nutzt nur 91 und 181. Scheitert ein anderer Test oder einer der zwei mit einer anderen Meldung, anhalten und klären.

- [ ] **Step 5: Gegenprobe 2 – Meter-Summe als `Int`**

Erst beide Dateien zurücksetzen:
```bash
git checkout -- backend/src/main/kotlin/de/touchgrass/achievements/AchievementService.kt backend/src/main/kotlin/de/touchgrass/activities/ActivityValidation.kt
```

**Fehler 3: Summe ohne `Long`.** In `backend/src/main/kotlin/de/touchgrass/achievements/AchievementService.kt` vorübergehend ersetze:

Alt:
```kotlin
            distanceKm = (all.sumOf { (it.distanceM ?: 0).toLong() } / 1000).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
```
Neu:
```kotlin
            distanceKm = (all.sumOf { (it.distanceM ?: 0) }.toLong() / 1000).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
```

Run (im Ordner `backend`): `.\gradlew.bat --no-daemon -q test --tests 'de.touchgrass.RouteRoutesTest'`
Expected: BUILD FAILED, `TEST-de.touchgrass.RouteRoutesTest.xml` meldet `tests="5" skipped="0" failures="1" errors="0"`. Rot ist nur `Strecke und Schritte schalten Achievements frei` mit `expected: <[DISTANCE_100]> but was: <[]>`: Die 20 km davor stimmen noch, erst die gekappte Strecke lässt die Summe überlaufen.

- [ ] **Step 6: Produktionscode zurücksetzen**

```bash
git checkout -- backend/src/main/kotlin/de/touchgrass/achievements/AchievementService.kt
git status --short
```
Expected: `git status` zeigt nur ` M backend/src/test/kotlin/de/touchgrass/RouteRoutesTest.kt` und ` M backend/src/test/kotlin/de/touchgrass/activities/ActivityValidationTest.kt`.

- [ ] **Step 7: Formfehler in `docs/api.md`**

Nicht-Zahlen als Koordinate (`NaN`, `null`, `true`), Schritte mit Nachkommastellen oder über `Int.MAX_VALUE` scheitern schon beim Einlesen des JSON. `StatusPages` antwortet dann mit 400 „Ungültige Anfrage.“ ohne `field`, die Tabelle unter `POST /activities` verspricht dagegen `route` bzw. `steps`. Das gilt seit M1 für alle Felder, am Code ändert sich nichts. `CLAUDE.md` bleibt unverändert (siehe „Entscheidungen“).

In `docs/api.md` ersetze:

Alt:
```markdown
Eine `401` bedeutet außer beim Login immer: Token fehlt oder ist ungültig. Die App meldet sich dann ab. Deshalb liefern auch ein Foto und eine Strecke, die man nicht sehen darf, `404` und nie `401`. Alle anderen Fehleingaben sind `400`, nur ein zu großes Foto ist `413`.
```
Neu:
```markdown
Eine `401` bedeutet außer beim Login immer: Token fehlt oder ist ungültig. Die App meldet sich dann ab. Deshalb liefern auch ein Foto und eine Strecke, die man nicht sehen darf, `404` und nie `401`. Alle anderen Fehleingaben sind `400`, nur ein zu großes Foto ist `413`.

Hat der Body nicht die erwartete JSON-Form, etwa ein unbekanntes Feld, `null` in einem Pflichtfeld, Buchstaben oder `true` statt einer Zahl, `NaN`, eine Kommazahl oder eine Zahl über 2.147.483.647 statt einer ganzen Zahl, antwortet der Server mit `400 VALIDATION_ERROR` „Ungültige Anfrage.“ ohne `field`.
```

In `docs/api.md` ersetze:

Alt:
```markdown
| ein Punkt nicht genau 2 Zahlen, Breite außerhalb −90…90 oder Länge außerhalb −180…180 | 400 | `VALIDATION_ERROR` | `route` | Die Strecke enthält ungültige Koordinaten. |
```
Neu:
```markdown
| ein Punkt mit mehr oder weniger als 2 Zahlen, Breite außerhalb −90…90 oder Länge außerhalb −180…180 | 400 | `VALIDATION_ERROR` | `route` | Die Strecke enthält ungültige Koordinaten. |
```
Zahlen in Anführungszeichen nimmt kotlinx.serialization an, deshalb steht im neuen Absatz nicht „Text statt Zahl“. Ein Punkt aus zwei Werten, die keine Zahlen sind, fällt unter den neuen Absatz, nicht unter die Tabelle.

- [ ] **Step 8: Tests ausführen**

Run (im Ordner `backend`): `.\gradlew.bat --no-daemon -q test --tests 'de.touchgrass.RouteRoutesTest' --tests 'de.touchgrass.activities.ActivityValidationTest'`
Expected: keine Ausgabe. `TEST-de.touchgrass.RouteRoutesTest.xml` meldet `tests="5" skipped="0" failures="0" errors="0"`, `TEST-de.touchgrass.activities.ActivityValidationTest.xml` meldet `tests="7" skipped="0" failures="0" errors="0"`.

- [ ] **Step 9: Alle Backend-Tests**

Run (im Ordner `backend`): `.\gradlew.bat --no-daemon -q test`
Expected: keine Ausgabe, 159 Tests grün, unverändert, in keiner `TEST-*.xml` stehen `failures` oder `errors` über 0. Der Stacktrace „absichtlich kaputt“ im Bericht von `HealthRoutesTest` ist alt und gewollt (m9-f).

- [ ] **Step 10: Projekttagebuch**

In `docs/projektdoku/projekttagebuch.md` diesen Punkt als letzte Zeile ans Ende des Abschnitts des Arbeitstags setzen (Regel unter „Ausführungshinweise“):
```markdown
- **Nachbesserung M9, Backend-Tests und API-Doku:** Der Test zu den Achievements für Strecke und Schritte prüft jetzt, dass das Backend erst die Meter aller Aktivitäten zusammenzählt und dann auf ganze Kilometer abrundet, und dass diese Summe auch mit einer manipulierten, extrem langen Strecke nicht überläuft. Ungültige Koordinaten der Strecke sind jetzt auch unterhalb der Grenzen getestet. Eine Gegenprobe mit eingebauten Fehlern machte genau diese Prüfungen rot. `docs/api.md` sagt jetzt, dass ein Body in falscher JSON-Form, etwa mit Buchstaben statt einer Zahl, die Antwort 400 „Ungültige Anfrage.“ ohne Feldnamen bekommt. Backend 159 Tests.
```

- [ ] **Step 11: Commit**

```bash
git add backend/src/test/kotlin/de/touchgrass/RouteRoutesTest.kt backend/src/test/kotlin/de/touchgrass/activities/ActivityValidationTest.kt docs/api.md docs/projektdoku/projekttagebuch.md
git commit -m "Backend: Tests zu Distanz-Achievements und Koordinaten geschärft, Formfehler in api.md" -m "Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
```

---

### Task 2: App – Tests zu Zwischenspeicher, Details, Track und Formaten

**Files:**
- Test: `app/src/test/java/de/touchgrass/ui/record/RecordViewModelTest.kt`, `app/src/test/java/de/touchgrass/ui/activities/ActivityDetailViewModelTest.kt`, `app/src/test/java/de/touchgrass/data/TrackTest.kt`, `app/src/test/java/de/touchgrass/ui/activities/ActivityFormatTest.kt`, `app/src/test/java/de/touchgrass/ui/stats/StatsFormatTest.kt`
- Modify: `docs/projektdoku/projekttagebuch.md`
- Nur für die Gegenprobe, danach unverändert: `app/src/main/java/de/touchgrass/ui/record/RecordViewModel.kt`, `app/src/main/java/de/touchgrass/ui/activities/ActivityDetailViewModel.kt`, `app/src/main/java/de/touchgrass/data/Track.kt`, `app/src/main/java/de/touchgrass/ui/activities/ActivityFormat.kt`, `app/src/main/java/de/touchgrass/ui/stats/StatsFormat.kt`

**Interfaces:**
- Consumes: in `RecordViewModelTest` `recordTrack()` (Strecke 11.119 m, 3.120 Schritte, pausiert), `tracks` (`TrackStore` in `folder`), `joggingTimer`, `noPhoto`, `pending`, `clock`, `Api()`, `photoFile()`; `RecordViewModel(api, timerStore, fromTimer, photos, pending, tracks, savedState, clock)` mit `save()`, `discard()` und `state.fromTimer` (ohne gesichertes Formular setzt es `init` erst aus einem Timer im `TimerStore`). In `ActivityDetailViewModelTest` `Api` mit `routeCalls` und `deletedPhotos`, `withRoute(id)`; `ActivityDetailViewModel.removePhoto()` und `state.value.route`. Aus `testing/Fakes.kt` `testRoute`, `MainDispatcherRule` (`UnconfinedTestDispatcher`). `Track.withLocation(latitude, longitude, accuracyM)`, `formatCount(value: Int)`, `stepsLabel(steps: Int)`, `kmPerWeek(weeks: List<WeekMetersDto>)`.
- Produces: keine Code-Schnittstellen.
  - `RecordViewModelTest` 32 → 33: `` `Verwerfen löscht das Foto, bevor der Timer zurückgesetzt ist` `` heißt jetzt `` `Verwerfen löscht Foto und Zwischenspeicher, bevor der Timer zurückgesetzt ist` ``, kommt wie in der App vom Timer und prüft den Zwischenspeicher, neu ist `` `nach dem Speichern ist der Zwischenspeicher weg, bevor der Timer zurückgesetzt ist` ``.
  - `ActivityDetailViewModelTest` bleibt bei 16: `` `Aktivität mit Strecke lädt die Strecke` `` heißt jetzt `` `Aktivität mit Strecke lädt die Strecke, ein Fotowechsel lässt sie stehen` ``.
  - `TrackTest` (6), `ActivityFormatTest` (7) und `StatsFormatTest` (5) bekommen schärfere Prüfungen in bestehenden Tests.
  - App 196 → 197.

Ids: A15 und A15b (m9-z), L3-3 = L4-5, L4-3, m9-j, m9-af.

- [ ] **Step 1: Formular – der Zwischenspeicher ist vor dem Timer weg**

In `app/src/test/java/de/touchgrass/ui/record/RecordViewModelTest.kt` ersetze:

Alt:
```kotlin
    @Test
    fun `Verwerfen löscht das Foto, bevor der Timer zurückgesetzt ist`() {
        val photo = photoFile()
        val store = object : TimerStore {
            override val state: Flow<TimerState?> = MutableStateFlow(null)
            override suspend fun save(state: TimerState) {}
            override suspend fun clear() { awaitCancellation() }
        }
        val viewModel = RecordViewModel(Api(), store, fromTimer = false, FakePhotoPreparer { photo }, pending, tracks, SavedStateHandle(), clock)
        viewModel.onPhotoPicked("content://media/picker/0/42")

        viewModel.discard()

        assertFalse(photo.exists())
    }
```
Neu:
```kotlin
    @Test
    fun `Verwerfen löscht Foto und Zwischenspeicher, bevor der Timer zurückgesetzt ist`() {
        recordTrack()
        val photo = photoFile()
        val store = object : TimerStore {
            override val state: Flow<TimerState?> = MutableStateFlow(joggingTimer)
            override suspend fun save(state: TimerState) {}
            override suspend fun clear() { awaitCancellation() }
        }
        val viewModel = RecordViewModel(Api(), store, fromTimer = true, FakePhotoPreparer { photo }, pending, tracks, SavedStateHandle(), clock)
        viewModel.onPhotoPicked("content://media/picker/0/42")

        viewModel.discard()

        assertFalse(photo.exists())
        assertNull(tracks.track.value)
    }

    @Test
    fun `nach dem Speichern ist der Zwischenspeicher weg, bevor der Timer zurückgesetzt ist`() {
        recordTrack()
        val store = object : TimerStore {
            override val state: Flow<TimerState?> = MutableStateFlow(joggingTimer)
            override suspend fun save(state: TimerState) {}
            override suspend fun clear() { awaitCancellation() }
        }
        val viewModel = RecordViewModel(Api(), store, fromTimer = true, noPhoto, pending, tracks, SavedStateHandle(), clock)

        viewModel.save()

        assertNull(tracks.track.value)
    }
```
Beide Tests nutzen einen `TimerStore`, dessen `clear()` nie zurückkehrt. Der Zwischenspeicher muss also schon vor dem Zurücksetzen des Timers weg sein, wie es Task 8 des M9-Plans festlegt (für „Verwerfen“ im Schnittstellenvertrag, für „Speichern“ in den Festlegungen der Aufgabe): So bleiben keine Standorte auf dem Handy, falls Android die App während des Zurücksetzens beendet. Beide Tests kommen wie in der App vom Timer: Neben `fromTimer = true` steht `joggingTimer` im `TimerStore`, erst damit gilt auch `state.fromTimer`, und nur dann zeigt das Formular „Verwerfen“. So legt der Test zu „Verwerfen“ nicht fest, was `discard()` beim Nachtragen tut (m9-aa bleibt, wie es ist). Im neuen Test liefert `joggingTimer` außerdem Sportart und Dauer (40 Minuten). Alle Importe sind schon da. Der Wortlaut ist in den Gegenproben belegt, beim Test zu „Verwerfen“ dort noch ohne Timer (siehe „Stand beim Schreiben“ unter „Ausführungshinweise“).

- [ ] **Step 2: Details – ein Fotowechsel lässt die Strecke stehen**

In `app/src/test/java/de/touchgrass/ui/activities/ActivityDetailViewModelTest.kt` ersetze:

Alt:
```kotlin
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
```
Neu:
```kotlin
    @Test
    fun `Aktivität mit Strecke lädt die Strecke, ein Fotowechsel lässt sie stehen`() {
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
        viewModel.removePhoto()

        assertEquals(UiState.Content(withRoute(7)), whileLoading.activity)
        assertEquals(UiState.Loading, whileLoading.route)
        assertEquals(UiState.Content(testRoute), viewModel.state.value.route)
        assertEquals(listOf(7L), api.routeCalls)
        assertEquals(listOf(7L), api.deletedPhotos)
    }
```
Die Prüfungen von `route` und `routeCalls` gelten jetzt nach dem Fotowechsel: Die Strecke steht noch da und wurde nicht neu geladen. `deletedPhotos` zeigt, dass der Fotowechsel wirklich lief.

- [ ] **Step 3: Track – Mindestabstand zum letzten behaltenen Punkt**

In `app/src/test/java/de/touchgrass/data/TrackTest.kt` ersetze:

Alt:
```kotlin
            .withLocation(48.00006, 11.0, 5f)
            .withLocation(48.1234564, 11.9876546, null)
```
Neu:
```kotlin
            .withLocation(48.00006, 11.0, 5f)
            .withLocation(48.0001, 11.0, 5f)
            .withLocation(48.1234564, 11.9876546, null)
```
Der neue Punkt liegt 4,4 m neben dem letzten behaltenen Punkt `[48.00006, 11.0]` und fällt weg, zum ersten Punkt des Abschnitts `[48.0, 11.0]` wären es 11,1 m. Die erwarteten Abschnitte bleiben gleich. Bisher fielen erster und letzter behaltener Punkt bei jeder Prüfung zusammen, ein Vertipper `firstOrNull()` statt `lastOrNull()` blieb deshalb grün.

- [ ] **Step 4: Formate – Tausenderpunkt unabhängig von der Spracheinstellung, Kilometer pro Woche ohne Überlauf**

In `app/src/test/java/de/touchgrass/ui/activities/ActivityFormatTest.kt` ersetze:

Alt:
```kotlin
import org.junit.Assert.assertEquals
import org.junit.Test
```
Neu:
```kotlin
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale
```

In `app/src/test/java/de/touchgrass/ui/activities/ActivityFormatTest.kt` ersetze:

Alt:
```kotlin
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
Neu:
```kotlin
    @Test
    fun `Schritte mit Tausenderpunkt, ein Schritt in der Einzahl`() {
        val default = Locale.getDefault()
        Locale.setDefault(Locale.US)
        try {
            assertEquals("3.120", formatCount(3120))
            assertEquals("100.000", formatCount(100000))
            assertEquals("999", formatCount(999))
            assertEquals("1.000.000", formatCount(1_000_000))
            assertEquals("3.120 Schritte", stepsLabel(3120))
            assertEquals("1 Schritt", stepsLabel(1))
            assertEquals("0 Schritte", stepsLabel(0))
        } finally {
            Locale.setDefault(default)
        }
    }
```
Die Test-JVM läuft hier mit `de_DE`. Ohne `Locale.US` bliebe der Test auch dann grün, wenn `formatCount` die Spracheinstellung des Systems nähme; auf einem englisch eingestellten Handy stünde dann „3,120“. `finally` stellt die Einstellung für die folgenden Tests wieder her, die Tests einer Klasse laufen nacheinander.

In `app/src/test/java/de/touchgrass/ui/stats/StatsFormatTest.kt` ersetze:

Alt:
```kotlin
        val weeks = listOf(2430, 2450, 0, 12346, 49, 50).map { WeekMetersDto("2026-10-05", it) }

        assertEquals(listOf(2.4, 2.5, 0.0, 12.3, 0.0, 0.1), kmPerWeek(weeks))
```
Neu:
```kotlin
        val weeks = listOf(2430, 2450, 0, 12346, 49, 50, Int.MAX_VALUE).map { WeekMetersDto("2026-10-05", it) }

        assertEquals(listOf(2.4, 2.5, 0.0, 12.3, 0.0, 0.1, 2147483.6), kmPerWeek(weeks))
```
Als `Long` gerechnet ergibt `(2.147.483.647 + 50) / 100` den Wert 21.474.836, also 2.147.483,6 km. Als `Int` liefe die Summe über, das Ergebnis wäre −2.147.483,5.

- [ ] **Step 5: Gegenprobe vorbereiten – sechs Stellen im Produktionscode vorübergehend kaputt machen**

Die Prüfungen aus Step 1 bis 4 sichern Verhalten ab, das es schon gibt. Damit sie zeigen, dass sie einen Fehler finden, kommen sechs Fehler in fünf Dateien, jeder mit dem Edit-Werkzeug.

**Fehler 1 (A15): „Verwerfen“ löscht den Zwischenspeicher erst nach dem Timer.** In `app/src/main/java/de/touchgrass/ui/record/RecordViewModel.kt` vorübergehend ersetze:

Alt:
```kotlin
        _state.value.photoPath?.let { File(it).delete() }
        tracks.clear()
        viewModelScope.launch {
            timerStore.clear()
            _state.update { it.copy(photoPath = null, discarded = true) }
```
Neu:
```kotlin
        _state.value.photoPath?.let { File(it).delete() }
        viewModelScope.launch {
            timerStore.clear()
            tracks.clear()
            _state.update { it.copy(photoPath = null, discarded = true) }
```

**Fehler 2 (A15b): „Speichern“ setzt erst den Timer zurück.** In `app/src/main/java/de/touchgrass/ui/record/RecordViewModel.kt` vorübergehend ersetze:

Alt:
```kotlin
                if (current.fromTimer) {
                    tracks.clear()
                    timerStore.clear()
                }
```
Neu:
```kotlin
                if (current.fromTimer) {
                    timerStore.clear()
                    tracks.clear()
                }
```

**Fehler 3 (L3-3): Ein Fotowechsel baut den Zustand der Details neu auf.** In `app/src/main/java/de/touchgrass/ui/activities/ActivityDetailViewModel.kt` vorübergehend ersetze:

Alt:
```kotlin
                _state.update { it.copy(activity = UiState.Content(activity), photoBusy = false, photoPending = pending.has(id)) }
```
Neu:
```kotlin
                _state.update { ActivityDetailUiState(sports = it.sports, activity = UiState.Content(activity), photoPending = pending.has(id)) }
```

**Fehler 4 (L4-3): Mindestabstand zum ersten Punkt des Abschnitts.** In `app/src/main/java/de/touchgrass/data/Track.kt` vorübergehend ersetze:

Alt:
```kotlin
        val last = segments.lastOrNull()?.lastOrNull()
```
Neu:
```kotlin
        val last = segments.lastOrNull()?.firstOrNull()
```

**Fehler 5 (m9-j): Tausenderpunkt nach der Spracheinstellung des Systems.** In `app/src/main/java/de/touchgrass/ui/activities/ActivityFormat.kt` vorübergehend ersetze (der dann ungenutzte Import von `Locale` ergibt nur eine Warnung):

Alt:
```kotlin
fun formatCount(value: Int): String = "%,d".format(Locale.GERMANY, value)
```
Neu:
```kotlin
fun formatCount(value: Int): String = "%,d".format(value)
```

**Fehler 6 (m9-af): Kilometer pro Woche als `Int` gerechnet.** In `app/src/main/java/de/touchgrass/ui/stats/StatsFormat.kt` vorübergehend ersetze:

Alt:
```kotlin
fun kmPerWeek(weeks: List<WeekMetersDto>): List<Double> = weeks.map { ((it.meters.toLong() + 50) / 100) / 10.0 }
```
Neu:
```kotlin
fun kmPerWeek(weeks: List<WeekMetersDto>): List<Double> = weeks.map { ((it.meters + 50) / 100) / 10.0 }
```

- [ ] **Step 6: Gegenprobe ausführen, genau die neuen Prüfungen müssen scheitern**

Run (Wurzelordner): `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest --tests 'de.touchgrass.ui.record.RecordViewModelTest' --tests 'de.touchgrass.ui.activities.ActivityDetailViewModelTest' --tests 'de.touchgrass.data.TrackTest' --tests 'de.touchgrass.ui.activities.ActivityFormatTest' --tests 'de.touchgrass.ui.stats.StatsFormatTest'`
Expected: BUILD FAILED. Unter `app\build\test-results\testDebugUnitTest\` melden `TEST-de.touchgrass.ui.record.RecordViewModelTest.xml` `tests="33" skipped="0" failures="2" errors="0"`, `TEST-de.touchgrass.ui.activities.ActivityDetailViewModelTest.xml` `tests="16" skipped="0" failures="1" errors="0"`, `TEST-de.touchgrass.data.TrackTest.xml` `tests="6" skipped="0" failures="1" errors="0"`, `TEST-de.touchgrass.ui.activities.ActivityFormatTest.xml` `tests="7" skipped="0" failures="1" errors="0"` und `TEST-de.touchgrass.ui.stats.StatsFormatTest.xml` `tests="5" skipped="0" failures="1" errors="0"`. Rot sind genau:
- `Verwerfen löscht Foto und Zwischenspeicher, bevor der Timer zurückgesetzt ist` und `nach dem Speichern ist der Zwischenspeicher weg, bevor der Timer zurückgesetzt ist`, je mit `expected null, but was:<Track(sportLabel=🏃 Joggen, … steps=3120, …)>`,
- `Aktivität mit Strecke lädt die Strecke, ein Fotowechsel lässt sie stehen` mit `expected:<Content(data=RouteDto(…))> but was:<null>`,
- `ungenaue Punkte und Punkte unter 5 Metern Abstand fallen weg`: Der Abschnitt enthält zusätzlich `[48.0001, 11.0]`,
- `Schritte mit Tausenderpunkt, ein Schritt in der Einzahl` mit `expected:<3[.]120> but was:<3[,]120>`,
- `Kilometer pro Woche mit einer Nachkommastelle`: Der letzte Wert ist `-2147483.5` statt `2147483.6`.

Alle anderen Tests der fünf Klassen bleiben grün: Die übrigen Tests zu „Verwerfen“ und „Speichern“ nutzen `FakeTimerStore`, dessen `clear()` sofort zurückkehrt, und kein anderer Test braucht nach einem Fotowechsel mehr als `sports`, `activity` und `photoPending`. Scheitert ein anderer Test oder einer der sechs mit einer anderen Meldung, anhalten und klären.

- [ ] **Step 7: Produktionscode zurücksetzen**

```bash
git checkout -- app/src/main/java/de/touchgrass/ui/record/RecordViewModel.kt app/src/main/java/de/touchgrass/ui/activities/ActivityDetailViewModel.kt app/src/main/java/de/touchgrass/data/Track.kt app/src/main/java/de/touchgrass/ui/activities/ActivityFormat.kt app/src/main/java/de/touchgrass/ui/stats/StatsFormat.kt
git status --short
```
Expected: `git status` zeigt nur ` M app/src/test/java/de/touchgrass/data/TrackTest.kt`, ` M app/src/test/java/de/touchgrass/ui/activities/ActivityDetailViewModelTest.kt`, ` M app/src/test/java/de/touchgrass/ui/activities/ActivityFormatTest.kt`, ` M app/src/test/java/de/touchgrass/ui/record/RecordViewModelTest.kt` und ` M app/src/test/java/de/touchgrass/ui/stats/StatsFormatTest.kt`.

- [ ] **Step 8: Tests ausführen**

Run (Wurzelordner): `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest --tests 'de.touchgrass.ui.record.RecordViewModelTest' --tests 'de.touchgrass.ui.activities.ActivityDetailViewModelTest' --tests 'de.touchgrass.data.TrackTest' --tests 'de.touchgrass.ui.activities.ActivityFormatTest' --tests 'de.touchgrass.ui.stats.StatsFormatTest'`
Expected: keine Ausgabe. Die fünf Berichte melden `tests="33"`, `tests="16"`, `tests="6"`, `tests="7"` und `tests="5"`, jeweils mit `failures="0" errors="0"`.

- [ ] **Step 9: Alle App-Tests**

Run (Wurzelordner): `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest`
Expected: keine Ausgabe, 197 Tests (196 bisherige, 1 neuer in `RecordViewModelTest`). In keiner `TEST-*.xml` unter `app\build\test-results\testDebugUnitTest\` stehen `failures` oder `errors` über 0.

- [ ] **Step 10: Projekttagebuch**

In `docs/projektdoku/projekttagebuch.md` diesen Punkt als letzte Zeile ans Ende des Abschnitts des Arbeitstags setzen:
```markdown
- **Nachbesserung M9, App-Tests:** Ein neuer Test prüft, dass „Speichern“ den Zwischenspeicher mit Strecke und Schritten schon löscht, bevor der Timer zurückgesetzt ist; der Test zu „Verwerfen“ prüft das jetzt auch. So bleiben keine Standorte auf dem Handy, falls Android die App dazwischen beendet. Weitere Prüfungen sind schärfer: Ein Fotowechsel in den Details lässt die geladene Strecke stehen, der Mindestabstand von 5 m gilt zum letzten behaltenen Punkt, Schritte bekommen auch auf einem englisch eingestellten Handy Tausenderpunkte, und die Kilometer pro Woche laufen auch beim größten möglichen Wert nicht über. Eine Gegenprobe mit eingebauten Fehlern machte genau diese Prüfungen rot. App 197 Tests.
```

- [ ] **Step 11: Commit**

```bash
git add app/src/test/java/de/touchgrass/ui/record/RecordViewModelTest.kt app/src/test/java/de/touchgrass/ui/activities/ActivityDetailViewModelTest.kt app/src/test/java/de/touchgrass/data/TrackTest.kt app/src/test/java/de/touchgrass/ui/activities/ActivityFormatTest.kt app/src/test/java/de/touchgrass/ui/stats/StatsFormatTest.kt docs/projektdoku/projekttagebuch.md
git commit -m "App: Tests zu Zwischenspeicher, Details, Track und Formaten geschärft" -m "Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
```

---

### Task 3: App – Dienst folgt dem Zwischenspeicher

**Files:**
- Modify: `app/src/main/java/de/touchgrass/data/Track.kt`, `app/src/main/java/de/touchgrass/ui/record/TimerViewModel.kt`
- Modify: `app/src/main/java/de/touchgrass/recording/RecordingService.kt`, `app/src/main/java/de/touchgrass/recording/AndroidRecorder.kt`, `app/src/main/java/de/touchgrass/MainActivity.kt`
- Test: `app/src/test/java/de/touchgrass/data/TrackTest.kt`, `app/src/test/java/de/touchgrass/ui/record/TimerViewModelTest.kt`
- Modify: `docs/projektdoku/projekttagebuch.md`

**Interfaces:**
- Consumes: `Track` (`resume()`, `pause()`, `paused`, `segments`), `TrackStore.update(change: (Track) -> Track)` (schreibt nur, wenn `change` ein anderes Objekt liefert), `TrackStore.track: StateFlow<Track?>`, `Recorder` mit `access()`, `start(timer)` und `stop()`, `TimerViewModel.start()`, `pause()`, `resume()`, `state.value.timer`, das Interface `TimerStore` (`state`, `save(state: TimerState)`, `clear()`); in `TimerViewModelTest` `tracks`, `recorder` (`FakeRecorder` mit `started` und `stops`), `recordingApi`, `now`, `clock`, aus `testing/Fakes.kt` `FakeTimerStore` (`current`, `save` kehrt sofort zurück); `EXTRA_OPEN_TIMER`.
- Produces:
  - `fun newSegment(): Track` in `Track`: hängt einen leeren Abschnitt an, wenn der letzte nicht schon leer ist; `paused` bleibt, wie es ist.
  - `fun resume(): Track = copy(paused = false).newSegment()`, Verhalten unverändert.
  - `TimerViewModel.start()` tut nichts, solange ein Timer da ist (`state.value.timer != null`).
  - `TimerViewModel.resume()` hebt die Pause im Zwischenspeicher sofort auf (`tracks.update(Track::resume)`), bevor es den Timer speichert und den Dienst startet.
  - `RecordingService.onCreate` beginnt einen neuen Abschnitt (`Track::newSegment`), ohne die Pause aufzuheben. `onStartCommand` beendet den Dienst direkt nach `startForeground` mit `stopSelfResult(startId)`, wenn kein Zwischenspeicher da oder er pausiert ist.
  - `AndroidRecorder.start` startet bei fehlendem oder pausiertem Zwischenspeicher keinen Dienst.
  - `MainActivity.onCreate` öffnet den Timer nicht, wenn der Intent `Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY` trägt.
  - Tests: keine neuen. `` `Start mit Strecke und Schritten legt den Zwischenspeicher an und startet den Dienst` `` heißt jetzt `` `Start mit Strecke und Schritten legt den Zwischenspeicher an und startet den Dienst, ein zweiter Start ändert nichts` ``, `` `Pause beendet den Dienst und vergisst den Zählerstand, Weiter startet ihn neu` `` heißt jetzt `` `Pause beendet den Dienst und vergisst den Zählerstand, Weiter hebt die Pause auf und startet ihn neu` `` und prüft mit einem `TimerStore`, der `save` beobachtet, dass „▶ Weiter“ die Pause vor dem Speichern des Timers aufhebt. `TrackTest` 6, `TimerViewModelTest` 11, App bleibt bei 197.

Ids: L2-2, m9-u, m9-o (ohne den Absturzanteil), m9-v, L2-4.

Ziel:
- Die Pause im Zwischenspeicher hebt nur „▶ Weiter“ im Timer auf, nicht mehr der Start des Dienstes.
- Startet der Dienst ohne laufende, nicht pausierte Aufzeichnung, beendet er sich sofort; `AndroidRecorder` startet ihn dann gar nicht erst.
- Ein laufender Timer lässt sich nicht noch einmal starten.
- „Zuletzt verwendet“ öffnet nicht mehr den Timer.

Unverändert bleiben `Recorder.stop()` mit `stopService` in `pause()`, `stop()` und im Abmelde-Collector sowie `AppContainer.restartRecording()`.

- [ ] **Step 1: Test – ein neuer Abschnitt hebt die Pause nicht auf**

In `app/src/test/java/de/touchgrass/data/TrackTest.kt` ersetze:

Alt:
```kotlin
        assertSame(paused, paused.pause())
        assertFalse(resumed.paused)
```
Neu:
```kotlin
        assertSame(paused, paused.pause())
        assertTrue(paused.newSegment().paused)
        assertEquals(paused.segments.plusElement(emptyList()), paused.newSegment().segments)
        assertFalse(resumed.paused)
```

- [ ] **Step 2: Tests – Weiter hebt die Pause auf, ein zweiter Start ändert nichts**

In `app/src/test/java/de/touchgrass/ui/record/TimerViewModelTest.kt` ersetze:

Alt:
```kotlin
import de.touchgrass.data.TimerState
import de.touchgrass.data.Track
```
Neu:
```kotlin
import de.touchgrass.data.TimerState
import de.touchgrass.data.TimerStore
import de.touchgrass.data.Track
```

In `app/src/test/java/de/touchgrass/ui/record/TimerViewModelTest.kt` ersetze:

Alt:
```kotlin
    @Test
    fun `Start mit Strecke und Schritten legt den Zwischenspeicher an und startet den Dienst`() {
        val viewModel = TimerViewModel(recordingApi, FakeTimerStore(), tracks, recorder, clock)

        viewModel.onSportChange("RUNNING")
        val preview = viewModel.state.value.recordingLabel
        viewModel.start()

        val state = viewModel.state.value
```
Neu:
```kotlin
    @Test
    fun `Start mit Strecke und Schritten legt den Zwischenspeicher an und startet den Dienst, ein zweiter Start ändert nichts`() {
        val viewModel = TimerViewModel(recordingApi, FakeTimerStore(), tracks, recorder, clock)

        viewModel.onSportChange("RUNNING")
        val preview = viewModel.state.value.recordingLabel
        viewModel.start()
        viewModel.start()

        val state = viewModel.state.value
```
Die Prüfungen danach bleiben, `recorder.started` muss weiter genau einen Eintrag haben. Mit `MainDispatcherRule` (`UnconfinedTestDispatcher`) steht der Timer nach dem ersten `start()` schon im Zustand.

In `app/src/test/java/de/touchgrass/ui/record/TimerViewModelTest.kt` ersetze:

Alt:
```kotlin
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
```
Neu:
```kotlin
    @Test
    fun `Pause beendet den Dienst und vergisst den Zählerstand, Weiter hebt die Pause auf und startet ihn neu`() {
        val store = FakeTimerStore()
        val pausedWhenSaved = mutableListOf<Boolean?>()
        val watched = object : TimerStore by store {
            override suspend fun save(state: TimerState) {
                pausedWhenSaved += tracks.track.value?.paused
                store.save(state)
            }
        }
        val viewModel = TimerViewModel(recordingApi, watched, tracks, recorder, clock)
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
        assertEquals(false, tracks.track.value?.paused)
        assertEquals(listOf(false, true, false), pausedWhenSaved)
    }
```
`FakeRecorder` startet keinen Dienst. Die Pause im Zwischenspeicher muss also `TimerViewModel.resume()` selbst aufheben. `pausedWhenSaved` hält fest, ob der Zwischenspeicher beim Speichern des Timers pausiert war: beim Start nein, bei der Pause ja, bei „▶ Weiter“ schon nicht mehr. Hebt `resume()` die Pause erst nach `timerStore.save` auf, steht dort zuletzt `true`. Diese Reihenfolge ist der Kern der Korrektur: Ein „⏹ Stopp“ während des Speicherns setzt die Pause wieder, ein späteres Aufheben in der Coroutine machte das rückgängig, und der Dienst zeichnete in die gestoppte Aufzeichnung weiter. Am Ende des Tests ist die Pause in beiden Reihenfolgen aufgehoben, weil `FakeTimerStore` sofort zurückkehrt; den Unterschied zeigt nur der Blick beim Speichern.

- [ ] **Step 3: Tests ausführen, sie müssen scheitern**

Run (Wurzelordner): `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest --tests 'de.touchgrass.data.TrackTest' --tests 'de.touchgrass.ui.record.TimerViewModelTest'`
Expected: BUILD FAILED, Kompilierfehler in `TrackTest.kt`: `Unresolved reference 'newSegment'.` Es gibt `Track.newSegment()` noch nicht.

- [ ] **Step 4: Neuer Abschnitt ohne Weiter**

In `app/src/main/java/de/touchgrass/data/Track.kt` ersetze:

Alt:
```kotlin
    fun resume(): Track =
        copy(paused = false, segments = if (segments.lastOrNull()?.isEmpty() == true) segments else segments.plusElement(emptyList()))
```
Neu:
```kotlin
    fun newSegment(): Track = if (segments.lastOrNull()?.isEmpty() == true) this else copy(segments = segments.plusElement(emptyList()))

    fun resume(): Track = copy(paused = false).newSegment()
```
`resume()` verhält sich wie bisher und liefert immer eine Kopie, `TrackStore.update` schreibt also weiter. `newSegment()` liefert bei leerem letzten Abschnitt dasselbe Objekt, dann schreibt `TrackStore.update` nichts.

- [ ] **Step 5: Tests ausführen, zwei scheitern noch**

Run (Wurzelordner): `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest --tests 'de.touchgrass.data.TrackTest' --tests 'de.touchgrass.ui.record.TimerViewModelTest'`
Expected: BUILD FAILED. `TEST-de.touchgrass.data.TrackTest.xml` meldet `tests="6" skipped="0" failures="0" errors="0"`, `TEST-de.touchgrass.ui.record.TimerViewModelTest.xml` meldet `tests="11" skipped="0" failures="2" errors="0"`. Rot sind genau:
- `Start mit Strecke und Schritten legt den Zwischenspeicher an und startet den Dienst, ein zweiter Start ändert nichts`: `recorder.started` hat zwei Einträge `TimerState(sportCode=RUNNING, …)` statt einem,
- `Pause beendet den Dienst und vergisst den Zählerstand, Weiter hebt die Pause auf und startet ihn neu` mit `expected:<false> but was:<true>`.

- [ ] **Step 6: Weiter hebt die Pause auf, ein laufender Timer startet nicht neu**

In `app/src/main/java/de/touchgrass/ui/record/TimerViewModel.kt` ersetze:

Alt:
```kotlin
    fun start() {
        val current = _state.value
        val sportCode = current.sportCode ?: return _state.update { it.copy(error = "Bitte eine Sportart wählen.") }
```
Neu:
```kotlin
    fun start() {
        val current = _state.value
        if (current.timer != null) return
        val sportCode = current.sportCode ?: return _state.update { it.copy(error = "Bitte eine Sportart wählen.") }
```

In `app/src/main/java/de/touchgrass/ui/record/TimerViewModel.kt` ersetze:

Alt:
```kotlin
        _state.update { it.copy(access = recorder.access()) }
        viewModelScope.launch {
            timerStore.save(timer)
            if (tracks.track.value != null) recorder.start(timer)
        }
```
Neu:
```kotlin
        _state.update { it.copy(access = recorder.access()) }
        tracks.update(Track::resume)
        viewModelScope.launch {
            timerStore.save(timer)
            if (tracks.track.value != null) recorder.start(timer)
        }
```
Die Pause verschwindet sofort und nicht erst nach `timerStore.save`. Tippt man während des Speicherns „⏹ Stopp“, setzt `Track::pause` sie wieder, und `AndroidRecorder.start` startet danach keinen Dienst (Step 10). „⏸ Pause“ erscheint erst nach dem Speichern, wenn der Timer über `timerStore.state` zurückkommt; dann hat `resume()` den Dienst schon gestartet, und `pause()` beendet ihn mit `recorder.stop()`. Ohne Zwischenspeicher tut `tracks.update` nichts.

- [ ] **Step 7: Tests ausführen**

Run (Wurzelordner): `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest --tests 'de.touchgrass.data.TrackTest' --tests 'de.touchgrass.ui.record.TimerViewModelTest'`
Expected: keine Ausgabe. `TEST-de.touchgrass.data.TrackTest.xml` meldet `tests="6" skipped="0" failures="0" errors="0"`, `TEST-de.touchgrass.ui.record.TimerViewModelTest.xml` meldet `tests="11" skipped="0" failures="0" errors="0"`.

- [ ] **Step 8: Gegenprobe – die Pause erst nach dem Speichern aufheben**

Am Ende des Tests ist die Pause auch dann aufgehoben, wenn `resume()` sie erst nach `timerStore.save` aufhebt. Damit die Prüfung von `pausedWhenSaved` zeigt, dass sie diesen Fehler findet, kommt das Aufheben vorübergehend hinter `timerStore.save`, mit dem Edit-Werkzeug.

In `app/src/main/java/de/touchgrass/ui/record/TimerViewModel.kt` vorübergehend ersetze:

Alt:
```kotlin
        tracks.update(Track::resume)
        viewModelScope.launch {
            timerStore.save(timer)
```
Neu:
```kotlin
        viewModelScope.launch {
            timerStore.save(timer)
            tracks.update(Track::resume)
```

Run (Wurzelordner): `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest --tests 'de.touchgrass.ui.record.TimerViewModelTest'`
Expected: BUILD FAILED, `TEST-de.touchgrass.ui.record.TimerViewModelTest.xml` meldet `tests="11" skipped="0" failures="1" errors="0"`. Rot ist nur `Pause beendet den Dienst und vergisst den Zählerstand, Weiter hebt die Pause auf und startet ihn neu` mit `expected:<[false, true, false]> but was:<[false, true, true]>`. Scheitert ein anderer Test oder dieser mit einer anderen Meldung, anhalten und klären.

Danach dieselbe Stelle mit dem Edit-Werkzeug zurücksetzen (Alt und Neu vertauscht). `git checkout --` geht hier nicht: Es nähme auch die Änderungen aus Step 6 zurück, die noch nicht committet sind.

Run (Wurzelordner): `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest --tests 'de.touchgrass.data.TrackTest' --tests 'de.touchgrass.ui.record.TimerViewModelTest'`
Expected: keine Ausgabe, wie in Step 7 melden die Berichte `tests="6"` und `tests="11"`, jeweils mit `failures="0" errors="0"`.

- [ ] **Step 9: Dienst beginnt nur einen Abschnitt und beendet sich ohne laufende Aufzeichnung**

In `app/src/main/java/de/touchgrass/recording/RecordingService.kt` ersetze:

Alt:
```kotlin
        // Jeder Start des Dienstes beginnt einen neuen Abschnitt und hebt die Pause auf, auch der Neustart, nachdem Android den Dienst beendet hat.
        // So verbindet die Strecke nie Punkte über eine Pause oder eine Lücke hinweg.
        trackStore.update(Track::resume)
```
Neu:
```kotlin
        // Jeder Start des Dienstes beginnt einen neuen Abschnitt, auch der Neustart, nachdem Android den Dienst beendet hat.
        // So verbindet die Strecke nie Punkte über eine Pause oder eine Lücke hinweg.
        trackStore.update(Track::newSegment)
```

In `app/src/main/java/de/touchgrass/recording/RecordingService.kt` ersetze:

Alt:
```kotlin
            serviceTypes(RecordingParts(route, steps)),
        )
        if (route && locationListener == null) startLocation()
```
Neu:
```kotlin
            serviceTypes(RecordingParts(route, steps)),
        )
        // Die Pause hebt nur „▶ Weiter“ im Timer auf. Ein später Start nach „Stopp“, „Pause“ oder Abmelden endet deshalb sofort,
        // startForeground muss aber trotzdem vorher kommen, sonst beendet Android die App. stopSelfResult(startId) beendet einen
        // schnellen neuen Start nicht mit.
        val track = trackStore.track.value
        if (track == null || track.paused) {
            stopSelfResult(startId)
            return START_NOT_STICKY
        }
        if (route && locationListener == null) startLocation()
```
Der Kommentar in `onStartCommand` ist die einzige neue Begründung im Dienst; den Kommentar in `onCreate` kürzt diese Aufgabe nur, den in `MainActivity.onCreate` ergänzt Step 11 um „Zuletzt verwendet“. `onCreate` läuft vor `onStartCommand`; bei einem verspäteten Start bekommt eine pausierte Aufzeichnung dort höchstens einen leeren Abschnitt, den `route()` und `distanceM()` nicht beachten und den ein späteres „▶ Weiter“ übernimmt. `onDestroy` entfernt wie bisher die Benachrichtigung, Standort und Schrittzähler sind in diesem Fall gar nicht angemeldet.

- [ ] **Step 10: Kein Start bei pausiertem Zwischenspeicher**

In `app/src/main/java/de/touchgrass/recording/AndroidRecorder.kt` ersetze:

Alt:
```kotlin
        val track = tracks.track.value ?: return
```
Neu:
```kotlin
        val track = tracks.track.value?.takeUnless { it.paused } ?: return
```
So blitzt die Benachrichtigung bei „▶ Weiter“ und sofort „⏹ Stopp“ nicht kurz auf. Was damit abgedeckt ist:
- **„▶ Weiter“ und sofort „⏹ Stopp“:** `AndroidRecorder.start` sieht den pausierten Zwischenspeicher und startet nichts. Bei „▶ Weiter“ und gleich „⏸ Pause“ beendet `recorder.stop()` in `pause()` den schon gestarteten Dienst.
- **„Stopp“ oder Abmelden zwischen dieser Prüfung und `onStartCommand`:** Der Dienst beendet sich nach `startForeground` selbst (Step 9).
- **`restartRecording` gegen den Abmelde-Collector:** Kommt der Start nach `trackStore.clear()`, startet nichts; liegt er dazwischen, beendet sich der Dienst in `onStartCommand`.
- **Offen** bleibt nur der theoretische Absturz, wenn `stopService` innerhalb weniger Millisekunden nach `startForegroundService` kommt (Entscheidung 1).

- [ ] **Step 11: „Zuletzt verwendet“ öffnet nicht den Timer**

In `app/src/main/java/de/touchgrass/MainActivity.kt` ersetze:

Alt:
```kotlin
        // Nach einer Drehung oder einem Neustart des Prozesses kommt derselbe Intent noch einmal, dann nicht erneut zum Timer.
        if (savedInstanceState == null && intent.getBooleanExtra(EXTRA_OPEN_TIMER, false)) openTimer = true
```
Neu:
```kotlin
        // Nach einer Drehung, einem Neustart des Prozesses oder beim Öffnen aus „Zuletzt verwendet“ kommt derselbe Intent noch einmal, dann nicht erneut zum Timer.
        if (savedInstanceState == null && (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) == 0 && intent.getBooleanExtra(EXTRA_OPEN_TIMER, false)) openTimer = true
```
`Intent` ist schon importiert. Hat der Tipp auf die Benachrichtigung die Aufgabe neu erzeugt, liefert „Zuletzt verwendet“ später denselben Intent ohne gespeicherten Zustand, aber mit diesem Flag. Bisher öffnete sich dann „➕ Aktivität“ statt der Karte, unter Android 8 bis 11 bei jedem Öffnen nach „Zurück“, ab Android 12 nach einem Neustart des Handys. `onNewIntent` bleibt, wie es ist.

Dienst, `AndroidRecorder` und `MainActivity` laufen in keinem JVM-Test. Von Hand geprüft wird das nach dem Push mit den Handtests 2 und 3 der Gesamtprüfung, die Task 11 in die Übergabe schreibt.

- [ ] **Step 12: Build und Lint**

Run (Wurzelordner): `.\gradlew.bat --no-daemon -q assembleDebug :app:lintDebug`
Expected: Build erfolgreich. Ausgegeben wird nur die Zeile `Wrote HTML report to file:///…/app/build/reports/lint-results-debug.html`, die letzte Zeile von `app\build\reports\lint-results-debug.txt` lautet `0 errors, 30 warnings` (siehe „Ausführungshinweise“).

- [ ] **Step 13: Alle App-Tests**

Run (Wurzelordner): `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest`
Expected: keine Ausgabe, 197 Tests, unverändert seit Task 2. In keiner `TEST-*.xml` unter `app\build\test-results\testDebugUnitTest\` stehen `failures` oder `errors` über 0.

- [ ] **Step 14: Projekttagebuch**

In `docs/projektdoku/projekttagebuch.md` diesen Punkt als letzte Zeile ans Ende des Abschnitts des Arbeitstags setzen:
```markdown
- **Nachbesserung M9, App – Dienst folgt dem Zwischenspeicher:** Kommt der Start des Hintergrunddienstes zu spät, etwa wenn man „▶ Weiter“ und sofort „⏹ Stopp“ tippt, zeichnet er nicht mehr in die schon beendete Aufzeichnung weiter: Die App startet ihn nur bei einer laufenden, nicht pausierten Aufzeichnung, und findet er beim Start keine, beendet er sich sofort. Die Pause hebt jetzt nur „▶ Weiter“ im Timer auf, und zwar schon bevor der Timer gespeichert ist; ein Test prüft das, eine Gegenprobe, die die Pause erst nach dem Speichern aufhebt, machte ihn rot. Ein laufender Timer lässt sich nicht noch einmal starten. Öffnet man TouchGrass aus „Zuletzt verwendet“, erscheint nicht mehr der Timer, nur weil die App früher über die Benachrichtigung geöffnet wurde. App 197 Tests.
```

- [ ] **Step 15: Commit**

```bash
git add app/src/main/java/de/touchgrass/data/Track.kt app/src/main/java/de/touchgrass/ui/record/TimerViewModel.kt app/src/main/java/de/touchgrass/recording/RecordingService.kt app/src/main/java/de/touchgrass/recording/AndroidRecorder.kt app/src/main/java/de/touchgrass/MainActivity.kt app/src/test/java/de/touchgrass/data/TrackTest.kt app/src/test/java/de/touchgrass/ui/record/TimerViewModelTest.kt docs/projektdoku/projekttagebuch.md
git commit -m "App: Dienst folgt dem Zwischenspeicher, Pause endet nur mit Weiter" -m "Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
```

---

### Task 4: App – Karten-Fenster vergisst die Strecke beim Schließen

**Files:**
- Modify: `app/src/main/java/de/touchgrass/ui/map/MapViewModel.kt`, `app/src/main/java/de/touchgrass/ui/map/MapScreen.kt`
- Test: `app/src/test/java/de/touchgrass/ui/map/MapViewModelTest.kt`
- Modify: `docs/projektdoku/projekttagebuch.md`

**Interfaces:**
- Consumes: `MapViewModel(api: SportApi)` mit `loadRoute(activityId: Long)` und `route: StateFlow<SheetRoute?>`, `data class SheetRoute(val activityId: Long, val route: UiState<RouteDto>)`, `routeState` aus `RouteMap.kt`; aus `testing/Fakes.kt` `FakeSportApi`, `testRoute`, `MainDispatcherRule`; in `MapScreen.kt` `ActivityMap(content, route, onLoadRoute)` und der Block `selected?.let { activity -> … }`.
- Produces:
  - `fun clearRoute()` in `MapViewModel`: setzt `route` auf `null`. Eine Antwort, die danach kommt, schreibt wegen der Prüfung der Id nichts mehr.
  - `private fun ActivityMap(content: MapContent, route: SheetRoute?, onLoadRoute: (Long) -> Unit, onClearRoute: () -> Unit)`, `MapScreen` übergibt `viewModel::clearRoute`.
  - Im Block, der das Fenster zeigt, `DisposableEffect(activity.id) { onDispose { onClearRoute() } }`.
  - Test: `` `Karten-Fenster lädt die Strecke der angetippten Aktivität` `` heißt jetzt `` `Karten-Fenster lädt die Strecke der angetippten Aktivität und vergisst sie beim Schließen` ``, `MapViewModelTest` bleibt bei 4, App bei 197.

Ids: L3-1, m9-ac.

- [ ] **Step 1: Test – das Fenster vergisst die Strecke**

In `app/src/test/java/de/touchgrass/ui/map/MapViewModelTest.kt` ersetze:

Alt:
```kotlin
import org.junit.Assert.assertEquals
import org.junit.Rule
```
Neu:
```kotlin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
```

In `app/src/test/java/de/touchgrass/ui/map/MapViewModelTest.kt` ersetze:

Alt:
```kotlin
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
```
Neu:
```kotlin
    @Test
    fun `Karten-Fenster lädt die Strecke der angetippten Aktivität und vergisst sie beim Schließen`() {
        val loading = mapOf(7L to CompletableDeferred<RouteDto>(), 8L to CompletableDeferred<RouteDto>(), 9L to CompletableDeferred<RouteDto>())
        val api = object : FakeSportApi() {
            override suspend fun route(id: Long): RouteDto = loading.getValue(id).await()
        }
        val viewModel = MapViewModel(api)

        viewModel.loadRoute(8)
        viewModel.loadRoute(7)
        val whileLoading = viewModel.route.value
        loading.getValue(7).complete(testRoute)
        loading.getValue(8).complete(RouteDto(emptyList()))
        val loaded = viewModel.route.value
        viewModel.clearRoute()
        val closed = viewModel.route.value
        viewModel.loadRoute(9)
        viewModel.clearRoute()
        loading.getValue(9).complete(testRoute)

        assertEquals(SheetRoute(7, UiState.Loading), whileLoading)
        assertEquals(SheetRoute(7, UiState.Content(testRoute)), loaded)
        assertNull(closed)
        assertNull(viewModel.route.value)
    }
```
Der zweite Teil schließt das Fenster von Aktivität 9 während des Ladens: Die späte Antwort darf danach nichts mehr schreiben.

- [ ] **Step 2: Test ausführen, er muss scheitern**

Run (Wurzelordner): `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest --tests 'de.touchgrass.ui.map.MapViewModelTest'`
Expected: BUILD FAILED, Kompilierfehler in `MapViewModelTest.kt`: `Unresolved reference 'clearRoute'.`

- [ ] **Step 3: Strecke des Fensters zurücksetzen**

In `app/src/main/java/de/touchgrass/ui/map/MapViewModel.kt` ersetze:

Alt:
```kotlin
            if (_route.value?.activityId == activityId) _route.value = SheetRoute(activityId, result)
        }
    }
}
```
Neu:
```kotlin
            if (_route.value?.activityId == activityId) _route.value = SheetRoute(activityId, result)
        }
    }

    fun clearRoute() {
        _route.value = null
    }
}
```

- [ ] **Step 4: Test ausführen**

Run (Wurzelordner): `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest --tests 'de.touchgrass.ui.map.MapViewModelTest'`
Expected: keine Ausgabe, `TEST-de.touchgrass.ui.map.MapViewModelTest.xml` meldet `tests="4" skipped="0" failures="0" errors="0"`.

- [ ] **Step 5: Das Fenster vergisst die Strecke, sobald es verschwindet**

In `app/src/main/java/de/touchgrass/ui/map/MapScreen.kt` ersetze:

Alt:
```kotlin
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
```
Neu:
```kotlin
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
```

In `app/src/main/java/de/touchgrass/ui/map/MapScreen.kt` ersetze:

Alt:
```kotlin
        is UiState.Content -> ActivityMap(s.data, route, viewModel::loadRoute)
```
Neu:
```kotlin
        is UiState.Content -> ActivityMap(s.data, route, viewModel::loadRoute, viewModel::clearRoute)
```

In `app/src/main/java/de/touchgrass/ui/map/MapScreen.kt` ersetze:

Alt:
```kotlin
private fun ActivityMap(content: MapContent, route: SheetRoute?, onLoadRoute: (Long) -> Unit) {
```
Neu:
```kotlin
private fun ActivityMap(content: MapContent, route: SheetRoute?, onLoadRoute: (Long) -> Unit, onClearRoute: () -> Unit) {
```

In `app/src/main/java/de/touchgrass/ui/map/MapScreen.kt` ersetze:

Alt:
```kotlin
    selected?.let { activity ->
        LaunchedEffect(activity.id) { if (activity.hasRoute) onLoadRoute(activity.id) }
```
Neu:
```kotlin
    selected?.let { activity ->
        // Das Fenster darf nie mit der Strecke einer früheren Öffnung beginnen, sonst entsteht eine MapView, die im nächsten Bild
        // wieder verschwindet, bevor MapLibre sie freigeben kann. onDispose statt onDismiss, weil das Fenster auch durch den Tipp
        // auf die Benachrichtigung oder einen Neuaufbau der Activity verschwindet.
        DisposableEffect(activity.id) { onDispose { onClearRoute() } }
        LaunchedEffect(activity.id) { if (activity.hasRoute) onLoadRoute(activity.id) }
```
Bisher stand nach dem Schließen noch die alte Strecke in `route`. Tippte man denselben Marker erneut an, baute das Fenster im ersten Bild eine Karte aus diesem Inhalt, die im nächsten Bild (Laden) wieder verschwand, bevor MapLibre Compose seinen Beobachter angemeldet hatte; je Öffnung blieben ein Render-Thread, die MapView und über den Context die Activity im Speicher. Jetzt zeigt jede neue Öffnung zuerst die graue Fläche. Das Fenster verschwindet auch ohne `onDismiss`: Der Tipp auf die Benachrichtigung wechselt den Reiter, ein Neuaufbau der Activity verwirft `selected`. `onDispose` läuft in allen Fällen. Die Karte und das Fenster laufen in keinem JVM-Test; von Hand geprüft wird das nach dem Push mit Handtest 1 der Gesamtprüfung, den Task 11 in die Übergabe schreibt.

- [ ] **Step 6: Build und Lint**

Run (Wurzelordner): `.\gradlew.bat --no-daemon -q assembleDebug :app:lintDebug`
Expected: Build erfolgreich. Ausgegeben wird nur die Zeile `Wrote HTML report to file:///…/app/build/reports/lint-results-debug.html`, die letzte Zeile von `app\build\reports\lint-results-debug.txt` lautet `0 errors, 30 warnings` (siehe „Ausführungshinweise“).

- [ ] **Step 7: Alle App-Tests**

Run (Wurzelordner): `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest`
Expected: keine Ausgabe, 197 Tests, unverändert seit Task 2. In keiner `TEST-*.xml` unter `app\build\test-results\testDebugUnitTest\` stehen `failures` oder `errors` über 0.

- [ ] **Step 8: Projekttagebuch**

In `docs/projektdoku/projekttagebuch.md` diesen Punkt als letzte Zeile ans Ende des Abschnitts des Arbeitstags setzen:
```markdown
- **Nachbesserung M9, App – Karten-Fenster:** Verschwindet das Fenster eines Markers, vergisst die App dessen Strecke, egal ob man es schließt, auf die Benachrichtigung tippt oder das Handy dreht. Ein erneut geöffnetes Fenster beginnt so immer mit der grauen Fläche statt kurz mit einer alten Karte, die MapLibre danach nicht mehr freigab und die im Speicher liegen blieb. Auch eine Antwort, die erst nach dem Schließen ankommt, bleibt nicht mehr für die nächste Öffnung liegen. App 197 Tests.
```

- [ ] **Step 9: Commit**

```bash
git add app/src/main/java/de/touchgrass/ui/map/MapViewModel.kt app/src/main/java/de/touchgrass/ui/map/MapScreen.kt app/src/test/java/de/touchgrass/ui/map/MapViewModelTest.kt docs/projektdoku/projekttagebuch.md
git commit -m "App: Karten-Fenster vergisst die Strecke beim Schließen" -m "Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
```

---

### Task 5: App – Weiter direkt nach Stopp startet nichts

Nachtrag nach der Zusammenführung `f3f2a36` (siehe Kopf). In der Pause stehen „▶ Weiter“ und „⏹ Stopp“ nebeneinander. `stop()` beendet den Dienst und pausiert den Zwischenspeicher sofort, öffnet das Formular aber erst, nachdem der pausierte Timer gespeichert ist. Tippt man in dieser Zeit „▶ Weiter“, hebt `resume()` die Pause auf und startet den Dienst: Das Formular geht trotzdem auf, die Aufzeichnung läuft daneben weiter, und die Benachrichtigung bleibt auch nach „Speichern“ oder „Verwerfen“. **Entscheidung des Controllers:** `TimerViewModel` merkt sich ab `stop()` bis `onFormOpened()`, dass gestoppt wird; `resume()` tut in dieser Zeit nichts. Kommt man mit „← Zurück“ aus dem Formular, geht „▶ Weiter“ wie bisher. Die Begründung steht als einziger Kommentar am neuen Feld.

**Files:**
- Modify: `app/src/main/java/de/touchgrass/ui/record/TimerViewModel.kt`
- Modify: `app/src/test/java/de/touchgrass/ui/record/TimerViewModelTest.kt`
- Modify: `docs/projektdoku/projekttagebuch.md`

Testzahl: unverändert, App 205 (nach der Zusammenführung), TimerViewModelTest 11.

- [ ] **Step 1: Prüfung im Test zum Stoppen ergänzen**

In `app/src/test/java/de/touchgrass/ui/record/TimerViewModelTest.kt`, im Test `Stopp beendet den Dienst`, ersetze:

Alt:
```kotlin
        assertTrue(File(folder.root, "track.json").exists())
        assertEquals(now, store.current.value?.pausedSince)
        assertTrue(viewModel.state.value.openForm)
    }
```
Neu:
```kotlin
        assertTrue(File(folder.root, "track.json").exists())
        assertEquals(now, store.current.value?.pausedSince)
        assertTrue(viewModel.state.value.openForm)

        viewModel.resume()
        assertEquals(1, recorder.started.size)
        assertEquals(true, tracks.track.value?.paused)
        assertEquals(now, store.current.value?.pausedSince)

        viewModel.onFormOpened()
        viewModel.resume()
        assertEquals(2, recorder.started.size)
        assertEquals(false, tracks.track.value?.paused)
    }
```
Bis `onFormOpened()` bleibt „▶ Weiter“ ohne Wirkung: kein zweiter Start des Dienstes, der Zwischenspeicher bleibt pausiert, der Timer bleibt beim Stopp stehen. Danach (zurück aus dem Formular) setzt „▶ Weiter“ fort.

- [ ] **Step 2: Test ausführen, er muss scheitern**

Run (Wurzelordner): `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest --tests 'de.touchgrass.ui.record.TimerViewModelTest'`
Expected: FAIL, 11 Tests, 1 failure in `Stopp beendet den Dienst` bei `assertEquals(1, recorder.started.size)`: expected:<1> but was:<2>.

- [ ] **Step 3: Weiter während des Stoppens wirkungslos machen**

In `app/src/main/java/de/touchgrass/ui/record/TimerViewModel.kt` ersetze:

Alt:
```kotlin
    val state: StateFlow<TimerUiState> = _state.asStateFlow()
```
Neu:
```kotlin
    val state: StateFlow<TimerUiState> = _state.asStateFlow()

    // „⏹ Stopp“ öffnet das Formular erst, wenn der pausierte Timer gespeichert ist. Bis dahin steht in der Pause noch „▶ Weiter“ da, und ein Tipp darauf würde die Aufzeichnung neben dem Formular neu starten.
    private var stopping = false
```

Alt:
```kotlin
    fun resume() {
        val timer = _state.value.timer?.resume(clock.instant()) ?: return
```
Neu:
```kotlin
    fun resume() {
        if (stopping) return
        val timer = _state.value.timer?.resume(clock.instant()) ?: return
```

Alt:
```kotlin
    fun stop() {
        val timer = _state.value.timer ?: return
        recorder.stop()
```
Neu:
```kotlin
    fun stop() {
        val timer = _state.value.timer ?: return
        stopping = true
        recorder.stop()
```

Alt:
```kotlin
    fun onFormOpened() = _state.update { it.copy(openForm = false) }
```
Neu:
```kotlin
    fun onFormOpened() {
        stopping = false
        _state.update { it.copy(openForm = false) }
    }
```

- [ ] **Step 4: Test ausführen**

Run: `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest --tests 'de.touchgrass.ui.record.TimerViewModelTest'`
Expected: keine Ausgabe, TimerViewModelTest 11 Tests, 0 failures.

- [ ] **Step 5: Alle App-Tests**

Run: `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest`
Expected: keine Ausgabe, 205 Tests, 0 failures, 0 errors.

- [ ] **Step 6: Build und Lint**

Run: `.\gradlew.bat --no-daemon -q assembleDebug :app:lintDebug`
Expected: Build erfolgreich, Lint gibt nur „Wrote HTML report …“ aus; letzte Zeile von `app\build\reports\lint-results-debug.txt`: 0 errors, 30 warnings, keine neue Warnung.

- [ ] **Step 7: Projekttagebuch**

In `docs/projektdoku/projekttagebuch.md` als letzte Zeile ans Ende des Abschnitts des Arbeitstags (heute „## 02.12.2026 – M9 Strecke und Schritte“, Regel aus den Ausführungshinweisen, CRLF):
```markdown
- **Nachbesserung M9, Weiter direkt nach Stopp:** In der Pause stehen „▶ Weiter“ und „⏹ Stopp“ nebeneinander, und das Formular öffnet sich erst, wenn der pausierte Timer gespeichert ist. Ein Tipp auf „▶ Weiter“ in diesem Augenblick startete die Aufzeichnung neu; sie lief dann neben dem Formular weiter, und die Benachrichtigung blieb auch nach dem Speichern. Jetzt bleibt „▶ Weiter“ ohne Wirkung, bis das Formular offen ist. Der Test zum Stoppen prüft das mit. App 205 Tests.
```

- [ ] **Step 8: Commit**

```bash
git add app/src/main/java/de/touchgrass/ui/record/TimerViewModel.kt app/src/test/java/de/touchgrass/ui/record/TimerViewModelTest.kt docs/projektdoku/projekttagebuch.md
git commit -m "App: Weiter direkt nach Stopp startet keine Aufzeichnung" -m "Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
```
