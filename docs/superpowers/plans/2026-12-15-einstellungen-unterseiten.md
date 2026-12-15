# Einstellungen mit Unterseiten – Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Die Einstellungen sind eine kurze Übersicht mit den gespeicherten Werten. Wochenziel, Körpergewicht und Passwort ändert man auf je einer eigenen Unterseite mit eigenem Knopf. Danach beschreiben Hauptentwurf, Testcheckliste, Übergabe, Projektdoku, Konzept und Folien den neuen Stand.

**Architecture:** `SettingsViewModel` hält die gespeicherten Werte (`saved`) getrennt von den Feldern und speichert Wochenziel und Gewicht getrennt. `startEditing()` füllt die Felder beim Öffnen einer Unterseite, nach Erfolg setzt das ViewModel `done`, und die Unterseite geht zurück. Übersicht und Unterseiten liegen im verschachtelten Graphen `SettingsGraph` im `ProfileGraph` und teilen sich ein ViewModel am Eintrag des Graphen.

**Tech Stack:** Kotlin 2.2.10, Jetpack Compose mit Material 3 (BOM 2026.02.01), Navigation Compose 2.10.2 mit typsicheren Routen, lifecycle-viewmodel-compose 2.11.0, JUnit 4 und kotlinx-coroutines-test. Backend, API und Datenbank bleiben unverändert.

**Spec:** `docs/superpowers/specs/2026-12-15-einstellungen-unterseiten-design.md`, vom User am 15.12.2026 mit zwei Änderungen abgenommen: keine Emojis in den Einstellungen, kein Haken „Angemeldet bleiben“. Der Entwurf ist verbindlich, dieser Plan legt nur die Einzelheiten fest.

## Global Constraints

- Alle Commits direkt auf `master`, keine Branches, nicht pushen. Vor dem ersten Commit holt Claude das OK des Users ein, es darf für alle Commits dieses Plans gelten.
- Commit-Nachrichten auf Deutsch, ohne `Co-Authored-By`-Zeile. `git add` nennt jede Datei einzeln. `.idea/` wird nie angefasst oder committet.
- Jede Aufgabe setzt im selben Commit genau einen Punkt ins Projekttagebuch, Text wörtlich aus der Aufgabe, als letzte Zeile des Abschnitts `## 15.12.2026 – Einstellungen mit Unterseiten`. Gibt es am Arbeitstag schon einen anderen Abschnitt, gilt das Datum des Arbeitstags.
- Texte wörtlich aus dem Entwurf: Abschnitte „Training“ und „Konto“; Einträge „Wochenziel“, „Körpergewicht“, „Passwort ändern“, „Abmelden“, „Konto löschen“; Werte „150 Minuten pro Woche“, „78,5 kg“, „Nicht angegeben“; „Gespeichert.“, „Passwort geändert.“; Hinweis „Damit wird die kcal-Schätzung genauer.“; Feldfehler „Bitte eine Zahl eingeben, z. B. 78,5.“ und „Bitte eine ganze Zahl eingeben.“
- Keine Emojis in Übersicht und Unterseiten. Der Eintrag „⚙️ Einstellungen“ im Profil bleibt.
- Nicht Teil des Plans: neue Einstellungen, Gewicht löschen, Änderungen am Profil-Bildschirm, Dialoge statt Unterseiten, „Angemeldet bleiben“, Abb. 2 der Projektdokumentation.
- Backend, `docs/api.md` und Migrationen bleiben unverändert. Keine neue Bibliothek.
- Testnamen deutsch in Backticks, Code englisch, UI-Texte deutsch, wenig Kommentare: eine Begründung an genau einer Stelle.
- Testzahlen der App: heute 217, nach Task 1 227, nach Task 2 225, danach unverändert. Das Backend (161 Tests) läuft in diesem Plan nicht.
- Doku: Der Hauptentwurf beschreibt den aktuellen Stand ohne Status und Historie. Ergebnisse mit Stichtag bleiben unverändert. Nichts behauptet, ein Test von Hand mit zwei Handys sei gelaufen.

## Review Focus

1. **Drehen auf einer Unterseite:** Die Eingabe bleibt stehen, die Felder springen nicht auf die gespeicherten Werte zurück. Darum ruft die Übersicht `startEditing()` beim Tippen auf, nicht die Unterseite beim Erscheinen. Prüfung: Task 2, Step 6.
2. **Zurück per Geste ohne Speichern:** Die Übersicht zeigt die alten Werte, beim erneuten Öffnen stehen die gespeicherten Werte in den Feldern. Prüfung: Test `Öffnen einer Unterseite verwirft nicht gespeicherte Eingaben` (Task 1) und Task 2, Step 6.
3. **Kein Netz beim Speichern:** Der Fehler steht auf der Unterseite, sie bleibt offen. Prüfung: Test `Fehler beim Speichern lässt die Unterseite offen` (Task 1).
4. **Einstellungen verlassen und wieder öffnen:** Das ViewModel ist weg, die Übersicht lädt neu und zeigt keine alte Meldung. Prüfung: Task 2, Step 6.
5. **Zweimal schnell auf „Speichern“:** Es geht genau einmal zurück zur Übersicht, nicht weiter ins Profil. Prüfung: Task 2, Step 6.

## Entscheidungen

1. `saved: UserDto?` statt einzelner Felder: Die Übersicht zeigt `saved`, die Unterseiten die Felder. `showProfile(user)` setzt beides.
2. `startEditing()` ruft die Übersicht beim Tippen auf einen Eintrag auf, direkt vor der Navigation. Es setzt die Felder aus `saved`, leert Passwortfelder, `fieldErrors`, `message`, `error` und `done`.
3. `done` ist ein Feld im Zustand. Jede Unterseite reagiert mit `LaunchedEffect(state.done)`: `onDoneHandled()`, dann `onBack()`. Das überlebt das Drehen, weil das ViewModel bleibt.
4. Leeres Gewicht: `saveWeight()` setzt nur `done`, ohne Anfrage und ohne Meldung.
5. Ein Fehler ohne Feld (etwa „Server nicht erreichbar“) steht auf der Unterseite. Geht man ohne Speichern zurück, steht er auch in der Übersicht, bis zur nächsten Aktion. Die Übersicht zeigt `message` und `error` wie heute, schon wegen „Konto löschen“.
6. Task 1 ist rein additiv: `saveProfile()` bleibt, bis Task 2 die Übersicht umstellt, damit der Code nach jeder Aufgabe baut. Task 2 entfernt `saveProfile()` und seine zwei Tests.
7. Die Texte der Übersicht stehen als `goalSummary` und `weightSummary` in `Format.kt`, ihre Tests in `SettingsViewModelTest` neben den übrigen Tests der Einstellungen.
8. Die Unterseiten stehen in der neuen Datei `ui/profile/SettingsPages.kt` und nutzen ein privates Gerüst `SettingsPage` für „← Zurück“, Titel und Fehler.
9. Das ViewModel holt eine private Composable `settingsViewModel(navController, container, entry)` in `Navigation.kt` über `navController.getBackStackEntry<SettingsGraph>()`. Ihr Kommentar ist die eine Begründung, warum alle vier Seiten ein ViewModel teilen.
10. Die Doku folgt in zwei Aufgaben: Task 3 für Hauptentwurf, Testcheckliste und Übergabe, Task 4 für Projektdoku, Konzept und Folien samt Neubau der Präsentation. Danach zählen Projektdoku, Konzept und Folie 8 14 Pläne mit 93 Aufgaben, 70 davon mit Test zuerst (dazu Task 1 dieses Plans; der Folienplan zählt wie bisher nicht mit). Die Testcheckliste behält 69 Prüfpunkte.

## Ausführungshinweise

- Wurzelordner: `C:\Users\Michael.lafutkin\AndroidStudioProjects\MyApplication`. Falls Gradle kein Java findet: `$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'`.
- **Für Claude:** Gradle nur im Terminal-Panel (`run_in_terminal`), nie zwei Läufe gleichzeitig. Git und adb laufen in der Shell.
- Eine Testklasse: `.\gradlew.bat :app:testDebugUnitTest --tests 'de.touchgrass.ui.profile.SettingsViewModelTest'`. Alle App-Tests: `.\gradlew.bat :app:testDebugUnitTest`. Build und Lint: `.\gradlew.bat :app:assembleDebug :app:lintDebug`. Installieren: `.\gradlew.bat :app:installDebug`.
- Die Testzahlen stehen in `app\build\test-results\testDebugUnitTest\TEST-<Klasse>.xml` (Attribute `tests`, `failures`, `errors`).
- „Rot“ heißt bei neuem Code „kompiliert nicht“, weil der Test eine Funktion nutzt, die es noch nicht gibt.
- Ersetzungen in der Doku: Jeder alte Text kommt genau einmal in seiner Datei vor. In `dokumentation.md` und `praesentation.md` ändert sich keine Zeilenzahl, sonst stimmen die Quellenangaben in `folien.md` nicht mehr. Im Arbeitsverzeichnis haben alle Dateien CRLF (`core.autocrlf=true`, im Repository LF), das Edit-Werkzeug behält die Zeilenenden bei.
- Im Emulator ist das Konto des Users angemeldet: vorher Wochenziel und Gewicht notieren und am Ende zurückstellen. Kein Passwort wirklich ändern, nicht abmelden, kein Konto löschen (in der Rückfrage „Abbrechen“). Am Ende zurück auf den Bildschirm, auf dem der Emulator vorher stand.
- Vor Task 1 kommen Entwurf und Plan in einen eigenen Commit „Entwurf und Plan für die Einstellungen mit Unterseiten“. Er legt am Ende des Projekttagebuchs nach einer Leerzeile `## 15.12.2026 – Einstellungen mit Unterseiten` an, mit dem Punkt:

  ```text
  - **Einstellungen mit Unterseiten – Entwurf und Plan:** Michael wollte die Einstellungen stärker trennen. Von drei Skizzen (Karten auf einer Seite, Übersicht mit Unterseiten, Übersicht mit Dialogen) hat er die Übersicht mit Unterseiten gewählt, ohne Emojis. Ein Haken „Angemeldet bleiben“ beim Anmelden ist besprochen und zurückgestellt. Entwurf `2026-12-15-einstellungen-unterseiten-design.md`, Plan `2026-12-15-einstellungen-unterseiten.md` mit vier Aufgaben.
  ```

- Reihenfolge: Task 1 bis 4 nacheinander, jede auf dem Stand nach der vorigen.

---

### Task 1: ViewModel und Texte der Übersicht

**Files:**
- Modify: `app/src/main/java/de/touchgrass/ui/profile/Format.kt`
- Modify: `app/src/main/java/de/touchgrass/ui/profile/SettingsViewModel.kt`
- Test: `app/src/test/java/de/touchgrass/ui/profile/SettingsViewModelTest.kt`
- Modify: `docs/projektdoku/projekttagebuch.md`

**Interfaces:**
- Consumes: `formatWeight(kg: Double): String`, `GoalType.label(): String` aus `Format.kt`.
- Produces: `fun goalSummary(type: GoalType, target: Int): String`, `fun weightSummary(kg: Double?): String`; in `SettingsUiState` die Felder `saved: UserDto? = null` und `done: Boolean = false`; in `SettingsViewModel` `fun startEditing()`, `fun saveGoal()`, `fun saveWeight()`, `fun onDoneHandled()`. `changePassword()` setzt nach Erfolg zusätzlich `done`. `saveProfile()` bleibt vorerst.

- [ ] **Step 1: Tests schreiben**

In der Fake-Klasse `Api` des Tests `updateMe` so ändern, dass ein fehlendes Gewicht das alte behält: `weightKg = body.weightKg ?: user.weightKg`. Import `org.junit.Assert.assertTrue` ergänzen.

Bestehende Tests anpassen:
- `lädt das Profil in die Felder`: zusätzlich `assertEquals(78.5, state.saved?.weightKg)`.
- `Buchstaben im Gewicht ergeben einen Feldfehler ohne Serveraufruf`: `saveWeight()` statt `saveProfile()`, zusätzlich `assertFalse(viewModel.state.value.done)`.
- `falsches altes Passwort erscheint am Feld`: zusätzlich `assertFalse(viewModel.state.value.done)`.

Neue Tests am Ende der Klasse:

```kotlin
    @Test
    fun `Gewicht speichern schickt nur das Gewicht mit Punkt statt Komma`() {
        val api = Api()
        val viewModel = SettingsViewModel(api, session)

        viewModel.onWeightChange("80,5")
        viewModel.saveWeight()

        assertEquals(UpdateMeRequest(weightKg = 80.5), api.sentUpdate)
        val state = viewModel.state.value
        assertEquals(80.5, state.saved?.weightKg)
        assertEquals("Gespeichert.", state.message)
        assertTrue(state.done)
    }

    @Test
    fun `Wochenziel speichern schickt nur Zielart und Zahl`() {
        val api = Api()
        val viewModel = SettingsViewModel(api, session)

        viewModel.onGoalTypeChange(GoalType.ACTIVITIES)
        viewModel.onGoalTargetChange("4")
        viewModel.saveGoal()

        assertEquals(UpdateMeRequest(goalType = GoalType.ACTIVITIES, goalTarget = 4), api.sentUpdate)
        val state = viewModel.state.value
        assertEquals(4, state.saved?.goalTarget)
        assertEquals("Gespeichert.", state.message)
        assertTrue(state.done)
    }

    @Test
    fun `leeres Gewicht schickt nichts und schließt die Unterseite`() {
        val api = Api()
        val viewModel = SettingsViewModel(api, session)

        viewModel.saveWeight()

        assertNull(api.sentUpdate)
        assertNull(viewModel.state.value.message)
        assertTrue(viewModel.state.value.done)
    }

    @Test
    fun `Wochenziel ohne ganze Zahl ergibt einen Feldfehler ohne Serveraufruf`() {
        val api = Api()
        val viewModel = SettingsViewModel(api, session)

        viewModel.onGoalTargetChange("viel")
        viewModel.saveGoal()

        assertEquals("Bitte eine ganze Zahl eingeben.", viewModel.state.value.fieldErrors["goalTarget"])
        assertNull(api.sentUpdate)
        assertFalse(viewModel.state.value.done)
    }

    @Test
    fun `Fehler beim Speichern lässt die Unterseite offen`() {
        val offline = object : Api() {
            override suspend fun updateMe(body: UpdateMeRequest): UserDto = throw IOException("offline")
        }
        val viewModel = SettingsViewModel(offline, session)

        viewModel.onGoalTargetChange("200")
        viewModel.saveGoal()

        assertEquals("Server nicht erreichbar", viewModel.state.value.error)
        assertFalse(viewModel.state.value.done)
    }

    @Test
    fun `Öffnen einer Unterseite verwirft nicht gespeicherte Eingaben`() {
        val viewModel = SettingsViewModel(Api(testUser.copy(weightKg = 78.5)), session)
        viewModel.onWeightChange("viel")
        viewModel.saveWeight()
        viewModel.onGoalTargetChange("300")
        viewModel.onOldPasswordChange("geheim123")
        viewModel.onNewPasswordChange("nochgeheimer456")

        viewModel.startEditing()

        val state = viewModel.state.value
        assertEquals("78,5", state.weight)
        assertEquals("150", state.goalTarget)
        assertEquals("", state.oldPassword)
        assertEquals("", state.newPassword)
        assertEquals(emptyMap<String, String>(), state.fieldErrors)
    }

    @Test
    fun `geändertes Passwort leert die Felder und schließt die Unterseite`() {
        val api = object : Api() {
            override suspend fun changePassword(body: ChangePasswordRequest) = Unit
        }
        val viewModel = SettingsViewModel(api, session)
        viewModel.onOldPasswordChange("geheim123")
        viewModel.onNewPasswordChange("nochgeheimer456")

        viewModel.changePassword()

        val state = viewModel.state.value
        assertEquals("", state.oldPassword)
        assertEquals("", state.newPassword)
        assertEquals("Passwort geändert.", state.message)
        assertTrue(state.done)
    }

    @Test
    fun `das Signal zum Schließen gilt nur einmal`() {
        val viewModel = SettingsViewModel(Api(), session)
        viewModel.saveWeight()

        viewModel.onDoneHandled()

        assertFalse(viewModel.state.value.done)
    }

    @Test
    fun `Wochenziel in der Übersicht`() {
        assertEquals("150 Minuten pro Woche", goalSummary(GoalType.MINUTES, 150))
        assertEquals("4 Aktivitäten pro Woche", goalSummary(GoalType.ACTIVITIES, 4))
        assertEquals("2000 kcal pro Woche", goalSummary(GoalType.KCAL, 2000))
    }

    @Test
    fun `Gewicht in der Übersicht`() {
        assertEquals("78,5 kg", weightSummary(78.5))
        assertEquals("Nicht angegeben", weightSummary(null))
    }
```

- [ ] **Step 2: Rot**

Run: `.\gradlew.bat :app:testDebugUnitTest --tests 'de.touchgrass.ui.profile.SettingsViewModelTest'`
Expected: FAIL beim Übersetzen der Tests, `Unresolved reference` zu `saveWeight`, `saveGoal`, `startEditing`, `onDoneHandled`, `saved`, `done`, `goalSummary` und `weightSummary`.

- [ ] **Step 3: Umsetzen**

- `Format.kt`: `goalSummary` liefert `"$target ${type.label()} pro Woche"`, `weightSummary` `"${formatWeight(kg)} kg"` oder „Nicht angegeben“.
- `SettingsUiState`: `saved` und `done` wie unter Interfaces. `showProfile(user)` setzt zusätzlich `saved = user`.
- `startEditing()` nach Entscheidung 2.
- `saveGoal()`: `goalTarget.trim().toIntOrNull()`, sonst Feldfehler `goalTarget` „Bitte eine ganze Zahl eingeben.“; schickt `UpdateMeRequest(goalType = …, goalTarget = …)`; nach Erfolg `showProfile`, `message = "Gespeichert."`, `done = true`; Fehler über `showError`.
- `saveWeight()`: leeres Feld nach Entscheidung 4; sonst Komma zu Punkt und `toDoubleOrNull()`, sonst Feldfehler `weightKg` „Bitte eine Zahl eingeben, z. B. 78,5.“; schickt `UpdateMeRequest(weightKg = …)`; Erfolg und Fehler wie bei `saveGoal()`.
- `changePassword()`: nach Erfolg zusätzlich `done = true`.
- `onDoneHandled()` setzt `done = false`.

- [ ] **Step 4: Grün**

Run: `.\gradlew.bat :app:testDebugUnitTest`
Expected: BUILD SUCCESSFUL, `SettingsViewModelTest` 17 Tests, App 227 Tests, keine Fehler.

- [ ] **Step 5: Projekttagebuch und Commit**

Punkt:

```text
- **Einstellungen mit Unterseiten – ViewModel:** `SettingsViewModel` speichert Wochenziel und Gewicht getrennt (`saveGoal`, `saveWeight`) und schickt jeweils nur deren Felder. `startEditing` füllt beim Öffnen einer Unterseite die Felder aus den gespeicherten Werten, nach Erfolg setzt das ViewModel das Signal `done` zum Schließen. Dazu `goalSummary` und `weightSummary` für die Texte der Übersicht. Zehn neue Tests, App 227 Tests.
```

Commit „Einstellungen: Wochenziel und Gewicht getrennt speichern“ mit `Format.kt`, `SettingsViewModel.kt`, `SettingsViewModelTest.kt` und `projekttagebuch.md`.

---

### Task 2: Übersicht, Unterseiten und Navigation

**Files:**
- Modify: `app/src/main/java/de/touchgrass/ui/profile/SettingsScreen.kt`
- Create: `app/src/main/java/de/touchgrass/ui/profile/SettingsPages.kt`
- Modify: `app/src/main/java/de/touchgrass/ui/Navigation.kt`
- Modify: `app/src/main/java/de/touchgrass/ui/profile/SettingsViewModel.kt` (`saveProfile` weg)
- Test: `app/src/test/java/de/touchgrass/ui/profile/SettingsViewModelTest.kt` (zwei Tests weg)
- Modify: `docs/projektdoku/projekttagebuch.md`

**Interfaces:**
- Consumes: alles aus Task 1.
- Produces: `fun SettingsScreen(viewModel: SettingsViewModel, onBack: () -> Unit, onOpenGoal: () -> Unit, onOpenWeight: () -> Unit, onOpenPassword: () -> Unit)`; `fun WeeklyGoalScreen(viewModel: SettingsViewModel, onBack: () -> Unit)`, `fun WeightScreen(…)`, `fun PasswordScreen(…)` mit derselben Signatur; Routen `@Serializable object SettingsGraph`, `WeeklyGoalRoute`, `WeightRoute`, `PasswordRoute`, `SettingsRoute` bleibt.

- [ ] **Step 1: Alte Funktion und ihre Tests entfernen**

`saveProfile()` aus `SettingsViewModel` löschen, aus `SettingsViewModelTest` die Tests `Speichern wandelt Komma in Punkt und Ziel in eine Zahl` und `leeres Gewicht wird nicht mitgeschickt`.

- [ ] **Step 2: Übersicht**

`SettingsScreen` behält „← Zurück“, Überschrift, Laden, Ladefehler mit „Erneut versuchen“, `message` und `error` oben und die Rückfrage „Konto löschen?“. Darunter, sobald `state.saved` da ist:
- Abschnittstitel „Training“ und „Konto“ als `Text` in `titleSmall` und `colorScheme.primary`.
- Einträge als `ListItem` mit `Modifier.clickable`: „Wochenziel“ mit `goalSummary(saved.goalType, saved.goalTarget)`, „Körpergewicht“ mit `weightSummary(saved.weightKg)`, „Passwort ändern“. Diese drei haben `trailingContent = { Text("›") }` und rufen beim Tippen erst `viewModel.startEditing()`, dann `onOpenGoal()`, `onOpenWeight()` bzw. `onOpenPassword()`.
- „Abmelden“ als `ListItem` ohne „›“, ruft `viewModel.logOut()`.
- Nach einem `Spacer` von 16 dp „Konto löschen“ als `ListItem`, Überschrift in `colorScheme.error`, öffnet die Rückfrage.

- [ ] **Step 3: Unterseiten**

In `SettingsPages.kt` das private Gerüst `SettingsPage(title: String, error: String?, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit)`: Spalte wie heute in `SettingsScreen` (`fillMaxSize`, `verticalScroll`, 16 dp Rand, 12 dp Abstand), darin `TextButton` „← Zurück“, Titel in `headlineMedium`, `error` in `colorScheme.error`, dann `content`. Jede Unterseite sammelt den Zustand mit `collectAsStateWithLifecycle()` und hat `LaunchedEffect(state.done) { if (state.done) { viewModel.onDoneHandled(); onBack() } }`.
- `WeeklyGoalScreen`, Titel „Wochenziel“: die drei `FilterChip` wie heute, `FormField(state.goalTarget, viewModel::onGoalTargetChange, "${state.goalType.label()} pro Woche", state.fieldErrors["goalTarget"], KeyboardType.Number)`, `Button` „Speichern“ über die volle Breite mit `viewModel::saveGoal`.
- `WeightScreen`, Titel „Körpergewicht“: `FormField(state.weight, viewModel::onWeightChange, "Körpergewicht in kg (freiwillig)", state.fieldErrors["weightKg"], KeyboardType.Decimal)`, darunter „Damit wird die kcal-Schätzung genauer.“ in `bodyMedium` und `colorScheme.onSurfaceVariant`, `Button` „Speichern“ mit `viewModel::saveWeight`.
- `PasswordScreen`, Titel „Passwort ändern“: die beiden Passwortfelder wie heute, `Button` „Passwort ändern“ mit `viewModel::changePassword`.

- [ ] **Step 4: Navigation**

In `Navigation.kt` die Routen aus Interfaces anlegen. Im `ProfileGraph` ersetzt `navigation<SettingsGraph>(startDestination = SettingsRoute) { … }` das bisherige `screen<SettingsRoute>`, mit `screen<SettingsRoute>`, `screen<WeeklyGoalRoute>`, `screen<WeightRoute>` und `screen<PasswordRoute>`. Die Übersicht navigiert zu den drei Routen, alle `onBack` sind `navController.popBackStack()`. Das Profil navigiert mit `onOpenSettings` zu `SettingsGraph`. Das ViewModel kommt aus:

```kotlin
// Übersicht und Unterseiten teilen sich ein ViewModel am Eintrag des Graphen: Die Übersicht zeigt gespeicherte Werte ohne neues Laden.
@Composable
private fun settingsViewModel(navController: NavController, container: AppContainer, entry: NavBackStackEntry): SettingsViewModel {
    val graphEntry = remember(entry) { navController.getBackStackEntry<SettingsGraph>() }
    return viewModel(graphEntry) { SettingsViewModel(container.api, container.session) }
}
```

- [ ] **Step 5: Tests, Build und Lint**

Run: `.\gradlew.bat :app:testDebugUnitTest`, dann `.\gradlew.bat :app:assembleDebug :app:lintDebug`
Expected: `SettingsViewModelTest` 15 Tests, App 225 Tests ohne Fehler; Build läuft durch; die letzte Zeile von `app\build\reports\lint-results-debug.txt` nennt `0 errors`, und der Bericht nennt keine Warnung zu `SettingsScreen.kt`, `SettingsPages.kt` oder `Navigation.kt`.

- [ ] **Step 6: Im Emulator prüfen**

`.\gradlew.bat :app:installDebug`, App starten, 👤 Profil → ⚙️ Einstellungen. Bildschirmfotos mit `adb exec-out screencap -p`. Erwartet:
- Übersicht mit „Training“ (Wochenziel und Körpergewicht mit Wert), „Konto“ (Passwort ändern, Abmelden), mit Abstand „Konto löschen“ in Rot, keine Emojis.
- „Wochenziel“ → Zahl ändern → „Speichern“ → zurück in der Übersicht, oben „Gespeichert.“, der neue Wert steht unter „Wochenziel“.
- „Körpergewicht“ → Wert eintragen → „Speichern“ → „Gespeichert.“ und der Wert in kg. Leeres Feld → „Speichern“ → zurück ohne Meldung, der alte Wert bleibt.
- „Wochenziel“ → Zahl ändern → mit der Zurück-Geste (`adb shell input keyevent KEYCODE_BACK`) zurück → alter Wert; erneut öffnen → gespeicherter Wert im Feld (Review Focus 2).
- „Wochenziel“ → Zahl ändern → `adb emu rotate` → die Eingabe bleibt; viermal drehen bis hochkant (Review Focus 1).
- „Wochenziel“ → zweimal schnell „Speichern“ → genau die Übersicht, nicht das Profil (Review Focus 5).
- „Passwort ändern“ mit falschem bisherigen Passwort → „Das bisherige Passwort ist falsch.“ am Feld, die Unterseite bleibt offen. Nicht mit dem richtigen Passwort ändern.
- „Konto löschen“ → Rückfrage → „Abbrechen“.
- „← Zurück“ ins Profil, wieder ⚙️ Einstellungen → keine Meldung oben, Werte frisch geladen (Review Focus 4).
- Wochenziel und Gewicht zurück auf die notierten Werte, Emulator zurück auf den Bildschirm von vorher.

Weicht etwas ab, nicht committen, sondern dem User berichten.

- [ ] **Step 7: Projekttagebuch und Commit**

Punkt:

```text
- **Einstellungen mit Unterseiten – Bildschirme:** Die Einstellungen sind eine Übersicht mit den Abschnitten „Training“ und „Konto“ und den Werten der Einträge, darunter „Konto löschen“, ohne Emojis. Wochenziel, Körpergewicht und Passwort ändert man auf eigenen Unterseiten im neuen Navigationsgraphen `SettingsGraph`, alle vier Seiten teilen sich ein ViewModel. `saveProfile` und seine zwei Tests sind weg, App 225 Tests. Im Emulator geprüft: Speichern, Zurück ohne Speichern, Drehen, doppeltes Tippen und erneutes Öffnen.
```

Commit „Einstellungen: Übersicht mit Unterseiten“ mit `SettingsScreen.kt`, `SettingsPages.kt`, `Navigation.kt`, `SettingsViewModel.kt`, `SettingsViewModelTest.kt` und `projekttagebuch.md`.

---

### Task 3: Doku – Hauptentwurf, Testcheckliste und Übergabe

**Files:**
- Modify: `docs/superpowers/specs/2026-10-20-touchgrass-design.md`
- Modify: `docs/testcheckliste.md`
- Modify: `docs/uebergabe.md`
- Modify: `docs/projektdoku/projekttagebuch.md`

**Interfaces:**
- Consumes: der fertige Stand aus Task 2.
- Produces: nichts für spätere Aufgaben.

- [ ] **Step 1: Hauptentwurf**

Unter „👤 Profil“ die Zeile `- **Einstellungen:** Gewicht, Wochenziel, Passwort ändern, Logout, Konto löschen (mit Rückfrage)` ersetzen durch:

```text
- **Einstellungen:** eine Übersicht ohne Emojis mit den Abschnitten „Training“ (Wochenziel und Körpergewicht mit dem gespeicherten Wert, etwa „150 Minuten pro Woche“ und „78,5 kg“ oder „Nicht angegeben“) und „Konto“ (Passwort ändern, Abmelden), darunter mit Abstand „Konto löschen“ mit Rückfrage. Wochenziel, Körpergewicht und Passwort ändert man auf je einer eigenen Unterseite mit eigenem Knopf. Nach Erfolg geht es zurück zur Übersicht mit „Gespeichert.“ bzw. „Passwort geändert.“, Fehler bleiben auf der Unterseite. Zurück ohne Speichern verwirft die Eingaben, ein leeres Gewicht ändert nichts.
```

- [ ] **Step 2: Testcheckliste**

In Abschnitt 1 ersetzen:

```text
- [ ] ⚙️ Einstellungen: Gewicht `78,5`, Wochenziel `60` Minuten, „Speichern“ → „Gespeichert.“ Zurück im Profil stehen „Gewicht: 78,5 kg“ und „Wochenziel: 60 Minuten“.
```

durch:

```text
- [ ] ⚙️ Einstellungen: Unter „Training“ stehen „150 Minuten pro Woche“ und „Nicht angegeben“. „Körpergewicht“ → `78,5` → „Speichern“ → zurück in der Übersicht stehen „Gespeichert.“ und „78,5 kg“. „Wochenziel“ → `60` → „Speichern“ → „60 Minuten pro Woche“. Zurück im Profil stehen „Gewicht: 78,5 kg“ und „Wochenziel: 60 Minuten“.
```

In Abschnitt 10 ersetzen:

```text
- [ ] ⚙️ Einstellungen: „Passwort ändern“ mit falschem bisherigen Passwort → „Das bisherige Passwort ist falsch.“ am Feld. Mit dem richtigen → „Passwort geändert.“
```

durch:

```text
- [ ] ⚙️ Einstellungen → „Passwort ändern“ mit falschem bisherigen Passwort → „Das bisherige Passwort ist falsch.“ am Feld, die Seite bleibt offen. Mit dem richtigen → zurück in der Übersicht steht „Passwort geändert.“
```

Die Zahl der Prüfpunkte bleibt 69.

- [ ] **Step 3: Übergabe**

- Kopf: `Stand: 14.12.2026.` → `Stand: 15.12.2026.`
- „Stand in Kürze“: nach dem Punkt „Gebaut, noch nicht auf den Handys getestet: … Ursache der ungenauen Strecke.“ eine neue Zeile `- **Gebaut, im Emulator geprüft:** Die Einstellungen sind eine Übersicht mit Unterseiten für Wochenziel, Körpergewicht und Passwort.` In „Tests:“ `217 in der App` → `225 in der App`.
- „Erledigt“: nach der Zeile „Hinweis zum Energiesparmodus“ die Zeile

  ```text
  | Einstellungen mit Unterseiten | 15.12. | Übersicht mit den gespeicherten Werten in den Abschnitten Training und Konto, eigene Unterseiten für Wochenziel, Körpergewicht und Passwort, keine Emojis | `plans/2026-12-15-einstellungen-unterseiten.md` |
  ```

- Dateiliste: nach der Zeile des Entwurfs zum Energiesparmodus und nach der Zeile seines Plans je eine neue Zeile:

  ```text
  | `docs/superpowers/specs/2026-12-15-einstellungen-unterseiten-design.md` | Entwurf Einstellungen mit Unterseiten |
  | `docs/superpowers/plans/2026-12-15-einstellungen-unterseiten.md` | Plan Einstellungen mit Unterseiten |
  ```

- [ ] **Step 4: Prüfen**

`git diff --stat` nennt nur die vier Dateien dieser Aufgabe, `git diff --check` meldet nichts, `Select-String -Path docs\testcheckliste.md -Pattern '^- \[ \]' | Measure-Object` zählt 69.

- [ ] **Step 5: Projekttagebuch und Commit**

Punkt:

```text
- **Einstellungen mit Unterseiten – Hauptentwurf, Testcheckliste und Übergabe:** Der Hauptentwurf beschreibt Übersicht und Unterseiten der Einstellungen. Die Testcheckliste geht in Abschnitt 1 und 10 über die Unterseiten, sie hat weiter 69 Prüfpunkte. Die Übergabe nennt die Änderung, Entwurf, Plan und 225 App-Tests.
```

Commit „Doku: Einstellungen mit Unterseiten in Hauptentwurf, Testcheckliste und Übergabe“.

---

### Task 4: Doku – Projektdoku, Konzept und Folien

**Files:**
- Modify: `docs/projektdoku/dokumentation.md`
- Modify: `docs/projektdoku/praesentation.md`
- Modify: `docs/projektdoku/folien/folien.md`
- Modify: `docs/projektdoku/praesentation.pptx`, `docs/projektdoku/praesentation.pdf` (neu gebaut)
- Modify: `docs/projektdoku/projekttagebuch.md`

**Interfaces:**
- Consumes: der Plan selbst mit 4 Aufgaben, davon Task 1 mit Test zuerst.
- Produces: nichts.

- [ ] **Step 1: Projektdokumentation, Tab. 5 und Absatz darunter**

- Zeile „Definition“: `Entwurf für den Hinweis zum Energiesparmodus (09.12.2026) |` → `Entwurf für den Hinweis zum Energiesparmodus (09.12.2026); Entwurf für die Einstellungen mit Unterseiten (15.12.2026) |`
- Zeile „Planung“: `dazu einer für den Hinweis zum Energiesparmodus, insgesamt 13 Pläne mit 89 Aufgaben |` → `dazu einer für den Hinweis zum Energiesparmodus und einer für die Einstellungen mit Unterseiten, insgesamt 14 Pläne mit 93 Aufgaben |`
- Absatz darunter: `Für 69 der 89 Aufgaben` → `Für 70 der 93 Aufgaben`.

- [ ] **Step 2: Konzept**

- „Zahlen“: `bei Plänen, Aufgaben und Prüfpunkten Stand 14.12.2026` → `bei Plänen, Aufgaben und Prüfpunkten Stand 15.12.2026`.
- „Vorgehen“: `dazu zwei zur Nachbesserung und einer für den Hinweis zum Energiesparmodus, zusammen 13 Pläne mit 89 Aufgaben. Für 69 Aufgaben` → `dazu zwei zur Nachbesserung, einer für den Hinweis zum Energiesparmodus und einer für die Einstellungen, zusammen 14 Pläne mit 93 Aufgaben. Für 70 Aufgaben`.

- [ ] **Step 3: Folie 8**

- `Kennzahl: 13 | Umsetzungspläne` → `Kennzahl: 14 | Umsetzungspläne`, `Kennzahl: 89 | Aufgaben in den Plänen` → `Kennzahl: 93 | Aufgaben in den Plänen`, `Kennzahl: 69 | davon mit Test zuerst` → `Kennzahl: 70 | davon mit Test zuerst`.
- Notizen: `dazu zwei zur Nachbesserung und einen für den Hinweis zum Energiesparmodus, zusammen 13 Pläne mit 89 Aufgaben. Für 69 davon` → `dazu zwei zur Nachbesserung, einen für den Hinweis zum Energiesparmodus und einen für die Einstellungen, zusammen 14 Pläne mit 93 Aufgaben. Für 70 davon`.

- [ ] **Step 4: Präsentation bauen und prüfen**

Run: `powershell -NoProfile -ExecutionPolicy Bypass -File docs\projektdoku\folien\bauen.ps1`, dann `powershell -NoProfile -ExecutionPolicy Bypass -File docs\projektdoku\folien\pruefen.ps1 -MitDeck`
Expected: PPTX und PDF neu geschrieben, `pruefen.ps1` endet mit „Alles in Ordnung.“ Läuft PowerPoint auf dem Rechner nicht, den Commit ohne PPTX und PDF machen und dem User sagen, dass die Präsentation neu gebaut werden muss.

- [ ] **Step 5: Projekttagebuch und Commit**

Punkt:

```text
- **Einstellungen mit Unterseiten – Projektdoku, Konzept und Folien:** Tab. 5 der Projektdokumentation nennt den Entwurf vom 15.12.2026 und zählt 14 Pläne mit 93 Aufgaben, 70 davon mit Test zuerst. Konzept und Folie 8 nennen dieselben Zahlen, die Präsentation ist neu gebaut.
```

Commit „Doku: Pläne und Aufgaben in Projektdoku, Konzept und Folien nachgezählt“.
