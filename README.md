# TouchGrass

<img src="docs/logo.webp" alt="Logo von TouchGrass" width="240">

Sport-App für ein Berufsschulprojekt: Aktivitäten erfassen, auf der Karte sehen, Achievements sammeln.

- `app/` – Android-App (Kotlin, Jetpack Compose)
- `backend/` – REST-API (Kotlin, Ktor, PostgreSQL)
- `docs/api.md` – API-Vertrag zwischen App und Backend
- `docs/testcheckliste.md` – Test von Hand für alle Screens, Grundlage der Vorführung (Ablauf in `docs/projektdoku/praesentation.md`)
- `docs/logo.webp` – Logo, Vorlage für das App-Icon
- `render.yaml`, `backend/Dockerfile` – Betrieb des Backends in der Cloud bei Render
- `docs/superpowers/specs/` – Entwurf, `docs/superpowers/plans/` – Umsetzungspläne

## Voraussetzungen

Nur Android Studio. Es bringt das passende JDK mit. Gradle muss dieses JDK finden, deshalb einmalig in PowerShell:

```powershell
setx JAVA_HOME "C:\Program Files\Android\Android Studio\jbr"
```

Danach ein neues Terminal öffnen.

## Backend in der Cloud

Die App spricht das Backend unter `https://touchgrass-backend-pfz7.onrender.com/api/` an. Den Anhang `-pfz7` hat Render vergeben, weil die Adresse ohne Anhang schon belegt war. Ob es läuft, zeigt <https://touchgrass-backend-pfz7.onrender.com/api/health> mit `{"status":"ok","database":"ok","commit":"…"}`. Unter `commit` steht der Git-Commit, den Render gerade ausführt.

- **Render** baut das Backend aus `backend/` mit `backend/Dockerfile` und startet es. Die Einstellungen stehen in `render.yaml`. Nach jedem Push auf `master`, der etwas in `backend/` ändert, baut Render neu, das dauert einige Minuten. Steht danach unter `commit` noch ein älterer Commit als der gepushte, beim Dienst **Manual Deploy → Deploy latest commit** wählen. Den Stand zeigt das Render-Dashboard beim Dienst `touchgrass-backend` unter **Events**, Fehlermeldungen unter **Logs**.
- **Neon** stellt die Datenbank, ein PostgreSQL in Frankfurt. Flyway legt beim ersten Start alle Tabellen an. Konten in der Cloud sind unabhängig von denen im lokalen Backend.
- **Zugangsdaten** stehen nur bei Render, beim Dienst unter **Environment**:
  - `DB_URL`: die Zeile, die Neon im Projekt unter **Connect** zeigt, mit eingeblendetem Passwort und unverändert: `postgresql://<Benutzer>:<Passwort>@<Host>/<Datenbank>?…`. Das Backend liest Benutzer und Passwort daraus und verbindet sich direkt, auch wenn bei Neon „Connection pooling“ eingeschaltet ist.
  - `JWT_SECRET`: hat Render selbst erzeugt. Wer ihn ändert, meldet alle Nutzer ab.

  Nach einer Änderung bei Render speichern und neu deployen lassen. Steht in den Logs `password authentication failed`, die Zeile bei Neon neu kopieren und in `DB_URL` ersetzen.
- **Kaltstart:** Nach 15 Minuten ohne Anfrage schläft der Server ein. Die erste Anfrage danach dauert etwa eine Minute, die App zeigt so lange „Der Server wacht gerade auf, das kann bis zu einer Minute dauern.“ Vor einer Vorführung die App deshalb einmal öffnen.
- **Kostenlos mit Grenzen:** Render gibt 750 Stunden im Monat, das reicht für einen Dienst rund um die Uhr. Neon gibt 1 GB und 100 Rechenstunden im Monat. Den Server nicht mit regelmäßigen Anfragen wachhalten, sonst bleibt auch die Datenbank wach, und die Rechenstunden sind nach gut zwei Wochen verbraucht.

## Backend lokal starten

Nur nötig, um Backend-Änderungen vor dem Push in der App auszuprobieren. Die Tests brauchen kein laufendes Backend.

```powershell
cd backend
.\gradlew.bat run
```

- Läuft, sobald `Responding at http://127.0.0.1:8080` erscheint. Test im Browser: <http://localhost:8080/api/health>
- Beim ersten Start entpackt das Backend ein eingebautes PostgreSQL (ca. 30 s). Die Daten liegen in `backend/data/` und bleiben erhalten.
- Beenden mit Ctrl+C und `J`. Das eingebaute PostgreSQL läuft danach im Hintergrund weiter, weil Gradle den Server hart beendet. Der nächste Start räumt es automatisch weg. Ganz beenden: `Stop-Process -Name postgres`.
- Das Backend läuft nur einmal. Ist es schon gestartet (anderes Fenster oder Terminal-Tab), bricht ein zweiter Start mit „Das Backend ist schon gestartet …“ ab und lässt das laufende in Ruhe.
- Datenbank zurücksetzen: Backend beenden, `Stop-Process -Name postgres`, dann `backend/data/` löschen.
- Datenbank ansehen (z. B. in IntelliJ oder DBeaver): `localhost:5433`, Datenbank `postgres`, Benutzer `postgres`, kein Passwort.
- Eigenes PostgreSQL statt des eingebauten: Umgebungsvariablen `DB_URL` (z. B. `jdbc:postgresql://localhost:5432/touchgrass`), `DB_USER`, `DB_PASSWORD` setzen.
- Login-Tokens werden mit einem geheimen Schlüssel signiert. Ohne Umgebungsvariable `JWT_SECRET` erzeugt das Backend beim ersten Start einen zufälligen Schlüssel in `backend/data/jwt-secret`. Wer diese Datei löscht, meldet alle Nutzer ab.
- Tests: `.\gradlew.bat test`

## App starten

1. Ordner `My_Application` in Android Studio öffnen.
2. Emulator oder Handy wählen und ▶ Run. Die App spricht das Backend in der Cloud an.

**Gegen das lokale Backend:** In `local.properties` (nicht im Git) eintragen:

```
api.baseUrl=http://127.0.0.1:8080/api/
```

Dann das Backend lokal starten und nach jedem Anstecken des Handys oder Start des Emulators einmal ausführen:

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" reverse tcp:8080 tcp:8080
```

Sind Handy und Emulator gleichzeitig verbunden, den Befehl je Gerät mit `-s <Geräte-ID>` ausführen, `adb devices` zeigt die IDs. Zurück zur Cloud: die Zeile in `local.properties` löschen und ▶ Run.

**Karte und Standort:** Die Kartenbilder kommen von OpenFreeMap aus dem Internet, ohne Netz bleibt die Karte leer. Nach dem Standort fragt die App erst, wenn man „📍 Mein Standort“ oder im Formular „📍 Aktueller Standort“ antippt oder im Timer eine Sportart mit Strecke startet. Im Emulator stellt man den Standort unter **⋮ (Extended Controls) → Location** ein. Unter **Routes** spielt man dort eine Strecke ab, Schritte zählt nur ein echtes Handy.

Unit-Tests der App: `.\gradlew.bat testDebugUnitTest` (im Wurzelordner).

## App auf andere Handys bringen

1. In `local.properties` darf keine Zeile `api.baseUrl=…` aktiv sein, sonst spricht die APK das lokale Backend an.
2. Im Wurzelordner `.\gradlew.bat assembleDebug` ausführen. Die APK liegt danach in `app\build\outputs\apk\debug\app-debug.apk` (etwa 60 MB).
3. Die Datei aufs Handy bringen, z. B. per Mail, Cloud-Speicher, Messenger oder USB-Kabel.
4. Auf dem Handy die Datei öffnen. Android fragt, ob die App, mit der man sie öffnet, Apps installieren darf: erlauben. Warnt Google Play Protect, trotzdem installieren.
5. TouchGrass öffnen und registrieren. Alle Konten liegen in der Cloud, alle sehen dieselbe Karte und dasselbe Leaderboard.

Eine neue Version installiert man genauso über die alte. Kommt sie von einem anderen Rechner, ist sie mit einem anderen Debug-Schlüssel signiert. Dann muss die alte App vorher deinstalliert werden. Die Anmeldung auf dem Handy ist danach weg, die Daten in der Cloud bleiben.

## Roter Code in Android Studio, obwohl der Build klappt

- Android Studio arbeitet mit einem gespeicherten Abbild der Gradle-Dateien. Nach `git pull` oder neuen Bibliotheken ist das veraltet, und Imports werden rot. Abhilfe: **File → Sync Project with Gradle Files** (Elefanten-Symbol oben rechts).
- `backend/` ist ein eigenes Gradle-Projekt und gehört nicht zum Android-Projekt. Zum Bearbeiten den Ordner `backend` in einem zweiten Fenster öffnen (**File → Open → `backend`**), sonst ist dort alles rot.

## Warum PostgreSQL

Die Daten hängen eng zusammen: Aktivitäten gehören zu einer Person und einer Sportart, freigeschaltete Achievements zu einer Person. Wochenziel, Leaderboard und Statistik sind Summen über Wochen und Monate. Dafür ist eine relationale Datenbank mit SQL gemacht. PostgreSQL ist kostenlos und weit verbreitet. Lokal braucht es keine Installation, weil das Backend es mitbringt, und die Tests laufen gegen dasselbe echte PostgreSQL. Für ein PostgreSQL auf einem Server reicht `DB_URL`, der Code bleibt gleich. In der Cloud ist das Neon.

| Alternative | Warum nicht |
|---|---|
| Datenbank in der App (SQLite/Room) | Jedes Handy hätte nur seine eigenen Daten. Karte, Leaderboard und Anmeldung brauchen eine gemeinsame Datenbank. Spräche die App eine Datenbank im Internet direkt an, stünde deren Passwort in der APK. |
| Firebase (Firestore) | Dokumentdatenbank ohne SQL und ohne Joins. Punkte, Wochenziel-Bonus und Leaderboard müssten in der App oder in Cloud Functions laufen, unser Backend fiele weg. Genau das wollen wir selbst bauen und testen. |
| Supabase | Ist selbst PostgreSQL, bringt aber eine fertige API und Anmeldung mit. Auch das ersetzt den Teil, den wir selbst programmieren. |
| TiDB | Spricht MySQL, nicht PostgreSQL. Die Migrationen (`BIGSERIAL`, `TIMESTAMPTZ`) müssten umgeschrieben werden, und die Tests mit dem eingebauten PostgreSQL passten nicht mehr dazu. Die 5 GiB Gratisspeicher brauchen wir nicht: Tausend Aktivitäten belegen weniger als 1 MB. |

## Datenschutz

| Daten | Wozu | Wer sieht sie |
|---|---|---|
| Benutzername | Anmeldung, Leaderboard, öffentliche Marker | alle Nutzer |
| E-Mail | Anmeldung | nur die Person selbst |
| Passwort | Anmeldung, gespeichert nur als BCrypt-Hash | nur das Backend |
| Gewicht | kcal-Schätzung | nur die Person selbst |
| Aktivitäten mit Ort | Kernfunktion | die Person selbst, bei „👥 Freunde“ ihre Freunde, bei „🌎 Öffentlich“ alle |
| Fotos zu Aktivitäten | Anzeige in Details, Verlauf und Karte | wer die Aktivität sehen darf |
| Strecke mit Distanz | Anzeige in Details und Karte, die Distanz auch in Verlauf, Statistik und Achievements | wer die Aktivität sehen darf |
| Schritte | Anzeige in Details und Karte, Statistik und Achievements | wer die Aktivität sehen darf |
| Zwischenspeicher der Aufzeichnung | Punkte und Schritte bis zum Speichern | nur die App auf dem Handy |
| Freundschaften und Anfragen | Freunde-Funktion | die beiden Beteiligten |

- Neue Aktivitäten sind privat. Auf der Karte sehen andere nur öffentliche Aktivitäten, Freunde zusätzlich die mit „👥 Freunde“.
- **Öffentliche Strecken sieht jeder:** Bei „🌎 Öffentlich“ sehen alle Nutzer im Fenster der Karte die ganze Strecke, auch Start und Ziel. Die liegen oft an der eigenen Wohnung. Wer das nicht will, wählt für Aktivitäten mit Strecke „🔒 Privat“ oder „👥 Freunde“.
- Im Leaderboard zählen alle Aktivitäten mit, auch private. Andere sehen dort nur Benutzername und Summe.
- Ort, Gewicht und Fotos sind freiwillig.
- Vor dem Hochladen speichert die App jedes Foto neu und verkleinert größere auf höchstens 512 Pixel. Dabei fallen alle Zusatzdaten weg, auch der Aufnahmeort. Die so gespeicherten Fotos kommen nicht in die Datensicherung von Android. Abmelden leert den Zwischenspeicher der Bilder und löscht Fotos, die noch nicht hochgeladen sind.
- Strecke und Schritte zeichnet die App nur bei Sportarten auf, die dafür vorgesehen sind, und nur mit der nötigen Berechtigung (siehe „Berechtigungen“). Nachgetragene Aktivitäten haben nie Strecke oder Schritte. Wer eine Aktivität löscht, löscht auch ihre Strecke.
- Während der Aufzeichnung liegen Punkte und Schritte in einer Datei in der App, die nicht in die Datensicherung von Android kommt. Die App löscht sie nach dem Speichern, bei „Verwerfen“ und beim Abmelden. Abmelden beendet auch eine laufende Aufzeichnung, der Timer bleibt.
- „Konto löschen“ entfernt das Konto mit allen Aktivitäten samt Fotos und Strecken, Achievements und Freundschaften (Recht auf Löschung). Die Datenbank löscht sie über `ON DELETE CASCADE` mit.
- Das Backend schreibt keine Anfragen ins Log, Passwörter tauchen dort also nicht auf. Der Schlüssel für die Login-Tokens und die Zugangsdaten der Datenbank liegen nicht im Git (siehe „Backend in der Cloud“).
- Backend und Datenbank laufen in Frankfurt bei Render und Neon. Die Verbindungen sind verschlüsselt: App ↔ Render über HTTPS, Render ↔ Neon über SSL.

## Berechtigungen

| Berechtigung | Wozu | Wann fragt die App |
|---|---|---|
| Internet (`INTERNET`) | Backend und Kartenbilder | nie, Android erteilt sie bei der Installation |
| Netzwerk- und WLAN-Status (`ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`) | bringt die Kartenbibliothek MapLibre mit; über den Netzwerkstatus prüfen MapLibre (Kartenbilder) und Coil (Fotos), ob eine Verbindung besteht, den WLAN-Status nutzt kein Code der App | nie, Android erteilt sie bei der Installation |
| Standort, genau oder ungefähr (`ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`) | Ort einer Aktivität, eigener Standort auf der Karte, Strecke (nur mit genauem Standort) | beim Antippen von „📍 Mein Standort“ oder „📍 Aktueller Standort“ und beim Start einer Sportart mit Strecke |
| Körperliche Aktivität (`ACTIVITY_RECOGNITION`) | Schritte zählen | ab Android 10 beim Start einer Sportart mit Schritten, nur wenn das Handy einen Schrittzähler hat |
| Benachrichtigungen (`POST_NOTIFICATIONS`) | Benachrichtigung „TouchGrass zeichnet auf“ während der Aufzeichnung | ab Android 13 beim Start einer Sportart mit Strecke oder Schritten |
| Dienst im Vordergrund (`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_LOCATION`, `FOREGROUND_SERVICE_HEALTH`) | Strecke und Schritte auch bei ausgeschaltetem Bildschirm aufzeichnen | nie, Android erteilt sie bei der Installation |

Den Standort im Hintergrund (`ACCESS_BACKGROUND_LOCATION`) braucht TouchGrass nicht, weil die Aufzeichnung nur aus der geöffneten App startet. Für Fotos braucht die App weder Kamera- noch Speicherberechtigung.

## Bewusste Grenzen

- **kcal sind geschätzt:** MET-Wert der Sportart × Gewicht in kg × Dauer in Stunden. Ohne Gewicht rechnet das Backend mit 70 kg. Die App zeigt deshalb immer „~“ vor den kcal.
- **Keine Plausibilitätsprüfung:** Wer unrealistische Zeiten einträgt, steigt im Leaderboard.
- **Logout gilt nur für dieses Handy:** Die App löscht ihren Login-Token. Der Token selbst bleibt bis zu 30 Tage gültig und lässt sich nicht vorzeitig sperren.
- **Kaltstart:** Der kostenlose Server bei Render schläft nach 15 Minuten ohne Anfrage ein. Die erste Anfrage danach dauert etwa eine Minute.
- **HTTP nur lokal:** In der Cloud läuft alles über HTTPS. Klartext-HTTP erlaubt nur der Debug-Build, für das lokale Backend.
- **Ohne Server geht fast nichts:** Auf dem Handy liegen nur Login-Token, Timer, die laufende Aufzeichnung von Strecke und Schritten, Fotos bis zum Hochladen und der Zwischenspeicher der Bilder. Timer und Aufzeichnung laufen auch ohne Netz, alles andere braucht das Backend.
- **Keine Benachrichtigung bei Anfragen:** Eine Freundschaftsanfrage sieht man erst im Profil unter „👥 Freunde“.
- **Fotos werden nicht inhaltlich geprüft:** Das Backend prüft nur Format, Dateigröße und Seitenlänge. Was ein Foto zeigt, prüft niemand, auch nicht bei „🌎 Öffentlich“.
- **Keine Obergrenze für Fotos pro Konto:** Ein Konto kann beliebig viele Aktivitäten mit Foto anlegen. Rund 5.000 Fotos zu je 200 KB füllen die 1 GB bei Neon. Danach scheitert dort für alle Konten jedes Speichern, das mehr Platz braucht.
- **Fotos auf dem Handy nur bis zum Abmelden:** Ein Foto, das nach einem Netz- oder Serverfehler auf „Foto erneut hochladen“ wartet, bleibt als Datei in der App, ebenso ein Foto aus einem Formular, das man ohne Speichern mit „← Zurück“ verlässt oder wegwischt. Abmelden löscht beide, auch durch „Konto löschen“. Ein Foto aus der Kamera ist dann weg, denn TouchGrass legt es nicht in der Galerie ab. Die Details zeigen ein wartendes Foto nicht an, „Foto entfernen“ betrifft nur das Foto auf dem Server.
- **Formular beim Speichern verlassen:** Verlässt man das Formular während „Speichern …“, auch mit „Verwerfen“, oder wischt die App weg, kann die Aktivität trotzdem gespeichert sein, aber ohne Foto und ohne „Foto erneut hochladen“.
- **Lücken in der Strecke:** Beendet Android den Dienst der Aufzeichnung, etwa nach einem Neustart des Handys oder bei Akku „Eingeschränkt“, startet TouchGrass ihn erst beim nächsten Öffnen der App neu, solange der Timer läuft und nicht pausiert ist. Bis dahin fehlen Punkte, die Strecke hat eine Lücke. Schon gezählte Schritte bleiben, nach einem Neustart des Handys zählt die App ab dem neuen Stand des Schrittzählers weiter. Auf Akku „Eingeschränkt“ weist TouchGrass nicht hin. Bei Samsung hilft: Einstellungen → Apps → TouchGrass → Akku → „Nicht eingeschränkt“.
- **Strecke nur mit genauem Standort:** Ist nur der ungefähre Standort erlaubt, zeichnet TouchGrass keine Strecke auf, unter dem Timer steht „Ohne genauen Standort keine Strecke.“ Ist der Standort am Handy ganz ausgeschaltet, entsteht ebenfalls keine Strecke, dann ohne Hinweis.
- **Energiesparmodus macht die Strecke ungenau:** Schaltet der Energiesparmodus von Android den Standort bei ausgeschaltetem Bildschirm ab oder drosselt ihn, fehlen in dieser Zeit genaue Punkte, und von der Strecke kann nur eine Gerade bleiben. Bei einer Aufzeichnung mit Strecke zeigt der Timer dann ein Popup: „Im Energiesparmodus wird die Strecke ungenau, solange der Bildschirm aus ist. Schalte den Energiesparmodus für eine genaue Strecke aus.“ Es erscheint und verschwindet sofort, wenn man den Energiesparmodus umstellt, auch über die Schnellleiste. Nach „OK“ bleibt es weg, bis der Energiesparmodus neu eingeschaltet wird oder eine neue Aufzeichnung startet. Auf Android 8 zeigt TouchGrass es bei jedem Energiesparmodus. Für eine genaue Strecke den Energiesparmodus ausschalten. Den Empfänger für Umstellungen des Energiesparmodus und die Abfrage des `PowerManager` prüft kein automatischer Test, sondern ein Prüfpunkt in `docs/testcheckliste.md`.
- **Strecke so genau wie der Standort:** Punkte mit mehr als 10 m Ungenauigkeit fallen weg. Zwischen hohen Häusern, unter Bäumen oder kurz nach dem Start fehlen deshalb manchmal Punkte, und die Linie schneidet Ecken ab. Unterschätzt Android die Ungenauigkeit, bleibt ein Punkt neben dem Weg trotzdem drin. So kann die Strecke am Start einen kurzen falschen Strich haben: Bei einer Messung mit reinen GPS-Punkten zum Vergleich lagen die ersten drei Punkte, die TouchGrass behielt, 20 bis 29 m daneben, obwohl Android sie mit höchstens 10 m Ungenauigkeit meldete. Ab etwa 30 Sekunden nach dem Start lagen die Punkte weniger als 2 m daneben.
- **Langes Stehen erhöht die Distanz:** Steht man lange still, wandern die Punkte um einige Meter, und jeder Sprung über 5 m zählt mit. Bei derselben Messung speicherte TouchGrass 306 m, laut der Geschwindigkeit, die das GPS meldete, waren es etwa 160 m.
- **Schritte nur mit Schrittzähler:** Hat ein Handy keinen Schrittzähler-Sensor, gibt es dort keine Schritte, unter dem Timer steht „Dieses Handy hat keinen Schrittzähler.“
- **Höchstens 20.000 Punkte je Strecke:** Bei einem Punkt alle 5 Sekunden reicht das für über 27 Stunden, also für jede Dauer, die das Backend annimmt. Danach kommen keine Punkte mehr dazu, die Schritte zählen weiter.
- **Anmeldung läuft während der Aufzeichnung ab:** Die Anmeldung gilt 30 Tage und wird nicht verlängert. Läuft sie während einer Aufzeichnung ab, meldet die nächste Anfrage die App ab, und wie bei jedem Abmelden sind Strecke und Schritte gelöscht. Der Timer bleibt, nach dem neuen Anmelden lässt sich die Aktivität mit der Dauer speichern.
- **Keine Obergrenze für Strecken pro Konto:** Wie bei den Fotos kann ein Konto beliebig viele Aktivitäten mit Strecke anlegen. Rund 1.000 absichtlich aufgeblähte Strecken mit je 20.000 Punkten in voller Genauigkeit (rund 1 MB je Strecke, aus der App höchstens rund 0,5 MB) füllen die 1 GB bei Neon. Danach scheitert für alle Konten jedes Speichern, das mehr Platz braucht.
- **Keine Größengrenze beim Anlegen:** Das Backend liest eine neue Aktivität ganz ein und prüft die 20.000 Punkte erst danach. Eine einzige manipulierte Anfrage von rund 10 MB belegt dabei über 200 MB der 256 MB Arbeitsspeicher, die das Backend bei Render für seine Daten hat. Solange sie läuft, scheitern andere Anfragen, mehrere kleinere gleichzeitig wirken genauso. Die App schickt höchstens rund 0,5 MB.
