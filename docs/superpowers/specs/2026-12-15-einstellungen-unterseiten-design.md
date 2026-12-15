# TouchGrass – Entwurf „Einstellungen mit Unterseiten“

Nachtrag zu M5 „Statistik und Feinschliff“. Grundlage sind der Hauptentwurf `2026-10-20-touchgrass-design.md` und die Skizzen vom 15.12.2026.

## 1. Ziel und Umfang

- Die Einstellungen trennen ihre Themen. Eine kurze Übersicht zeigt die Einträge mit den gespeicherten Werten, geändert wird jedes Thema auf einer eigenen Unterseite mit eigenem Knopf.
- Gewicht und Wochenziel werden getrennt gespeichert. Heute speichert ein Knopf beide zusammen.
- Backend und API bleiben unverändert: `PATCH /me` ändert nur die mitgeschickten Felder.

**Nicht geplant:** neue Einstellungen, ein gespeichertes Gewicht wieder löschen (geht heute auch nicht), Änderungen am Profil-Bildschirm, Dialoge statt Unterseiten, ein Haken „Angemeldet bleiben“ beim Anmelden (am 15.12.2026 besprochen und zurückgestellt).

## 2. Ansätze

- **A, Karten auf einer Seite:** jedes Thema in einer eigenen Karte mit eigenem Knopf. Kleinste Änderung, die Seite bleibt aber lang.
- **B, Übersicht und Unterseiten:** eine Liste mit den aktuellen Werten, jeder Eintrag öffnet eine eigene Seite. Am klarsten getrennt, kostet drei neue Seiten in der Navigation und einen Tipp mehr.
- **C, Übersicht und Dialoge:** dieselbe Liste, bearbeitet wird in einem Dialog. Beim Passwort mit zwei Feldern wird der Dialog mit offener Tastatur eng.

Michael hat am 15.12.2026 **B** gewählt.

## 3. Übersicht „Einstellungen“

- Oben „← Zurück“ und die Überschrift „Einstellungen“ wie heute. Laden und Ladefehler mit „Erneut versuchen“ bleiben wie heute.
- Abschnitt **Training:**
  - „Wochenziel“, darunter der gespeicherte Wert: „150 Minuten pro Woche“, „4 Aktivitäten pro Woche“ oder „2000 kcal pro Woche“. Öffnet die Unterseite „Wochenziel“.
  - „Körpergewicht“, darunter „78,5 kg“ oder „Nicht angegeben“. Öffnet die Unterseite „Körpergewicht“.
- Abschnitt **Konto:**
  - „Passwort ändern“, öffnet die Unterseite „Passwort ändern“.
  - „Abmelden“, meldet sofort ab wie heute.
- Mit Abstand darunter „Konto löschen“ in der Fehlerfarbe, mit der Rückfrage „Konto löschen?“ wie heute.
- Die Einstellungen haben keine Emojis, weder in der Übersicht noch auf den Unterseiten.
- Einträge, die eine Unterseite öffnen, haben rechts ein „›“.
- Nach dem Speichern auf einer Unterseite steht oben in der Übersicht „Gespeichert.“ bzw. „Passwort geändert.“ Die Meldung verschwindet, sobald eine Unterseite geöffnet wird.

## 4. Unterseiten

Jede Unterseite hat oben „← Zurück“ zur Übersicht und ihren Titel als Überschrift.

- **Wochenziel:** die drei Chips Minuten, Aktivitäten und kcal, das Feld „… pro Woche“ und „Speichern“. Schickt nur `goalType` und `goalTarget`.
- **Körpergewicht:** das Feld „Körpergewicht in kg (freiwillig)“, darunter „Damit wird die kcal-Schätzung genauer.“ und „Speichern“. Schickt nur `weightKg`, Komma wird zu Punkt wie heute. Bei leerem Feld schickt die App nichts und kehrt zur Übersicht zurück, der gespeicherte Wert bleibt.
- **Passwort ändern:** „Bisheriges Passwort“, „Neues Passwort (mind. 8 Zeichen)“ und „Passwort ändern“.

Für alle drei gilt:

- Nach Erfolg geht es zurück zur Übersicht, sie zeigt sofort den neuen Wert.
- Fehler bleiben auf der Unterseite: Feldfehler am Feld, andere Fehler über den Feldern, wie heute.
- Zurück ohne Speichern verwirft die Eingaben. Beim nächsten Öffnen stehen wieder die gespeicherten Werte in den Feldern, die Passwortfelder sind leer.

## 5. App

- **Navigation:** `SettingsRoute` wird zum verschachtelten Graphen `SettingsGraph` im `ProfileGraph`, mit `SettingsRoute` als Start und den neuen Routen `WeeklyGoalRoute`, `WeightRoute` und `PasswordRoute`.
- **Ein ViewModel:** Übersicht und Unterseiten teilen sich ein `SettingsViewModel`, das am Eintrag von `SettingsGraph` hängt. So zeigt die Übersicht den neuen Wert ohne neues Laden, und der Graph räumt das ViewModel weg, wenn man die Einstellungen verlässt.
- **Zustand:** Das ViewModel hält die gespeicherten Werte getrennt von den Feldern der Unterseiten. Beim Öffnen einer Unterseite füllt es die Felder aus den gespeicherten Werten und leert Passwortfelder, Fehler und Meldung.
- **Speichern:** `saveProfile()` wird zu `saveGoal()` und `saveWeight()`, `changePassword()` bleibt. Nach Erfolg setzt das ViewModel ein Signal, auf das die Unterseite mit `popBackStack()` reagiert.
- **Texte der Übersicht:** zwei reine Funktionen in `ui/profile/Format.kt` bilden „150 Minuten pro Woche“ und „78,5 kg“ bzw. „Nicht angegeben“.
- **Dateien:** Die Übersicht bleibt in `SettingsScreen.kt`, die drei Unterseiten kommen in eine eigene Datei im Paket `ui/profile`.

## 6. Tests

Tests zuerst, auf der JVM wie bisher, in `SettingsViewModelTest`:

- Wochenziel speichern schickt nur `goalType` und `goalTarget`, ohne `weightKg`.
- Gewicht speichern schickt nur `weightKg` und wandelt Komma in Punkt.
- Leeres Gewicht schickt nichts und setzt trotzdem das Signal zum Schließen.
- Nach Erfolg stehen der neue Wert und „Gespeichert.“ im Zustand, das Signal ist gesetzt.
- Ein Feldfehler setzt kein Signal.
- Öffnen einer Unterseite verwirft nicht gespeicherte Eingaben und leert die Passwortfelder.
- Passwort ändern leert nach Erfolg die Felder, meldet „Passwort geändert.“ und setzt das Signal.
- Die bisherigen Tests zu falschem Passwort, Konto löschen und Ladefehler bleiben.
- Die beiden Funktionen für die Texte der Übersicht, mit allen drei Zielarten und mit und ohne Gewicht.

Die Navigation prüft kein automatischer Test, dafür die Testcheckliste von Hand.

## 7. Doku und Auslieferung

- Plan: `docs/superpowers/plans/2026-12-15-einstellungen-unterseiten.md`, ein Commit pro Aufgabe mit Eintrag im Projekttagebuch.
- Hauptentwurf: Der Eintrag „Einstellungen“ unter „👤 Profil“ beschreibt Übersicht und Unterseiten.
- Testcheckliste: Die Prüfpunkte zu den Einstellungen in Abschnitt 1 und 10 gehen über die Unterseiten. Die Zahl der Prüfpunkte bleibt gleich.
- Übergabe und Projektdokumentation werden geprüft und dort angepasst, wo sie den Bildschirm beschreiben.
- Auslieferung: nur die App, das Backend ändert sich nicht.
