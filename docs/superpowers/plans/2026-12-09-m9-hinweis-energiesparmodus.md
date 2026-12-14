# M9 Hinweis zum Energiesparmodus – Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Der Timer zeigt bei einer Aufzeichnung mit Strecke den Hinweis „Im Energiesparmodus wird die Strecke ungenau, solange der Bildschirm aus ist.“, wenn der Energiesparmodus von Android den Standort bei ausgeschaltetem Bildschirm abschaltet oder drosselt. Danach nennen Hauptentwurf, README, Testcheckliste, Übergabe, Projektdoku, Konzept und Folien den Energiesparmodus als Ursache der ungenauen Strecken und den neuen Hinweis.

**Architecture:** `RecordingAccess` bekommt das Feld `batterySaver`. Die reine Funktion `batterySaverLimitsLocation` in `Recorder.kt` entscheidet aus Energiesparmodus, Standort-Modus und Android-Version, `AndroidRecorder.access()` liest beides aus dem `PowerManager`. `recordingHints` zeigt die neue Konstante `BATTERY_SAVER` nur, wenn eine Strecke aufgezeichnet wird. `TimerScreen` meldet in einem `LifecycleStartEffect` einen `BroadcastReceiver` für `PowerManager.ACTION_POWER_SAVE_MODE_CHANGED` an, der `refreshAccess()` aufruft.

**Tech Stack:** wie M9: Kotlin 2.2.10, Jetpack Compose, androidx.core 1.19.0 (`ContextCompat.registerReceiver`), lifecycle-runtime-compose 2.11.0 (`LifecycleStartEffect`), JUnit 4 und kotlinx-coroutines-test in der App. Backend, API und Datenbank bleiben unverändert.

**Grundlage:** der Entwurf `docs/superpowers/specs/2026-12-09-hinweis-energiesparmodus-design.md` (Commit `b0bae98`), vom User am 14.12.2026 abgenommen. Er ist verbindlich, dieser Plan legt nur die Einzelheiten fest.

## Global Constraints

- Alle Commits direkt auf `master`, keine Branches, nicht pushen. Gepusht wird nur vom User.
- Commit-Nachrichten auf Deutsch. Die Nachricht steht in einer UTF-8-Datei unter `.superpowers/sdd/` (von Git ignoriert) und geht mit `git commit -q -F <Datei>` hinein, ihre letzte Zeile ist `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`. `git add` nennt jede Datei der Aufgabe einzeln. `.idea/` wird nie angefasst oder committet.
- Jede Aufgabe ergänzt im selben Commit genau einen Punkt im Projekttagebuch `docs/projektdoku/projekttagebuch.md`, Text wörtlich aus der Aufgabe, als letzte Zeile unter dem Abschnitt des Arbeitstags (Regel unter „Ausführungshinweise“).
- Hinweistext wörtlich: „Im Energiesparmodus wird die Strecke ungenau, solange der Bildschirm aus ist.“ als `const val BATTERY_SAVER` in `RecordingFormat.kt`.
- Bedingung: Der Energiesparmodus ist an, und `PowerManager.getLocationPowerSaveMode()` liefert `LOCATION_MODE_GPS_DISABLED_WHEN_SCREEN_OFF`, `LOCATION_MODE_ALL_DISABLED_WHEN_SCREEN_OFF` oder `LOCATION_MODE_THROTTLE_REQUESTS_WHEN_SCREEN_OFF`. `LOCATION_MODE_NO_CHANGE` und `LOCATION_MODE_FOREGROUND_ONLY` zählen nicht. Unter API 28 (`Build.VERSION_CODES.P`) zählt jeder Energiesparmodus.
- Der Hinweis erscheint nur bei `recordingParts(track, access).route` und steht vor den Hinweisen zu Schritten und Benachrichtigungen. Ohne genauen Standort bleibt es bei `NO_FINE_LOCATION`. Er steht wie die anderen Hinweise im Timer unter km und Schritten, während der Aufzeichnung und in der Pause.
- Der Empfänger ist nur angemeldet, solange der Timer zu sehen ist (`LifecycleStartEffect`, Abmelden in `onStopOrDispose`), mit `ContextCompat.registerReceiver` und `ContextCompat.RECEIVER_NOT_EXPORTED`.
- Nicht Teil des Plans: ein Hinweis vor dem Start oder in der Benachrichtigung, ein Knopf zu den Einstellungen, Hinweise bei Akku „Eingeschränkt“ oder ausgeschaltetem Standort, Änderungen am Filter der Strecke (`Track.kt`) und am `RecordingService`.
- Backend, `docs/api.md` und Migrationen bleiben unverändert. Keine neue Bibliothek, keine neue Berechtigung. Die App bleibt bei Kotlin 2.2.10, androidx.core 1.19.0, minSdk 26, targetSdk 36, compileSdk 37.1.
- In Code, den JVM-Tests laden, kein `Build.VERSION.SDK_INT` (im Test 0): `batterySaverLimitsLocation` bekommt die Version als Parameter `sdkInt`.
- Logging nur in Klassen ohne JVM-Test, dieser Plan loggt nichts Neues.
- Testnamen deutsch in Backticks, Code englisch, UI-Texte deutsch, wenig Kommentare: eine Begründung an genau einer Stelle.
- Testzahlen: App heute 210, nach Task 1 213, nach Task 2 217, danach unverändert. Das Backend (161 Tests) ändert sich nicht und läuft in diesem Plan nicht.
- Doku: Der Hauptentwurf beschreibt den aktuellen Stand ohne Status und Historie. Die Projektdoku folgt `docs/projektdoku/vorgaben.md`. Folien nur aus Konzept und Doku, Platzhalter in eckigen Klammern. Nichts behauptet, der Prüfpunkt von Hand oder Abschnitt 9 der Testcheckliste mit beiden Handys sei bestanden, ein Kreis „○“ bleibt ein Kreis. Ergebnisse mit Stichtag bleiben unverändert.
- Messdaten mit echten Orten kommen nie ins Repo.

## Entscheidungen

Die Entscheidungen des Users stehen im Entwurf. Festlegungen dieses Plans:

1. `batterySaverLimitsLocation(powerSaveMode: Boolean, locationPowerSaveMode: Int, sdkInt: Int): Boolean` steht in `Recorder.kt` direkt nach `recordingPermissions`. Den Parameter `sdkInt` begründet schon der Kommentar über `recordingPermissions`, die neue Funktion bekommt nur den Kommentar, warum `LOCATION_MODE_FOREGROUND_ONLY` nicht zählt.
2. `AndroidRecorder` übergibt unter API 28 `PowerManager.LOCATION_MODE_NO_CHANGE`, die Funktion wertet den Modus dort nicht aus. Lint meldet dafür eine `InlinedApi`-Warnung wie schon für die vier Konstanten in `serviceTypes` und `recordingPermissions`, sie bleibt (Entscheidung 5 der Nachbesserung M9). Die Konstanten in `batterySaverLimitsLocation` stehen nur als Vergleichswerte im `when`, dafür meldet Lint nichts.
3. `recordingHints` berechnet `recordingParts` einmal und nutzt es für den Energiesparmodus und die Benachrichtigungen.
4. Der Empfänger steht direkt in `TimerScreen`, ohne eigene Composable, mit den Schlüsseln `context` und `viewModel`. Sein Kommentar begründet, warum `ON_RESUME` allein nicht reicht.
5. Neue Tests: drei in `RecorderTest`, drei in `RecordingFormatTest`, einer in `TimerViewModelTest`. `AndroidRecorder` und `TimerScreen` laufen in keinem JVM-Test, für sie gibt es Build, Lint und den neuen Prüfpunkt von Hand.
6. Die Doku folgt in zwei Aufgaben: Task 4 für Hauptentwurf, README, Testcheckliste und Übergabe, Task 5 für Projektdoku, Konzept und Folien samt Neubau der PPTX.
7. Die Auslieferung (Messdatei auf dem A34 löschen, neue App auf beide Handys, Prüfpunkt von Hand, Abschnitt 9 der Testcheckliste) ist keine Aufgabe dieses Plans. Task 4 schreibt sie in die nächsten Schritte der Übergabe, Claude führt sie danach mit dem User aus.
8. Alle vier Grenzen aus Abschnitt 5 des Entwurfs stehen unter „Bewusste Grenzen“, im Hauptentwurf und im README. Die vierte (kein automatischer Test für Empfänger und `PowerManager`) steht deshalb nicht zusätzlich in Abschnitt 8 des Hauptentwurfs.
9. Der neue Prüfpunkt steht in Abschnitt 9 der Testcheckliste unter „Nur zum Testen“, direkt nach dem Prüfpunkt zu den übrigen Hinweisen: Er stellt den Energiesparmodus um, die Vorführung läuft ohne ihn. Auf dem Galaxy A34 muss der Hinweis erscheinen. Schränkt der Energiesparmodus des anderen Handys den Standort nicht ein, etwa weil er nur Apps im Hintergrund den Standort nimmt, fehlt der Hinweis dort zu Recht.
10. Neue Angaben stehen nicht unter einem alten Stichtag: Die Beschriftung von Tab. 1 der Projektdokumentation bekommt das Datum des Arbeitstags, die von Tab. 9 bezieht den Stand 02.12.2026 nur noch auf die automatisierten Tests. Die Übergabe und das Konzept bekommen im Kopf das Datum des Arbeitstags, die Zeile „Zahlen“ des Konzepts nennt es für Pläne, Aufgaben und Prüfpunkte. Ergebnisse mit Stichtag (159 und 205 Tests am 02.12.2026, 231 Tests bis 04.11.) bleiben.
11. Projektdokumentation, Konzept und Folie 8 zählen danach 13 Pläne mit 89 Aufgaben (bisher 12 mit 84, der Folienplan zählt nicht mit). Testgetrieben sind 69 davon (bisher 67, dazu Task 1 und 2 dieses Plans). Testcheckliste, Tab. 9, Konzept und die Folien 12 und R8 nennen 69 Prüfpunkte.
12. Der Kreis „○“ bei „Strecke und Schritte“ auf Folie 7 bleibt. Er steht jetzt für die bleibende Grenze im Energiesparmodus und hängt nicht vom Test mit zwei Handys ab. „[Datum]“ und „[Ergebnis des Tests]“ auf den Folien 12, 13 und R8 bleiben, bis dieser Test gelaufen ist (Punkt 1 unter „Vor der Präsentation zu klären“ im Konzept).

API-Prüfung gegen minSdk 26 (`api-versions.xml` der Plattform 37.1, Quellen von lifecycle-runtime-compose 2.11.0):

| API | verfügbar ab | Stelle |
|---|---|---|
| `PowerManager.isPowerSaveMode()` | API 21 | `AndroidRecorder` |
| `PowerManager.getLocationPowerSaveMode()` | API 28, nur hinter `Build.VERSION.SDK_INT >= Build.VERSION_CODES.P` | `AndroidRecorder` |
| `PowerManager.LOCATION_MODE_NO_CHANGE`, `…_GPS_DISABLED_WHEN_SCREEN_OFF`, `…_ALL_DISABLED_WHEN_SCREEN_OFF`, `…_FOREGROUND_ONLY` | API 28, Konstanten (beim Übersetzen eingesetzt) | `Recorder.kt`, `AndroidRecorder`, `RecorderTest` |
| `PowerManager.LOCATION_MODE_THROTTLE_REQUESTS_WHEN_SCREEN_OFF` | API 29, Konstante | `Recorder.kt`, `RecorderTest` |
| `PowerManager.ACTION_POWER_SAVE_MODE_CHANGED` | API 21 | `TimerScreen` |
| `ContextCompat.registerReceiver(Context, BroadcastReceiver?, IntentFilter, Int)`, `ContextCompat.RECEIVER_NOT_EXPORTED` | androidx.core 1.9.0 | `TimerScreen` |
| `LifecycleStartEffect(key1, key2) { …; onStopOrDispose { … } }` | lifecycle-runtime-compose 2.7.0, im Projekt 2.11.0; ohne Schlüssel bricht es mit Fehler ab | `TimerScreen` |

## Ausführungshinweise

- Vor Gradle: `$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'`. App-Befehle im Wurzelordner.
- **Für Claude:** Gradle nur im Terminal-Panel (`run_in_terminal`), in einem eigenen Tab, nie zwei Läufe gleichzeitig. Jeder Lauf ist eine einzige ASCII-Zeile ohne Pipes und ohne eigene Variablen: `$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'; Set-Location 'C:\Users\nils.appel\StudioProjects\My_Application'; <Befehl>`.
- Eine Testklasse: `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest --tests 'de.touchgrass.recording.RecorderTest'`, alle App-Tests: `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest`, Build und Lint: `.\gradlew.bat --no-daemon -q assembleDebug :app:lintDebug`.
- Mit `-q` heißt keine Ausgabe Erfolg. Die Zahlen stehen in `app\build\test-results\testDebugUnitTest\TEST-<Klasse>.xml` (Attribute `tests`, `failures`, `errors`), gezählt werden nur Berichte, die der Lauf neu geschrieben hat.
- Lint gibt auch ohne Fehler die Zeile `Wrote HTML report to file:///…/app/build/reports/lint-results-debug.html` aus. Entscheidend ist die letzte Zeile von `app\build\reports\lint-results-debug.txt`: heute `0 errors, 31 warnings`, nach Task 3 `0 errors, 32 warnings`. Neu ist genau eine `InlinedApi`-Warnung in `AndroidRecorder.kt` zu `android.os.PowerManager#LOCATION_MODE_NO_CHANGE`. In beiden Zahlen stecken 16 Warnungen zu neueren Versionen in `gradle\libs.versions.toml` (`GradleDependency`, `NewerVersionAvailable`, `AndroidGradlePluginVersion`). Wie viele es sind, hängt davon ab, welche Versionen Lint gerade im Netz findet: Weicht nur ihre Zahl ab, ist das kein Fehler, die Versionen bleiben. Ein älterer Bericht unter `app\build\reports` taugt nicht als Vergleich, der vom 02.12.2026 hat 30 Warnungen, ihm fehlt noch `AppBundleLocaleChanges` in `MainActivity.kt` aus `b202590`.
- „Rot“ heißt bei neuem Code „kompiliert nicht“, weil der Test eine Funktion oder Konstante nutzt, die es noch nicht gibt. Das zählt als roter Schritt.
- Git läuft in der Shell, nicht im Terminal-Panel. `git add` nennt jede Datei einzeln. Nach jedem Commit zeigt `git status --short` höchstens noch ` M .idea/deploymentTargetSelector.xml`.
- Prüfungen von Hand führt bei der Umsetzung niemand aus. Den Empfänger und die Abfrage des `PowerManager` prüft der neue Prüfpunkt in Abschnitt 9 der Testcheckliste nach der Auslieferung.
- Reihenfolge: Task 1 bis 5 nacheinander, jede auf dem Stand nach der vorigen. Task 2 braucht das Feld aus Task 1, Task 3 die Funktion aus Task 1, Task 4 und 5 den fertigen Code.
- Ersetzungen: Jeder alte Text dieses Plans kommt nach LF-Normalisierung genau einmal in seiner Datei vor, auch auf dem Stand nach den vorigen Aufgaben. Das Edit-Werkzeug behält die Zeilenenden der Datei bei.
- Projekttagebuch: Der Punkt einer Aufgabe kommt als letzte Zeile ans Ende des Abschnitts des Arbeitstags (`## TT.MM.JJJJ – …`). Der Commit dieses Plans legt `## 14.12.2026 – Hinweis zum Energiesparmodus` als letzten Abschnitt an. Gibt es für den Arbeitstag noch keinen Abschnitt, zuerst am Dateiende nach einer Leerzeile `## [Datum des Arbeitstags] – Hinweis zum Energiesparmodus` anlegen (Datum als TT.MM.JJJJ). Die Datei hat CRLF.
- Dieser Plan liegt vor Task 1 in einem eigenen Commit „Plan für den Hinweis zum Energiesparmodus“, derselbe Commit setzt einen Punkt ins Projekttagebuch.
- **Für Claude, Fortschritt mit subagent-driven-development:** Im Ledger `.superpowers/sdd/progress.md` vor Task 1 die Zeile `# Fortschritt Hinweis Energiesparmodus (Plan docs/superpowers/plans/2026-12-09-m9-hinweis-energiesparmodus.md, Start <HEAD>)` anhängen und jede Aufgabe als `HE Task N: complete (commits …, review clean)` eintragen.
- Stand beim Schreiben: Der Code von Task 1 bis 3 lief am 14.12.2026 in einer Arbeitskopie auf dem Stand `b0bae98`, die vor dem Commit dieses Plans wieder entfernt wurde. Die roten Schritte von Task 1 und 2 scheiterten mit den genannten Meldungen, mit allen drei Aufgaben liefen 217 App-Tests ohne Fehler (`RecorderTest` 6, `RecordingFormatTest` 5, `TimerViewModelTest` 12), `assembleDebug` lief durch und Lint meldete `0 errors, 32 warnings`. Danach liefen dort die Ersetzungen von Task 4 und 5 mit dem Datum 14.12.2026: Jeder alte Text kam genau einmal vor, die Prüfungen aus Task 4 Step 5 und Task 5 Step 4 ergaben das Erwartete, `bauen.ps1` baute 23 Folien und `pruefen.ps1 -MitDeck` meldete „Alles in Ordnung.“. Von den Quellenangaben der Folien verschieben sich nur `docs/uebergabe.md:82-83` und `TimerScreen.kt:86-98`, beide führt Task 5 nach.

---

### Task 1: App – Bedingung für den Energiesparmodus

**Files:**
- Modify: `app/src/main/java/de/touchgrass/recording/Recorder.kt` (Import, `RecordingAccess`, neue Funktion am Dateiende)
- Test: `app/src/test/java/de/touchgrass/recording/RecorderTest.kt` (Importe, drei Tests am Ende)
- Modify: `docs/projektdoku/projekttagebuch.md`

**Interfaces:**
- Consumes: nichts Neues.
- Produces: `RecordingAccess.batterySaver: Boolean = false` als letztes Feld, `fun batterySaverLimitsLocation(powerSaveMode: Boolean, locationPowerSaveMode: Int, sdkInt: Int): Boolean` im Paket `de.touchgrass.recording`.

- [ ] **Step 1: Tests schreiben**

In `app/src/test/java/de/touchgrass/recording/RecorderTest.kt` ersetzen:

```kotlin
package de.touchgrass.recording

import de.touchgrass.data.Track
```

durch:

```kotlin
package de.touchgrass.recording

import android.os.PowerManager.LOCATION_MODE_ALL_DISABLED_WHEN_SCREEN_OFF
import android.os.PowerManager.LOCATION_MODE_FOREGROUND_ONLY
import android.os.PowerManager.LOCATION_MODE_GPS_DISABLED_WHEN_SCREEN_OFF
import android.os.PowerManager.LOCATION_MODE_NO_CHANGE
import android.os.PowerManager.LOCATION_MODE_THROTTLE_REQUESTS_WHEN_SCREEN_OFF
import de.touchgrass.data.Track
```

In `app/src/test/java/de/touchgrass/recording/RecorderTest.kt` ersetzen:

```kotlin
        assertEquals(emptyList<String>(), recordingPermissions(null, stepCounter = true, sdkInt = 33))
    }
}
```

durch:

```kotlin
        assertEquals(emptyList<String>(), recordingPermissions(null, stepCounter = true, sdkInt = 33))
    }

    @Test
    fun `Energiesparmodus schränkt den Standort ein, wenn er ihn bei ausgeschaltetem Bildschirm abschaltet oder drosselt`() {
        assertTrue(batterySaverLimitsLocation(powerSaveMode = true, locationPowerSaveMode = LOCATION_MODE_GPS_DISABLED_WHEN_SCREEN_OFF, sdkInt = 35))
        assertTrue(batterySaverLimitsLocation(powerSaveMode = true, locationPowerSaveMode = LOCATION_MODE_ALL_DISABLED_WHEN_SCREEN_OFF, sdkInt = 35))
        assertTrue(batterySaverLimitsLocation(powerSaveMode = true, locationPowerSaveMode = LOCATION_MODE_THROTTLE_REQUESTS_WHEN_SCREEN_OFF, sdkInt = 35))
    }

    @Test
    fun `ohne Energiesparmodus, ohne Einschränkung oder mit Sperre nur im Hintergrund zählt er nicht`() {
        assertFalse(batterySaverLimitsLocation(powerSaveMode = false, locationPowerSaveMode = LOCATION_MODE_GPS_DISABLED_WHEN_SCREEN_OFF, sdkInt = 35))
        assertFalse(batterySaverLimitsLocation(powerSaveMode = true, locationPowerSaveMode = LOCATION_MODE_NO_CHANGE, sdkInt = 35))
        assertFalse(batterySaverLimitsLocation(powerSaveMode = true, locationPowerSaveMode = LOCATION_MODE_FOREGROUND_ONLY, sdkInt = 35))
        assertFalse(batterySaverLimitsLocation(powerSaveMode = true, locationPowerSaveMode = LOCATION_MODE_NO_CHANGE, sdkInt = 28))
    }

    @Test
    fun `auf Android 8 zählt jeder Energiesparmodus`() {
        assertTrue(batterySaverLimitsLocation(powerSaveMode = true, locationPowerSaveMode = LOCATION_MODE_NO_CHANGE, sdkInt = 27))
        assertTrue(batterySaverLimitsLocation(powerSaveMode = true, locationPowerSaveMode = LOCATION_MODE_FOREGROUND_ONLY, sdkInt = 26))
        assertFalse(batterySaverLimitsLocation(powerSaveMode = false, locationPowerSaveMode = LOCATION_MODE_NO_CHANGE, sdkInt = 27))
    }
}
```

- [ ] **Step 2: Rot**

Run: `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest --tests 'de.touchgrass.recording.RecorderTest'`
Expected: `BUILD FAILED`, der Compiler meldet in `RecorderTest.kt` `Unresolved reference 'batterySaverLimitsLocation'`.

- [ ] **Step 3: Umsetzen**

In `app/src/main/java/de/touchgrass/recording/Recorder.kt` ersetzen:

```kotlin
import android.os.Build
import de.touchgrass.data.TimerState
```

durch:

```kotlin
import android.os.Build
import android.os.PowerManager
import de.touchgrass.data.TimerState
```

In `app/src/main/java/de/touchgrass/recording/Recorder.kt` ersetzen:

```kotlin
    val stepCounter: Boolean = false,
)
```

durch:

```kotlin
    val stepCounter: Boolean = false,
    val batterySaver: Boolean = false,
)
```

In `app/src/main/java/de/touchgrass/recording/Recorder.kt` ersetzen:

```kotlin
        if ((sport.tracksRoute || steps) && sdkInt >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
    }
}
```

durch:

```kotlin
        if ((sport.tracksRoute || steps) && sdkInt >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
    }
}

fun batterySaverLimitsLocation(powerSaveMode: Boolean, locationPowerSaveMode: Int, sdkInt: Int): Boolean {
    if (!powerSaveMode) return false
    if (sdkInt < Build.VERSION_CODES.P) return true
    // LOCATION_MODE_FOREGROUND_ONLY zählt nicht: Die Aufzeichnung läuft als Vordergrunddienst und behält damit den Standort.
    return when (locationPowerSaveMode) {
        PowerManager.LOCATION_MODE_GPS_DISABLED_WHEN_SCREEN_OFF,
        PowerManager.LOCATION_MODE_ALL_DISABLED_WHEN_SCREEN_OFF,
        PowerManager.LOCATION_MODE_THROTTLE_REQUESTS_WHEN_SCREEN_OFF -> true
        else -> false
    }
}
```

- [ ] **Step 4: Grün**

Run: `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest --tests 'de.touchgrass.recording.RecorderTest'`
Expected: keine Ausgabe, `TEST-de.touchgrass.recording.RecorderTest.xml` mit `tests="6"`, `failures="0"`, `errors="0"`.

Run: `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest`
Expected: keine Ausgabe, zusammen 213 Tests ohne Fehler.

- [ ] **Step 5: Projekttagebuch und Commit**

Punkt im Projekttagebuch:

```markdown
- **Hinweis zum Energiesparmodus – Bedingung:** `RecordingAccess` hat das Feld `batterySaver`. Die neue Funktion `batterySaverLimitsLocation` in `Recorder.kt` entscheidet, ob der Energiesparmodus den Standort einschränkt: wenn er ihn bei ausgeschaltetem Bildschirm abschaltet oder drosselt, auf Android 8 bei jedem Energiesparmodus. Nimmt der Energiesparmodus nur Apps im Hintergrund den Standort, zählt das nicht, denn die Aufzeichnung läuft als Vordergrunddienst. Drei Tests in `RecorderTest` prüfen das, die App hat jetzt 213 Tests.
```

Nachricht in `.superpowers/sdd/commit-he-1.txt`:

```text
App: Bedingung für den Hinweis zum Energiesparmodus

RecordingAccess bekommt das Feld batterySaver. batterySaverLimitsLocation
entscheidet, ob der Energiesparmodus den Standort einschränkt: wenn er ihn
bei ausgeschaltetem Bildschirm abschaltet oder drosselt, auf Android 8 bei
jedem Energiesparmodus.

Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>
```

```bash
git add app/src/main/java/de/touchgrass/recording/Recorder.kt
git add app/src/test/java/de/touchgrass/recording/RecorderTest.kt
git add docs/projektdoku/projekttagebuch.md
git commit -q -F .superpowers/sdd/commit-he-1.txt
git status --short
```

---

### Task 2: App – Hinweis im Timer

**Files:**
- Modify: `app/src/main/java/de/touchgrass/ui/record/RecordingFormat.kt` (Konstante nach `NO_FINE_LOCATION`, `recordingHints`)
- Test: `app/src/test/java/de/touchgrass/ui/record/RecordingFormatTest.kt` (drei Tests am Ende)
- Test: `app/src/test/java/de/touchgrass/ui/record/TimerViewModelTest.kt` (ein Test vor „Pause beendet den Dienst …“)
- Modify: `docs/projektdoku/projekttagebuch.md`

**Interfaces:**
- Consumes: `RecordingAccess.batterySaver` aus Task 1, `recordingParts(track, access).route`.
- Produces: `const val BATTERY_SAVER = "Im Energiesparmodus wird die Strecke ungenau, solange der Bildschirm aus ist."` im Paket `de.touchgrass.ui.record`, `recordingHints` mit dem neuen Hinweis an zweiter Stelle der Prüfungen.

- [ ] **Step 1: Tests schreiben**

In `app/src/test/java/de/touchgrass/ui/record/RecordingFormatTest.kt` ersetzen:

```kotlin
        assertEquals(listOf(NO_FINE_LOCATION), recordingHints(cycling, RecordingAccess()))
    }
}
```

durch:

```kotlin
        assertEquals(listOf(NO_FINE_LOCATION), recordingHints(cycling, RecordingAccess()))
    }

    @Test
    fun `Energiesparmodus erscheint als Hinweis, wenn eine Strecke aufgezeichnet wird`() {
        val running = Track("🏃 Joggen", tracksRoute = true, countsSteps = true)
        val cycling = Track("🚴 Radfahren", tracksRoute = true, countsSteps = false)
        val all = RecordingAccess(fineLocation = true, activityRecognition = true, notifications = true, stepCounter = true)

        assertEquals(
            listOf("Im Energiesparmodus wird die Strecke ungenau, solange der Bildschirm aus ist."),
            recordingHints(cycling, all.copy(batterySaver = true)),
        )
        assertEquals(listOf(BATTERY_SAVER), recordingHints(running, all.copy(batterySaver = true)))
        assertEquals(emptyList<String>(), recordingHints(cycling, all))
    }

    @Test
    fun `ohne Strecke kein Hinweis zum Energiesparmodus`() {
        val stepsOnly = Track("👣 Nur Schritte", tracksRoute = false, countsSteps = true)
        val cycling = Track("🚴 Radfahren", tracksRoute = true, countsSteps = false)
        val all = RecordingAccess(fineLocation = true, activityRecognition = true, notifications = true, stepCounter = true, batterySaver = true)

        assertEquals(emptyList<String>(), recordingHints(stepsOnly, all))
        assertEquals(listOf(NO_FINE_LOCATION), recordingHints(cycling, all.copy(fineLocation = false)))
    }

    @Test
    fun `Hinweis zum Energiesparmodus steht vor denen zu Schritten und Benachrichtigungen`() {
        val running = Track("🏃 Joggen", tracksRoute = true, countsSteps = true)
        val all = RecordingAccess(fineLocation = true, activityRecognition = true, notifications = true, stepCounter = true, batterySaver = true)

        assertEquals(
            listOf(BATTERY_SAVER, NO_STEP_COUNTER, NO_NOTIFICATIONS),
            recordingHints(running, all.copy(stepCounter = false, notifications = false)),
        )
        assertEquals(
            listOf(BATTERY_SAVER, NO_ACTIVITY_RECOGNITION, NO_NOTIFICATIONS),
            recordingHints(running, all.copy(activityRecognition = false, notifications = false)),
        )
    }
}
```

In `app/src/test/java/de/touchgrass/ui/record/TimerViewModelTest.kt` ersetzen:

```kotlin
    @Test
    fun `Pause beendet den Dienst und vergisst den Zählerstand, Weiter hebt die Pause auf und startet ihn neu`() {
```

durch:

```kotlin
    @Test
    fun `Energiesparmodus erscheint als Hinweis und verschwindet, wenn das Neuprüfen ihn nicht mehr findet`() {
        recorder.granted = recorder.granted.copy(batterySaver = true)
        val viewModel = TimerViewModel(recordingApi, FakeTimerStore(), tracks, recorder, clock)

        viewModel.onSportChange("RUNNING")
        viewModel.start()
        assertEquals(listOf(BATTERY_SAVER), viewModel.state.value.hints)

        recorder.granted = recorder.granted.copy(batterySaver = false)
        viewModel.refreshAccess()
        assertEquals(emptyList<String>(), viewModel.state.value.hints)

        recorder.granted = recorder.granted.copy(batterySaver = true)
        viewModel.refreshAccess()
        assertEquals(listOf(BATTERY_SAVER), viewModel.state.value.hints)
    }

    @Test
    fun `Pause beendet den Dienst und vergisst den Zählerstand, Weiter hebt die Pause auf und startet ihn neu`() {
```

- [ ] **Step 2: Rot**

Run: `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest --tests 'de.touchgrass.ui.record.RecordingFormatTest' --tests 'de.touchgrass.ui.record.TimerViewModelTest'`
Expected: `BUILD FAILED`, der Compiler meldet in beiden Testdateien `Unresolved reference 'BATTERY_SAVER'`, bei `listOf(BATTERY_SAVER)` als Folgefehler auch `Cannot infer type for this parameter. Specify it explicitly.` und `Not enough information to infer type argument for 'T'`.

- [ ] **Step 3: Umsetzen**

In `app/src/main/java/de/touchgrass/ui/record/RecordingFormat.kt` ersetzen:

```kotlin
const val NO_FINE_LOCATION = "Ohne genauen Standort keine Strecke."
```

durch:

```kotlin
const val NO_FINE_LOCATION = "Ohne genauen Standort keine Strecke."
const val BATTERY_SAVER = "Im Energiesparmodus wird die Strecke ungenau, solange der Bildschirm aus ist."
```

In `app/src/main/java/de/touchgrass/ui/record/RecordingFormat.kt` ersetzen:

```kotlin
fun recordingHints(track: Track, access: RecordingAccess): List<String> = buildList {
    if (track.tracksRoute && !access.fineLocation) add(NO_FINE_LOCATION)
    if (track.countsSteps && !access.stepCounter) add(NO_STEP_COUNTER)
    if (track.countsSteps && access.stepCounter && !access.activityRecognition) add(NO_ACTIVITY_RECOGNITION)
    if (recordingParts(track, access).any && !access.notifications) add(NO_NOTIFICATIONS)
}
```

durch:

```kotlin
fun recordingHints(track: Track, access: RecordingAccess): List<String> {
    val parts = recordingParts(track, access)
    return buildList {
        if (track.tracksRoute && !access.fineLocation) add(NO_FINE_LOCATION)
        if (parts.route && access.batterySaver) add(BATTERY_SAVER)
        if (track.countsSteps && !access.stepCounter) add(NO_STEP_COUNTER)
        if (track.countsSteps && access.stepCounter && !access.activityRecognition) add(NO_ACTIVITY_RECOGNITION)
        if (parts.any && !access.notifications) add(NO_NOTIFICATIONS)
    }
}
```

- [ ] **Step 4: Grün**

Run: `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest --tests 'de.touchgrass.ui.record.RecordingFormatTest' --tests 'de.touchgrass.ui.record.TimerViewModelTest'`
Expected: keine Ausgabe, `RecordingFormatTest` mit `tests="5"`, `TimerViewModelTest` mit `tests="12"`, beide ohne Fehler.

Run: `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest`
Expected: keine Ausgabe, zusammen 217 Tests ohne Fehler.

- [ ] **Step 5: Projekttagebuch und Commit**

Punkt im Projekttagebuch:

```markdown
- **Hinweis zum Energiesparmodus – Anzeige:** Wird eine Strecke aufgezeichnet und schränkt der Energiesparmodus den Standort ein, zeigt der Timer unter km und Schritten „Im Energiesparmodus wird die Strecke ungenau, solange der Bildschirm aus ist.“ Der Hinweis steht vor denen zu Schritten und Benachrichtigungen, ohne genauen Standort bleibt es beim Hinweis dazu. Drei Tests in `RecordingFormatTest` und einer in `TimerViewModelTest` prüfen das, die App hat jetzt 217 Tests.
```

Nachricht in `.superpowers/sdd/commit-he-2.txt`:

```text
App: Hinweis zum Energiesparmodus im Timer

recordingHints zeigt BATTERY_SAVER, wenn eine Strecke aufgezeichnet wird
und der Energiesparmodus den Standort einschränkt, vor den Hinweisen zu
Schritten und Benachrichtigungen.

Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>
```

```bash
git add app/src/main/java/de/touchgrass/ui/record/RecordingFormat.kt
git add app/src/test/java/de/touchgrass/ui/record/RecordingFormatTest.kt
git add app/src/test/java/de/touchgrass/ui/record/TimerViewModelTest.kt
git add docs/projektdoku/projekttagebuch.md
git commit -q -F .superpowers/sdd/commit-he-2.txt
git status --short
```

---

### Task 3: App – Energiesparmodus abfragen und Umstellungen sofort zeigen

**Files:**
- Modify: `app/src/main/java/de/touchgrass/recording/AndroidRecorder.kt` (Import, `access()`, neue private Funktion)
- Modify: `app/src/main/java/de/touchgrass/ui/record/TimerScreen.kt` (Importe, Empfänger nach `LifecycleEventEffect`)
- Modify: `docs/projektdoku/projekttagebuch.md`

**Interfaces:**
- Consumes: `batterySaverLimitsLocation` und `RecordingAccess.batterySaver` aus Task 1, `TimerViewModel.refreshAccess()`.
- Produces: nichts für spätere Aufgaben.

Beide Dateien laufen in keinem JVM-Test, deshalb gibt es keinen roten Schritt. Geprüft wird mit allen Tests, Build und Lint.

- [ ] **Step 1: Abfrage in `AndroidRecorder`**

In `app/src/main/java/de/touchgrass/recording/AndroidRecorder.kt` ersetzen:

```kotlin
import android.os.Build
import android.util.Log
```

durch:

```kotlin
import android.os.Build
import android.os.PowerManager
import android.util.Log
```

In `app/src/main/java/de/touchgrass/recording/AndroidRecorder.kt` ersetzen:

```kotlin
        stepCounter = context.getSystemService(SensorManager::class.java)?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null,
    )
```

durch:

```kotlin
        stepCounter = context.getSystemService(SensorManager::class.java)?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null,
        batterySaver = batterySaver(),
    )
```

In `app/src/main/java/de/touchgrass/recording/AndroidRecorder.kt` ersetzen:

```kotlin
    private fun granted(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}
```

durch:

```kotlin
    private fun granted(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    private fun batterySaver(): Boolean {
        val power = context.getSystemService(PowerManager::class.java) ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) power.locationPowerSaveMode else PowerManager.LOCATION_MODE_NO_CHANGE
        return batterySaverLimitsLocation(power.isPowerSaveMode, mode, Build.VERSION.SDK_INT)
    }
}
```

- [ ] **Step 2: Empfänger in `TimerScreen`**

In `app/src/main/java/de/touchgrass/ui/record/TimerScreen.kt` ersetzen:

```kotlin
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
```

durch:

```kotlin
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.PowerManager
import androidx.activity.compose.rememberLauncherForActivityResult
```

In `app/src/main/java/de/touchgrass/ui/record/TimerScreen.kt` ersetzen:

```kotlin
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
```

durch:

```kotlin
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LifecycleStartEffect
```

In `app/src/main/java/de/touchgrass/ui/record/TimerScreen.kt` ersetzen:

```kotlin
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshAccess() }
```

durch:

```kotlin
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshAccess() }
    val context = LocalContext.current
    // Den Energiesparmodus stellt man meist über die Schnellleiste um, dabei kommt kein ON_RESUME.
    LifecycleStartEffect(context, viewModel) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(receiverContext: Context, intent: Intent) = viewModel.refreshAccess()
        }
        ContextCompat.registerReceiver(context, receiver, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED)
        onStopOrDispose { context.unregisterReceiver(receiver) }
    }
```

- [ ] **Step 3: Tests, Build und Lint**

Run: `.\gradlew.bat --no-daemon -q :app:testDebugUnitTest`
Expected: keine Ausgabe, weiter 217 Tests ohne Fehler.

Run: `.\gradlew.bat --no-daemon -q assembleDebug :app:lintDebug`
Expected: nur die Zeile `Wrote HTML report to …`, letzte Zeile von `app\build\reports\lint-results-debug.txt`: `0 errors, 32 warnings`. Die eine neue Warnung ist `InlinedApi` in `AndroidRecorder.kt` zu `android.os.PowerManager#LOCATION_MODE_NO_CHANGE`, sie bleibt ohne `@SuppressLint` wie die vier `InlinedApi`-Warnungen in `serviceTypes` und `recordingPermissions`. Weicht die Zahl nur bei `NewerVersionAvailable`, `GradleDependency` oder `AndroidGradlePluginVersion` ab, liegt das an neuen Versionen im Netz und ist kein Fehler dieser Aufgabe, die Versionen bleiben. Jede andere neue Warnung ist ein Fehler dieser Aufgabe.

- [ ] **Step 4: Projekttagebuch und Commit**

Punkt im Projekttagebuch:

```markdown
- **Hinweis zum Energiesparmodus – Abfrage und Empfänger:** `AndroidRecorder.access()` liest den Energiesparmodus aus dem `PowerManager`, ab Android 9 auch, wie er den Standort einschränkt. Solange der Timer zu sehen ist, meldet `TimerScreen` einen Empfänger für Umstellungen des Energiesparmodus an, der die Hinweise sofort neu prüft, auch wenn man ihn über die Schnellleiste umstellt. Es ist der erste Empfänger der App. Build und Lint laufen ohne Fehler, Lint meldet eine neue `InlinedApi`-Warnung zu `LOCATION_MODE_NO_CHANGE`, das vor Android 9 nur als Platzhalter dient.
```

Nachricht in `.superpowers/sdd/commit-he-3.txt`:

```text
App: Energiesparmodus abfragen und Umstellungen sofort zeigen

AndroidRecorder liest den Energiesparmodus aus dem PowerManager. TimerScreen
meldet in einem LifecycleStartEffect einen Empfänger für
ACTION_POWER_SAVE_MODE_CHANGED an, der refreshAccess() aufruft.

Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>
```

```bash
git add app/src/main/java/de/touchgrass/recording/AndroidRecorder.kt
git add app/src/main/java/de/touchgrass/ui/record/TimerScreen.kt
git add docs/projektdoku/projekttagebuch.md
git commit -q -F .superpowers/sdd/commit-he-3.txt
git status --short
```

---

### Task 4: Doku – Hauptentwurf, README, Testcheckliste und Übergabe

**Files:**
- Modify: `docs/superpowers/specs/2026-10-20-touchgrass-design.md` (Erweiterungen, „Nicht geplant“, „Bewusste Grenzen“, Abschnitt 6 „Strecke und Schritte“, Abschnitt 8 Tests)
- Modify: `README.md` („Bewusste Grenzen“)
- Modify: `docs/testcheckliste.md` (Vorbereitung, Abschnitt 9)
- Modify: `docs/uebergabe.md` (Kopf, „Stand in Kürze“, „Erledigt“, „Entscheidungen und Begründungen“, „Offene Punkte“, „Nächste Schritte“, „Relevante Dateien“)
- Modify: `docs/projektdoku/projekttagebuch.md`

**Interfaces:**
- Consumes: Hinweistext, Bedingung und Empfänger aus Task 1 bis 3, 217 App-Tests.
- Produces: Die Testcheckliste hat 69 Prüfpunkte. In der Übergabe stehen danach die Zeilen „Strecke und Schritte zeichnet ein Foreground Service …“ und „Standort über den `LocationManager` …“ in Z. 84–85 (vorher 82–83), Task 5 passt die Quelle auf den Folien an.

`<Datum>` ist in dieser Aufgabe das Datum des Arbeitstags im Format TT.MM.JJJJ, `<Zeitraum>` „09.12. bis TT.MM.“ mit dem Arbeitstag als Ende. Beides wird beim Einsetzen ersetzt.

- [ ] **Step 1: Hauptentwurf**

In `docs/superpowers/specs/2026-10-20-touchgrass-design.md` ersetzen:

```markdown
**Erweiterung Strecke und Schritte** (kein eigener Entwurf, Details in diesem Entwurf und im Plan `docs/superpowers/plans/2026-12-01-m9-strecke-schritte.md`)
```

durch:

```markdown
**Erweiterung Strecke und Schritte** (kein eigener Entwurf, Details in diesem Entwurf und im Plan `docs/superpowers/plans/2026-12-01-m9-strecke-schritte.md`; zum Hinweis auf den Energiesparmodus eigener Entwurf: `2026-12-09-hinweis-energiesparmodus-design.md`)
```

In `docs/superpowers/specs/2026-10-20-touchgrass-design.md` ersetzen:

```markdown
Google-Play-Dienste, Akku-Hinweise in der App.
```

durch:

```markdown
Google-Play-Dienste, weitere Akku-Hinweise in der App.
```

In `docs/superpowers/specs/2026-10-20-touchgrass-design.md` ersetzen:

```markdown
gezählte Schritte bleiben. Bei Samsung hilft
```

durch:

```markdown
gezählte Schritte bleiben. Auf Akku „Eingeschränkt“ weist die App nicht hin. Bei Samsung hilft
```

In `docs/superpowers/specs/2026-10-20-touchgrass-design.md` ersetzen:

```markdown
Unterschätzt Android die Ungenauigkeit, bleibt ein Punkt neben dem Weg trotzdem drin.
```

durch:

```markdown
Unterschätzt Android die Ungenauigkeit, bleibt ein Punkt neben dem Weg trotzdem drin. So kann die Strecke am Start einen kurzen falschen Strich haben: Bei einer Messung mit reinen GPS-Punkten zum Vergleich lagen die ersten drei Punkte, die der Filter behielt, 20 bis 29 m daneben, obwohl `FUSED_PROVIDER` sie mit höchstens 10 m Ungenauigkeit meldete. Ab etwa 30 Sekunden nach dem Start lagen die Punkte weniger als 2 m daneben.
- Langes Stehen erhöht die Distanz etwas, weil die Punkte um einige Meter wandern und jeder Sprung über 5 m zählt. Bei derselben Messung speicherte die App 306 m, laut der Geschwindigkeit, die das GPS meldete, waren es etwa 160 m.
```

In `docs/superpowers/specs/2026-10-20-touchgrass-design.md` ersetzen:

```markdown
- Ohne Schrittzähler-Sensor gibt es keine Schritte.
```

durch:

```markdown
- Den Empfänger für Umstellungen des Energiesparmodus und die Abfrage des `PowerManager` prüft kein automatischer Test, dafür gibt es einen Prüfpunkt in der Test-Checkliste.
- Ohne Schrittzähler-Sensor gibt es keine Schritte.
```

In `docs/superpowers/specs/2026-10-20-touchgrass-design.md` ersetzen:

```markdown
- **Hintergrunddienst:**
```

durch:

```markdown
- **Energiesparmodus:** Schränkt der Energiesparmodus von Android den Standort ein, zeigt der Timer bei einer Aufzeichnung mit Strecke (Sportart mit Strecke, genauer Standort erlaubt) den Hinweis „Im Energiesparmodus wird die Strecke ungenau, solange der Bildschirm aus ist.“ Den Standort schränkt der Energiesparmodus ein, wenn er an ist und `PowerManager.getLocationPowerSaveMode()` einen Modus liefert, der den Standort bei ausgeschaltetem Bildschirm abschaltet oder drosselt: `LOCATION_MODE_GPS_DISABLED_WHEN_SCREEN_OFF`, `LOCATION_MODE_ALL_DISABLED_WHEN_SCREEN_OFF` oder `LOCATION_MODE_THROTTLE_REQUESTS_WHEN_SCREEN_OFF`. `LOCATION_MODE_FOREGROUND_ONLY` zählt nicht: Er nimmt nur Apps im Hintergrund den Standort, die Aufzeichnung läuft aber als Foreground Service. Auf Android 8 gibt es die Abfrage nicht, dort zählt jeder Energiesparmodus. Der Hinweis steht wie die anderen während der Aufzeichnung und in der Pause unter km und Schritten, vor den Hinweisen zu Schritten und Benachrichtigungen. Ohne genauen Standort steht stattdessen „Ohne genauen Standort keine Strecke.“ Die App prüft den Energiesparmodus wie die Berechtigungen beim Öffnen des Timers, bei jeder Rückkehr in den Timer, beim Start und bei „▶ Weiter“, außerdem sofort bei jeder Umstellung, auch über die Schnellleiste. Dafür empfängt der Timer `PowerManager.ACTION_POWER_SAVE_MODE_CHANGED`, solange er zu sehen ist.
- **Hintergrunddienst:**
```

In `docs/superpowers/specs/2026-10-20-touchgrass-design.md` ersetzen:

```markdown
Schritte auch nach einem Neustart des Zählers, Live-Distanz)
```

durch:

```markdown
Schritte auch nach einem Neustart des Zählers, Live-Distanz, Bedingung für den Hinweis zum Energiesparmodus)
```

In `docs/superpowers/specs/2026-10-20-touchgrass-design.md` ersetzen:

```markdown
Tests der Formate für Kilometer und Schritte. Dienst
```

durch:

```markdown
Tests der Formate für Kilometer und Schritte und der Hinweise unter dem Timer. Dienst
```

- [ ] **Step 2: README**

In `README.md` ersetzen:

```markdown
nach einem Neustart des Handys zählt die App ab dem neuen Stand des Schrittzählers weiter. Bei Samsung hilft:
```

durch:

```markdown
nach einem Neustart des Handys zählt die App ab dem neuen Stand des Schrittzählers weiter. Auf Akku „Eingeschränkt“ weist TouchGrass nicht hin. Bei Samsung hilft:
```

In `README.md` ersetzen:

```markdown
- **Strecke so genau wie der Standort:**
```

durch:

```markdown
- **Energiesparmodus macht die Strecke ungenau:** Schaltet der Energiesparmodus von Android den Standort bei ausgeschaltetem Bildschirm ab oder drosselt ihn, fehlen in dieser Zeit genaue Punkte, und von der Strecke kann nur eine Gerade bleiben. Bei einer Aufzeichnung mit Strecke steht dann unter dem Timer „Im Energiesparmodus wird die Strecke ungenau, solange der Bildschirm aus ist.“ Der Hinweis erscheint und verschwindet sofort, wenn man den Energiesparmodus umstellt, auch über die Schnellleiste. Auf Android 8 zeigt TouchGrass ihn bei jedem Energiesparmodus. Für eine genaue Strecke den Energiesparmodus ausschalten. Den Empfänger für Umstellungen des Energiesparmodus und die Abfrage des `PowerManager` prüft kein automatischer Test, sondern ein Prüfpunkt in `docs/testcheckliste.md`.
- **Strecke so genau wie der Standort:**
```

In `README.md` ersetzen:

```markdown
Unterschätzt Android die Ungenauigkeit, bleibt ein Punkt neben dem Weg trotzdem drin.
```

durch:

```markdown
Unterschätzt Android die Ungenauigkeit, bleibt ein Punkt neben dem Weg trotzdem drin. So kann die Strecke am Start einen kurzen falschen Strich haben: Bei einer Messung mit reinen GPS-Punkten zum Vergleich lagen die ersten drei Punkte, die TouchGrass behielt, 20 bis 29 m daneben, obwohl Android sie mit höchstens 10 m Ungenauigkeit meldete. Ab etwa 30 Sekunden nach dem Start lagen die Punkte weniger als 2 m daneben.
- **Langes Stehen erhöht die Distanz:** Steht man lange still, wandern die Punkte um einige Meter, und jeder Sprung über 5 m zählt mit. Bei derselben Messung speicherte TouchGrass 306 m, laut der Geschwindigkeit, die das GPS meldete, waren es etwa 160 m.
```

- [ ] **Step 3: Testcheckliste**

In `docs/testcheckliste.md` ersetzen:

```markdown
einen draußen mit dem Timer aufgezeichneten Spaziergang
```

durch:

```markdown
einen draußen mit dem Timer und ohne Energiesparmodus aufgezeichneten Spaziergang
```

In `docs/testcheckliste.md` ersetzen:

```markdown
sein Standort ist eingeschaltet.
```

durch:

```markdown
sein Standort ist eingeschaltet. Der Energiesparmodus ist ausgeschaltet, sonst wird die Strecke ungenau, solange der Bildschirm aus ist.
```

In `docs/testcheckliste.md` ersetzen:

```markdown
danach die Benachrichtigungen wieder einschalten.
```

durch:

```markdown
danach die Benachrichtigungen wieder einschalten.
- [ ] Energiesparmodus einschalten. In TouchGrass „🚶 Gehen“, „▶ Start“ → unter „📍 0,00 km“ und „👟 0 Schritte“ steht „Im Energiesparmodus wird die Strecke ungenau, solange der Bildschirm aus ist.“ Den Energiesparmodus über die Schnellleiste ausschalten → der Hinweis verschwindet sofort. Wieder einschalten → er erscheint sofort. „⏹ Stopp“, „Verwerfen“ → „Verwerfen“, danach den Energiesparmodus wieder ausschalten. Auf dem Galaxy A34 muss der Hinweis erscheinen; schränkt der Energiesparmodus des anderen Handys den Standort nicht ein, fehlt er dort zu Recht.
```

- [ ] **Step 4: Übergabe**

In `docs/uebergabe.md` ersetzen:

```markdown
Stand: 09.12.2026. Diese Datei
```

durch:

```markdown
Stand: <Datum>. Diese Datei
```

In `docs/uebergabe.md` ersetzen:

```markdown
die Sportarten einmal pro Start.
```

durch:

```markdown
die Sportarten einmal pro Start.
- **Gebaut, noch nicht auf den Handys getestet:** als Nachtrag zu M9 ein Hinweis im Timer, wenn der Energiesparmodus den Standort einschränkt. Laut einer Messung am 09.12. auf dem A34 war der Energiesparmodus die Ursache der ungenauen Strecke.
```

In `docs/uebergabe.md` ersetzen:

```markdown
161 im Backend und 210 in der App
```

durch:

```markdown
161 im Backend und 217 in der App
```

In `docs/uebergabe.md` ersetzen:

```markdown
`plans/2026-12-01-m9-strecke-schritte.md`, `plans/2026-12-02-m9-nachbesserung.md` |
```

durch:

```markdown
`plans/2026-12-01-m9-strecke-schritte.md`, `plans/2026-12-02-m9-nachbesserung.md` |
| Hinweis zum Energiesparmodus | <Zeitraum> | Nachtrag zu M9 nach der Messung vom 09.12.: Schränkt der Energiesparmodus den Standort ein, zeigt der Timer bei einer Aufzeichnung mit Strecke „Im Energiesparmodus wird die Strecke ungenau, solange der Bildschirm aus ist.“ Beim Umschalten des Energiesparmodus erscheint und verschwindet der Hinweis sofort, solange der Timer zu sehen ist; Backend und API bleiben unverändert | `specs/2026-12-09-hinweis-energiesparmodus-design.md`, `plans/2026-12-09-m9-hinweis-energiesparmodus.md` |
```

In `docs/uebergabe.md` ersetzen:

```markdown
Entscheidung des Teams vom 02.12.2026. |
```

durch:

```markdown
Entscheidung des Teams vom 02.12.2026. |
| Schaltet der Energiesparmodus den Standort bei ausgeschaltetem Bildschirm ab oder drosselt ihn, zeigt der Timer bei einer Aufzeichnung mit Strecke einen Hinweis, unter Android 8 bei jedem Energiesparmodus. Der Filter der Strecke bleibt. | Laut der Messung vom 09.12. lag die ungenaue Strecke am Energiesparmodus: Mit ihm war das GPS bei ausgeschaltetem Bildschirm aus, ohne ihn folgte die Strecke mit dem bisherigen Filter dem Weg. Nimmt der Energiesparmodus nur Apps im Hintergrund den Standort, trifft das die Aufzeichnung nicht, sie läuft als Foreground Service. Unter Android 8 gibt es die Abfrage des Modus nicht. |
```

In `docs/uebergabe.md` ersetzen:

```markdown
Jetzt die neue App auf beide Handys bringen
```

durch:

```markdown
Jetzt auf dem A34 die Messdatei löschen (siehe „Nächste Schritte“), dann die neue App auf beide Handys bringen
```

In `docs/uebergabe.md` ersetzen:

```markdown
der Testcheckliste mit zwei Handys durchgehen.
```

durch:

```markdown
der Testcheckliste mit zwei Handys durchgehen, darin auch den neuen Prüfpunkt zum Energiesparmodus, denn den Empfänger für Umstellungen des Energiesparmodus und die Abfrage des `PowerManager` prüft kein automatischer Test.
```

In `docs/uebergabe.md` ersetzen:

```markdown
Beim vollständigen Test darauf achten, ob die Strecke jetzt näher am Weg liegt
```

durch:

```markdown
Als Ursache fand eine Messung am 09.12. auf dem A34 den Energiesparmodus: Er schaltete das GPS ab, solange der Bildschirm aus war, und die App bekam nur Punkte aus WLAN und Mobilfunk, im Median 30 m ungenau. Ohne Energiesparmodus folgte die Strecke dem Weg. Die Messdaten enthalten echte Orte und liegen nur lokal, nicht im Repo. Schränkt der Energiesparmodus den Standort ein, zeigt der Timer jetzt einen Hinweis, bei Akku „Eingeschränkt“ und bei ausgeschaltetem Standort weiterhin keinen. Zwei Ungenauigkeiten bleiben: Am Start kann die Strecke einen kurzen falschen Strich haben; beim Gang draußen ohne Energiesparmodus lagen die ersten drei Punkte, die der Filter behielt, 20 bis 29 m neben dem GPS, ab etwa 30 Sekunden nach dem Start waren es weniger als 2 m. Langes Stehen erhöht die Distanz etwas, weil die Punkte um einige Meter wandern und jeder Sprung über 5 m zählt; bei diesem Gang speicherte die App 306 m, laut dem Tempo des GPS waren es etwa 160 m. Beim vollständigen Test mit ausgeschaltetem Energiesparmodus darauf achten, ob die Strecke dem Weg folgt
```

In `docs/uebergabe.md` ersetzen:

```markdown
Samsung mit Akku „Eingeschränkt“ (Einstellungen → Apps → TouchGrass → Akku):
```

durch:

```markdown
Samsung mit Akku „Eingeschränkt“ (Einstellungen → Apps → TouchGrass → Akku), Energiesparmodus aus:
```

In `docs/uebergabe.md` ersetzen:

```markdown
Beide Handys mit der neuen App aktualisieren (das Backend mit M9 läuft seit dem Push vom 02.12.) und den Abschnitt „9. Strecke und Schritte“ der Testcheckliste sowie die Prüfungen von Hand unter „Offene Punkte“ durchgehen. Danach die Angaben zur Strecke in Doku Tab. 1 und 7.1 und auf den Folien 7 und 13 nachziehen.
```

durch:

```markdown
Auf dem A34 zuerst die Messdatei löschen, sie enthält echte Orte: mit dem A34 als einzigem Gerät am USB-Kabel in PowerShell `& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" shell run-as de.touchgrass rm files/track-diag.csv` ausführen. Dann beide Handys mit der neuen App aktualisieren, auf dem A34 ersetzt sie die Messversion (das Backend mit M9 läuft seit dem Push vom 02.12., für den Hinweis zum Energiesparmodus bleibt es unverändert). Danach den neuen Prüfpunkt zum Energiesparmodus, den übrigen Abschnitt „9. Strecke und Schritte“ der Testcheckliste mit beiden Handys sowie die Prüfungen von Hand unter „Offene Punkte“ durchgehen. Erst danach die Angaben zur Strecke in Doku Tab. 1 und 7.1 und auf den Folien 7 und 13 mit dem Ergebnis nachziehen.
```

In `docs/uebergabe.md` ersetzen:

```markdown
| `docs/superpowers/specs/2026-11-18-fotos-design.md` | Entwurf Fotos |
```

durch:

```markdown
| `docs/superpowers/specs/2026-11-18-fotos-design.md` | Entwurf Fotos |
| `docs/superpowers/specs/2026-12-09-hinweis-energiesparmodus-design.md` | Entwurf Hinweis zum Energiesparmodus, Nachtrag zu M9, mit dem Befund der Messung vom 09.12. |
```

In `docs/uebergabe.md` ersetzen:

```markdown
| `docs/superpowers/plans/2026-12-08-folien.md` | Plan für die Folien der Präsentation |
```

durch:

```markdown
| `docs/superpowers/plans/2026-12-08-folien.md` | Plan für die Folien der Präsentation |
| `docs/superpowers/plans/2026-12-09-m9-hinweis-energiesparmodus.md` | Plan Hinweis zum Energiesparmodus, Nachtrag zu M9 |
```

- [ ] **Step 5: Prüfen**

```bash
grep -c "Im Energiesparmodus wird die Strecke ungenau, solange der Bildschirm aus ist." docs/superpowers/specs/2026-10-20-touchgrass-design.md README.md docs/testcheckliste.md docs/uebergabe.md
grep -c "^- \[ \]" docs/testcheckliste.md
grep -n "<Datum>\|<Zeitraum>" docs/uebergabe.md
git diff --stat
```

Expected: der Hinweistext je Datei genau einmal (`:1`), `69` Prüfpunkte, keine Zeile mit `<Datum>` oder `<Zeitraum>`, Änderungen nur in den vier Dateien dieser Aufgabe (und `.idea/deploymentTargetSelector.xml`, die nicht dazugehört).

- [ ] **Step 6: Projekttagebuch und Commit**

Punkt im Projekttagebuch:

```markdown
- **Hinweis zum Energiesparmodus – Hauptentwurf, README, Testcheckliste und Übergabe:** Hauptentwurf und README beschreiben den Hinweis im Timer und unter „Bewusste Grenzen“, was nach der Messung vom 09.12.2026 bleibt: kein Hinweis bei Akku „Eingeschränkt“, ein kurzer falscher Strich am Start, etwas mehr Distanz bei langem Stehen und kein automatischer Test für den Empfänger und die Abfrage des `PowerManager`. Dafür hat Abschnitt 9 der Testcheckliste einen neuen Prüfpunkt, jetzt sind es 69. Der Spaziergang der Vorbereitung und Abschnitt 9 laufen ohne Energiesparmodus, nur der neue Prüfpunkt schaltet ihn kurz ein. Die Übergabe nennt den neuen Stand mit 217 App-Tests und als nächste Schritte: Messdatei auf dem A34 löschen, neue App auf beide Handys, dann der Prüfpunkt und Abschnitt 9 mit beiden Handys.
```

Nachricht in `.superpowers/sdd/commit-he-4.txt`:

```text
Doku: Hinweis zum Energiesparmodus in Hauptentwurf, README, Testcheckliste und Übergabe

Hauptentwurf und README beschreiben den Hinweis und die Grenzen aus der
Messung vom 09.12.2026. Die Testcheckliste hat einen neuen Prüfpunkt in
Abschnitt 9, die Übergabe den neuen Stand und die nächsten Schritte.

Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>
```

```bash
git add docs/superpowers/specs/2026-10-20-touchgrass-design.md
git add README.md
git add docs/testcheckliste.md
git add docs/uebergabe.md
git add docs/projektdoku/projekttagebuch.md
git commit -q -F .superpowers/sdd/commit-he-4.txt
git status --short
```

---

### Task 5: Doku – Projektdokumentation, Konzept und Folien

**Files:**
- Modify: `docs/projektdoku/dokumentation.md` (Tab. 1, Tab. 5 und der Absatz darunter, 5.1, Tab. 9, 7.1)
- Modify: `docs/projektdoku/praesentation.md` (Konzept)
- Modify: `docs/projektdoku/folien/folien.md`
- Modify (neu gebaut): `docs/projektdoku/praesentation.pptx`, `docs/projektdoku/praesentation.pdf`
- Modify: `docs/projektdoku/projekttagebuch.md`

**Interfaces:**
- Consumes: der Code aus Task 1 bis 3 (in `TimerScreen.kt` stehen die bisherigen Zeilen 86–98 danach in Z. 103–115), die Übergabe und die Testcheckliste aus Task 4 (69 Prüfpunkte, Übergabe Z. 84–85).
- Produces: nichts für spätere Aufgaben.

`<Datum>` ist in dieser Aufgabe das Datum des Arbeitstags im Format TT.MM.JJJJ.

- [ ] **Step 1: Projektdokumentation**

In `docs/projektdoku/dokumentation.md` ersetzen:

```markdown
umgesetzt, Strecke noch ungenau (siehe 7.1)
```

durch:

```markdown
umgesetzt, Strecke im Energiesparmodus ungenau, Hinweis im Timer (siehe 7.1)
```

In `docs/projektdoku/dokumentation.md` ersetzen:

```markdown
Tab. 1: Zielbestimmung, Stand 02.12.2026
```

durch:

```markdown
Tab. 1: Zielbestimmung, Stand <Datum>
```

In `docs/projektdoku/dokumentation.md` ersetzen:

```markdown
Umsetzungsplan (01.12.2026)
```

durch:

```markdown
Umsetzungsplan (01.12.2026); Entwurf für den Hinweis zum Energiesparmodus (09.12.2026)
```

In `docs/projektdoku/dokumentation.md` ersetzen:

```markdown
insgesamt 12 Pläne mit 84
```

durch:

```markdown
dazu einer für den Hinweis zum Energiesparmodus, insgesamt 13 Pläne mit 89
```

In `docs/projektdoku/dokumentation.md` ersetzen:

```markdown
Für 67 der 84 Aufgaben
```

durch:

```markdown
Für 69 der 89 Aufgaben
```

In `docs/projektdoku/dokumentation.md` ersetzen:

```markdown
direkt im Umsetzungsplan fest.
```

durch:

```markdown
direkt im Umsetzungsplan fest, für den Hinweis zum Energiesparmodus am 09.12.2026 in einem eigenen Entwurf.
```

In `docs/projektdoku/dokumentation.md` ersetzen:

```markdown
| zwei Handys, zwei Konten | 68 Prüfpunkte |
```

durch:

```markdown
| zwei Handys, zwei Konten | 69 Prüfpunkte |
```

In `docs/projektdoku/dokumentation.md` ersetzen:

```markdown
Tab. 9: Tests nach Art, Stand 02.12.2026
```

durch:

```markdown
Tab. 9: Tests nach Art, automatisierte Tests mit Stand 02.12.2026
```

In `docs/projektdoku/dokumentation.md` ersetzen:

```markdown
statt 25 m Ungenauigkeit; ob das reicht und woran die Abweichung liegt, ist noch offen.
```

durch:

```markdown
statt 25 m Ungenauigkeit. Eine Messung auf dem Galaxy A34 am 09.12.2026 zeigte die Ursache der ungenauen Strecke: Im Energiesparmodus schaltete Android das GPS ab, solange der Bildschirm aus war. Bei einem Gang ohne Energiesparmodus folgte die Strecke dem Weg. Der Timer weist deshalb bei einer Aufzeichnung mit Strecke darauf hin, wenn der Energiesparmodus den Standort einschränkt.
```

- [ ] **Step 2: Konzept**

In `docs/projektdoku/praesentation.md` ersetzen:

```markdown
Stand 09.12.2026. Dieses Konzept
```

durch:

```markdown
Stand <Datum>. Dieses Konzept
```

In `docs/projektdoku/praesentation.md` ersetzen:

```markdown
**Zahlen:** Stand 02.12.2026. Vor der Präsentation
```

durch:

```markdown
**Zahlen:** Stand 02.12.2026, bei Plänen, Aufgaben und Prüfpunkten Stand <Datum>. Vor der Präsentation
```

In `docs/projektdoku/praesentation.md` ersetzen:

```markdown
aber beim ersten Test wich die Strecke stellenweise deutlich vom Weg ab, und ob die neue Grenze von 10 m reicht, ist noch offen.
```

durch:

```markdown
aber im Energiesparmodus wird die Strecke ungenau. Beim ersten Test wich sie stellenweise deutlich vom Weg ab. Eine Messung am 09.12. auf dem Galaxy A34 zeigte die Ursache: Im Energiesparmodus schaltete Android das GPS ab, solange der Bildschirm aus war, und die App bekam nur Standorte aus WLAN und Mobilfunk, im Median 30 m ungenau. Ohne Energiesparmodus folgte die Strecke dem Weg. Seit einem Nachtrag zu M9 zeigt der Timer deshalb bei einer Aufzeichnung mit Strecke einen Hinweis, wenn der Energiesparmodus den Standort einschränkt: „Im Energiesparmodus wird die Strecke ungenau, solange der Bildschirm aus ist.“
```

In `docs/projektdoku/praesentation.md` ersetzen:

```markdown
je Meilenstein ein Umsetzungsplan, zusammen 12 Pläne mit 84 Aufgaben. Für 67 Aufgaben
```

durch:

```markdown
je Meilenstein ein Umsetzungsplan, dazu zwei zur Nachbesserung und einer für den Hinweis zum Energiesparmodus, zusammen 13 Pläne mit 89 Aufgaben. Für 69 Aufgaben
```

In `docs/projektdoku/praesentation.md` ersetzen:

```markdown
Testcheckliste, die heute 68 Prüfpunkte hat
```

durch:

```markdown
Testcheckliste, die heute 69 Prüfpunkte hat
```

In `docs/projektdoku/praesentation.md` ersetzen:

```markdown
nur wich die Strecke beim ersten Test stellenweise deutlich vom Weg ab.
```

durch:

```markdown
nur wird die Strecke im Energiesparmodus ungenau, und der Timer weist darauf hin.
```

In `docs/projektdoku/praesentation.md` ersetzen:

```markdown
damit live kein Dialog erscheint.
```

durch:

```markdown
damit live kein Dialog erscheint. Energiesparmodus aus auf beiden Handys, schon bei Lisas Spaziergang: Mit ihm wird die Strecke ungenau, solange der Bildschirm aus ist, und in der Vorführung zeigt der Timer einen Hinweis.
```

- [ ] **Step 3: Folien**

In `docs/projektdoku/folien/folien.md` ersetzen:

```markdown
Titel: Muss und Wünsche umgesetzt, die Strecke noch ungenau
```

durch:

```markdown
Titel: Umgesetzt, im Energiesparmodus wird die Strecke ungenau
```

In `docs/projektdoku/folien/folien.md` ersetzen:

```markdown
beim ersten Test wich die Strecke stellenweise deutlich vom Weg ab. Ob die neue Grenze von 10 Metern reicht, ist offen.
```

durch:

```markdown
im Energiesparmodus wird die Strecke ungenau, weil Android dann das GPS abschalten kann, solange der Bildschirm aus ist. Darauf weist jetzt der Timer hin.
```

In `docs/projektdoku/folien/folien.md` ersetzen:

```markdown
docs/projektdoku/projekttagebuch.md:14; docs/testcheckliste.md:52-53
```

durch:

```markdown
docs/projektdoku/projekttagebuch.md:14; docs/projektdoku/projekttagebuch.md:228; docs/testcheckliste.md:52-53; docs/superpowers/specs/2026-12-09-hinweis-energiesparmodus-design.md:17; docs/superpowers/specs/2026-12-09-hinweis-energiesparmodus-design.md:25-26
```

In `docs/projektdoku/folien/folien.md` ersetzen:

```markdown
Kennzahl: 12 | Umsetzungspläne
```

durch:

```markdown
Kennzahl: 13 | Umsetzungspläne
```

In `docs/projektdoku/folien/folien.md` ersetzen:

```markdown
Kennzahl: 84 | Aufgaben in den Plänen
```

durch:

```markdown
Kennzahl: 89 | Aufgaben in den Plänen
```

In `docs/projektdoku/folien/folien.md` ersetzen:

```markdown
Kennzahl: 67 | davon mit Test zuerst
```

durch:

```markdown
Kennzahl: 69 | davon mit Test zuerst
```

In `docs/projektdoku/folien/folien.md` ersetzen:

```markdown
dazu zwei zur Nachbesserung, zusammen 12 Pläne mit 84 Aufgaben. Für 67 davon
```

durch:

```markdown
dazu zwei zur Nachbesserung und einen für den Hinweis zum Energiesparmodus, zusammen 13 Pläne mit 89 Aufgaben. Für 69 davon
```

In `docs/projektdoku/folien/folien.md` ersetzen:

```markdown
docs/uebergabe.md:82-83
```

durch:

```markdown
docs/uebergabe.md:84-85
```

In `docs/projektdoku/folien/folien.md` ersetzen:

```markdown
Zahl: 68 | Prüfpunkte von Hand
```

durch:

```markdown
Zahl: 69 | Prüfpunkte von Hand
```

In `docs/projektdoku/folien/folien.md` ersetzen:

```markdown
Testcheckliste, die heute 68 Prüfpunkte hat
```

durch:

```markdown
Testcheckliste, die heute 69 Prüfpunkte hat
```

In `docs/projektdoku/folien/folien.md` ersetzen:

```markdown
nur wich die Strecke beim ersten Test stellenweise deutlich vom Weg ab.
```

durch:

```markdown
nur wird die Strecke im Energiesparmodus ungenau, und der Timer weist darauf hin.
```

In `docs/projektdoku/folien/folien.md` ersetzen:

```markdown
docs/projektdoku/dokumentation.md:616-620; docs/projektdoku/projekttagebuch.md:144-146
```

durch:

```markdown
docs/projektdoku/dokumentation.md:616-620; docs/projektdoku/projekttagebuch.md:144-146; docs/superpowers/specs/2026-12-09-hinweis-energiesparmodus-design.md:17; docs/superpowers/specs/2026-12-09-hinweis-energiesparmodus-design.md:25-26
```

In `docs/projektdoku/folien/folien.md` ersetzen:

```markdown
app/src/main/java/de/touchgrass/ui/record/TimerScreen.kt:86-98
```

durch:

```markdown
app/src/main/java/de/touchgrass/ui/record/TimerScreen.kt:103-115
```

In `docs/projektdoku/folien/folien.md` ersetzen:

```markdown
Titel: 364 automatisierte Tests, dazu 68 Prüfpunkte von Hand
```

durch:

```markdown
Titel: 364 automatisierte Tests, dazu 69 Prüfpunkte von Hand
```

- [ ] **Step 4: Zahlen und Platzhalter prüfen**

```bash
grep -n "<Datum>" docs/projektdoku/dokumentation.md docs/projektdoku/praesentation.md
grep -n "68 Prüfpunkte\|Zahl: 68\|12 Pläne\|84 Aufgaben\|67 der 84\|Kennzahl: 67\|Kennzahl: 12 \|Kennzahl: 84 " docs/projektdoku/dokumentation.md docs/projektdoku/praesentation.md docs/projektdoku/folien/folien.md
```

Expected: keine Ausgabe, weder ein übersehener Platzhalter noch eine alte Zahl.

- [ ] **Step 5: Folien bauen**

Im Wurzelordner in PowerShell, wie im Abschnitt „Folien“ des Konzepts. Die PPTX darf nicht geöffnet sein, und kein anderer Lauf mit PowerPoint darf gleichzeitig laufen (auch nicht `pruefen.ps1`).

Run: `powershell -NoProfile -ExecutionPolicy Bypass -File docs\projektdoku\folien\bauen.ps1`
Expected: `Gebaut: 23 Folien in …\docs\projektdoku\praesentation.pptx und …\docs\projektdoku\praesentation.pdf`, Exitcode 0, nach etwa 45 Sekunden.

- [ ] **Step 6: Folien prüfen**

Run: `powershell -NoProfile -ExecutionPolicy Bypass -File docs\projektdoku\folien\pruefen.ps1 -MitDeck`
Expected: `Redezeit laut Notizen: 20:00`, dieselben neun Zeilen `Platzhalter auf Folie …` wie vor der Aufgabe (Folie 1, 8, zweimal 12, 13, zweimal 14 und zweimal R8), zuletzt `Alles in Ordnung.`, Exitcode 0, nach etwa 25 Sekunden.

Meldet das Skript `FEHLER: …`, `folien.md` korrigieren und Step 5 und 6 wiederholen.

- [ ] **Step 7: Projekttagebuch und Commit**

Punkt im Projekttagebuch:

```markdown
- **Hinweis zum Energiesparmodus – Projektdoku, Konzept und Folien:** Tab. 1 und 7.1 der Projektdokumentation nennen den Energiesparmodus als Ursache der ungenauen Strecke und den Hinweis im Timer. Tab. 5 und Abschnitt 5.1 nennen den eigenen Entwurf vom 09.12.2026, Tab. 5 zählt jetzt 13 Pläne mit 89 Aufgaben, der Absatz darunter nennt 69 davon mit Test zuerst, Tab. 9 hat 69 Prüfpunkte. Konzept und Folien 7, 8, 12, 13 und R8 ziehen das nach, die Vorbereitung der Präsentation verlangt auf beiden Handys den Energiesparmodus aus. Der Kreis bei Strecke und Schritte bleibt und steht jetzt für die Grenze im Energiesparmodus. Die Folien sind neu gebaut, `pruefen.ps1 -MitDeck` meldet „Alles in Ordnung.“
```

Nachricht in `.superpowers/sdd/commit-he-5.txt`:

```text
Doku: Hinweis zum Energiesparmodus in Projektdoku, Konzept und Folien

Tab. 1 und 7.1 der Projektdokumentation, das Konzept und die Folien 7 und
13 nennen den Energiesparmodus als Ursache der ungenauen Strecke und den
neuen Hinweis. Die Folien sind neu gebaut.

Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>
```

```bash
git add docs/projektdoku/dokumentation.md
git add docs/projektdoku/praesentation.md
git add docs/projektdoku/folien/folien.md
git add docs/projektdoku/praesentation.pptx
git add docs/projektdoku/praesentation.pdf
git add docs/projektdoku/projekttagebuch.md
git commit -q -F .superpowers/sdd/commit-he-5.txt
git status --short
```

---

## Nach dem Plan

Keine Aufgabe für Subagenten, sondern die nächsten Schritte mit dem User, wie sie Task 4 in die Übergabe schreibt:

1. Der User pusht. Unter `backend/` ändert sich nichts, ein Blick auf `/api/health` ist deshalb nicht nötig.
2. Auf dem A34 zuerst die Messdatei löschen, mit dem A34 als einzigem Gerät am USB-Kabel: `& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" shell run-as de.touchgrass rm files/track-diag.csv` (die Auswertung liegt lokal unter `.superpowers/messung/daten-0912/`, nicht im Repo). Dann die neue App auf beide Handys, sie ersetzt auf dem A34 die Messversion.
3. Der User führt den neuen Prüfpunkt und danach Abschnitt 9 der Testcheckliste mit beiden Handys aus. Erst mit diesem Ergebnis ändern sich Tab. 1 und 7.1 der Projektdoku und die Folien 7 und 13 noch einmal.
