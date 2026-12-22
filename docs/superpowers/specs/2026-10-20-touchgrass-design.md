# TouchGrass – Entwurf

Sport-App für ein Berufsschulprojekt (zwei Azubis, 1–3 Monate). Android-App plus eigenes REST-Backend.

## 1. Ziel und Umfang

**MVP (fester Umfang)**

- Benutzerkonto: Registrieren, Login, Logout, Profil, Passwort ändern, Konto löschen
- Aktivität erfassen per Start/Stopp-Timer oder von Hand nachgetragen, mit geschätzten kcal
- Karte mit eigenen und öffentlichen Aktivitäten
- Verlauf mit Filtern
- Achievements
- Wochenziel und Streak
- Leaderboard (Punkte, Minuten)
- Statistiken mit Diagrammen

**Erweiterung Freunde** (eigener Entwurf: `2026-11-02-freunde-design.md`)

- Freundschaftsanfragen per Benutzername
- Sichtbarkeit „👥 Freunde“ für Aktivitäten
- Leaderboard unter Freunden

**Erweiterung Fotos** (eigener Entwurf: `2026-11-18-fotos-design.md`)

- Ein Foto pro Aktivität aus der Galerie oder mit der Kamera, beim Anlegen oder später in den Details
- Anzeige in den Details, im Verlauf und auf der Karte für alle, die die Aktivität sehen dürfen

**Erweiterung Strecke und Schritte** (kein eigener Entwurf, Details in diesem Entwurf und im Plan `docs/superpowers/plans/2026-12-01-m9-strecke-schritte.md`; zum Hinweis auf den Energiesparmodus eigener Entwurf: `2026-12-09-hinweis-energiesparmodus-design.md`)

- Der Timer zeichnet je nach Sportart die Strecke per GPS und die Schritte per Schrittzähler auf, auch bei ausgeschaltetem Bildschirm
- Distanz und Schritte in Timer, Formular, Details, Karte und Statistik, die Distanz auch im Verlauf, dazu vier Achievements
- Die Strecke sieht, wer die Aktivität sehen darf: in den eigenen Details und im Fenster der Karte

**Nicht geplant:** Höhenmeter, Navigation/Routenplanung, Offline-Betrieb, Tempo (min/km), Strecke nachträglich hinzufügen, kürzen oder bearbeiten, GPX-Import, Live-Karte während der Aufzeichnung, Health Connect, Google-Play-Dienste, weitere Akku-Hinweise in der App.

## 2. Architektur

```
 Android-App (app/)                     Backend (backend/)                eingebettet
┌──────────────────────┐   HTTP/JSON   ┌───────────────────────────┐    ┌────────────┐
│ Screen (Compose)     │   + JWT       │ Routes   (nur HTTP)       │    │ PostgreSQL │
│   ↕                  │ ────────────► │   ↓                       │    │ (Port 5433)│
│ ViewModel (StateFlow)│               │ Services (Geschäftslogik) │    │            │
│   ↕                  │ ◄──────────── │   ↓                       │    │            │
│ ApiClient (Retrofit) │               │ Repositories (Exposed)  ──┼──► │            │
└──────────────────────┘               └───────────────────────────┘    └────────────┘
```

Grundsatz: Die App ist nur für Darstellung und Bedienung zuständig. Geschäftslogik und Daten liegen im Backend, das die einzige Wahrheit ist.

### Repository-Struktur

Ein Repo mit zwei unabhängigen Gradle-Projekten:

```
My_Application/
├── app/                 Android-App
├── backend/             Ktor-Backend, eigener Gradle-Build
│   └── data/            lokale Daten (PostgreSQL, Secret), nicht im Git
├── docs/api.md          API-Vertrag zwischen App und Backend
└── README.md            Starten von Backend und App
```

Die JSON-Datenklassen existieren in App und Backend je einmal. Verbindlich ist `docs/api.md`.

### Android-App

| Thema | Entscheidung |
|---|---|
| Sprache/UI | Kotlin, Jetpack Compose, Material 3 |
| Paket / Name | `de.touchgrass`, App-Name „TouchGrass“ |
| Navigation | Navigation Compose, Bottom-Bar mit 4 Tabs |
| Zustand | Ein ViewModel je Screen, Zustand als `StateFlow`; Übersicht und Unterseiten der Einstellungen teilen sich eines |
| Abhängigkeiten | Kein DI-Framework, ein `AppContainer` erzeugt OkHttp-Client, API-Client, Bildlader, `TokenStore`, `TimerStore`, `TrackStore` und `Recorder` einmal |
| HTTP | Retrofit + kotlinx.serialization, ein OkHttp-Interceptor setzt `Authorization: Bearer <JWT>` |
| Laden | Braucht ein Screen mehrere Antworten, stellt er die Anfragen gleichzeitig. Die Sportarten holt die App einmal pro Start und behält sie im Speicher, eine neue Sportart und geänderte Kennzeichen für Strecke und Schritte erscheinen also nach dem nächsten Start |
| Lokale Daten | DataStore nur für Token und Timer-Zustand, keine lokale Datenbank. Als Datei in der App liegen Fotos bis zum erfolgreichen Hochladen und die laufende Aufzeichnung von Strecke und Schritten bis zum Speichern |
| Karte | MapLibre Compose mit OpenFreeMap-Style (OSM-Daten, kostenlos, kein API-Key), auch für die Strecke |
| Diagramme | Vico |
| Bilder | Coil 3.3.0 über den OkHttp-Client der App, damit das Login mitgeht |
| Aufzeichnung | Foreground Service mit dem `LocationManager` und dem Schrittzähler (`Sensor.TYPE_STEP_COUNTER`) von Android, ohne Google-Play-Dienste und ohne weitere Bibliothek |
| Netzwerk | Klartext-HTTP nur im Debug-Build über eine Network Security Config erlaubt |

Hinweis: osmdroid ist seit November 2024 archiviert und wird deshalb nicht verwendet. MapLibre Compose ist eine 0.x-Version, die API kann sich ändern. Die Version wird fest gepinnt. Coil bleibt bei 3.3.0, neuere Versionen brauchen ein neueres Kotlin als die 2.2.10 der App.

### Backend

| Thema | Entscheidung |
|---|---|
| Framework | Ktor (Netty) |
| JSON | ContentNegotiation + kotlinx.serialization |
| Auth | Ktor JWT-Plugin, Token 30 Tage gültig |
| Passwörter | BCrypt |
| Fehler | StatusPages, einheitliches Fehlerformat (siehe Abschnitt 5) |
| Datenbank | PostgreSQL, Zugriff über Exposed (DSL), Connection-Pool HikariCP |
| PostgreSQL lokal | Eingebettet über zonky embedded-postgres: Das Backend startet beim Hochfahren selbst ein echtes PostgreSQL, keine Installation und kein Docker nötig |
| Schema | Flyway-Migrationen als SQL-Dateien |
| Schichten | `routes/` (HTTP) → `services/` (Regeln) → `repositories/` (DB) |
| Rechenlogik | Reine Funktionen ohne DB-Zugriff (`logic/`), damit sie einfach testbar sind |
| Zeitzone | Alle Tages- und Wochenberechnungen in `Europe/Berlin`, Woche = Montag 00:00 bis Sonntag 24:00 |

### Betrieb

**In der Cloud**

- Das Backend läuft als Docker-Dienst bei Render, die Datenbank bei Neon. Beide stehen in Frankfurt und nutzen die kostenlose Stufe.
- Die Einstellungen für Render stehen in `render.yaml` im Repo (Blueprint): Dienst `touchgrass-backend`, Ordner `backend`, Dockerfile, Region Frankfurt, Health-Check `/api/health`. Render baut nach jedem Push auf `master` neu, aber nur, wenn sich in `backend/` etwas geändert hat. `/api/health` nennt den Commit, der gerade läuft.
- Für Neon trägt man bei Render einmal `DB_URL` ein: die Zeile, die Neon unter **Connect** zeigt, samt Benutzer und Passwort. `JWT_SECRET` erzeugt Render selbst. Nichts davon liegt im Git.
- Flyway legt beim ersten Start das Schema samt Startdaten an. Lokale Konten und Aktivitäten ziehen nicht mit um.
- Die App spricht in allen Builds `https://touchgrass-backend-pfz7.onrender.com/api/` an. HTTPS stellt Render bereit.
- Neue Felder der API kommen zuerst mit dem Backend in die Cloud, danach die App auf die Handys: Ein altes Backend lehnt unbekannte Felder mit 400 „Ungültige Anfrage.“ ab, eine alte App ignoriert neue Felder.
- Grenzen der kostenlosen Stufe:
  - Render: 512 MB RAM, 0,1 CPU. Nach 15 Minuten ohne Anfrage schläft der Dienst ein, das Aufwachen dauert etwa eine Minute. Dateien im Container gehen bei jedem Neustart verloren, deshalb kommen Schlüssel und Daten nur aus Umgebungsvariablen und Datenbank.
  - Neon: 1 GB Speicher und 100 Rechenstunden (CU-Stunden) im Monat. Nach 5 Minuten ohne Abfrage schläft die Datenbank ein und wacht in unter einer Sekunde wieder auf.
- Kaltstart: Die App wartet bis zu 2 Minuten auf eine Antwort. Dauert das Laden länger als 5 Sekunden, steht unter dem Ladekreis „Der Server wacht gerade auf, das kann bis zu einer Minute dauern.“
- Der Dienst wird nicht durch regelmäßige Anfragen wachgehalten. Sonst bliebe auch die Datenbank wach, und die Rechenstunden von Neon wären nach gut zwei Wochen verbraucht.

**Lokal zum Entwickeln**

- `.\gradlew.bat run` im Ordner `backend` startet das Backend auf Port 8080 und dabei ein eingebettetes PostgreSQL auf Port 5433. Aus dem Hauptordner gestartet findet Gradle den Task `run` nicht, weil dort das Android-Projekt liegt.
- Die Datenbank liegt in `backend/data/postgres/` und bleibt zwischen Starts erhalten.
- Wurde das Backend hart beendet (Terminal geschlossen, Stopp in der IDE), läuft PostgreSQL noch weiter. Das Backend beendet diesen Rest beim nächsten Start selbst.
- Ist `DB_URL` gesetzt, verbindet sich das Backend stattdessen mit diesem PostgreSQL. `DB_URL` ist entweder eine Zeile wie bei Neon (`postgresql://Benutzer:Passwort@Host/Datenbank`) oder eine JDBC-Adresse mit `DB_USER` und `DB_PASSWORD`. Der Code bleibt gleich.
- Soll die App das lokale Backend nutzen, steht in `local.properties` `api.baseUrl=http://127.0.0.1:8080/api/`, und nach dem Anstecken des Handys oder dem Start des Emulators leitet `adb reverse tcp:8080 tcp:8080` den Port weiter. Klartext-HTTP erlaubt nur der Debug-Build.
- Gradle braucht ein JDK ≥ 17. Genutzt wird das JDK von Android Studio (`C:\Program Files\Android\Android Studio\jbr`) über `JAVA_HOME`.

## 3. Datenmodell

```
users
├─ id             BIGSERIAL PK
├─ username       VARCHAR(20) UNIQUE
├─ email          VARCHAR(254) UNIQUE
├─ password_hash  VARCHAR
├─ weight_kg      NUMERIC(5,1) NULL
├─ goal_type      VARCHAR  MINUTES | ACTIVITIES | KCAL   (Standard: MINUTES)
├─ goal_target    INT                                    (Standard: 150)
└─ created_at     TIMESTAMPTZ

sport_types                       (per Flyway befüllt)
├─ code          VARCHAR PK
├─ name          VARCHAR
├─ emoji         VARCHAR
├─ met           NUMERIC(4,1)
├─ tracks_route  BOOLEAN  (zeichnet die Strecke auf, Standard: FALSE)
└─ counts_steps  BOOLEAN  (zählt die Schritte, Standard: FALSE)

activities
├─ id             BIGSERIAL PK
├─ user_id        FK → users ON DELETE CASCADE
├─ sport_code     FK → sport_types
├─ started_at     TIMESTAMPTZ
├─ duration_min   INT  (1–1440)
├─ calories_kcal  INT  (beim Anlegen berechnet)
├─ points         INT  (beim Anlegen berechnet)
├─ goal_bonus     BOOLEAN  (hat diese Aktivität den Wochenziel-Bonus bekommen?)
├─ latitude       DOUBLE PRECISION NULL
├─ longitude      DOUBLE PRECISION NULL   (beide gesetzt oder beide NULL)
├─ description    VARCHAR(500) NULL
├─ visibility     VARCHAR  PRIVATE | FRIENDS | PUBLIC   (Standard: PRIVATE)
├─ created_at     TIMESTAMPTZ
├─ photo_version  BIGINT NULL  (Nummer aus der Sequenz photo_versions, NULL ohne Foto)
├─ distance_m     INT NULL  (Distanz der Strecke in Metern, NULL ohne Strecke)
└─ steps          INT NULL  (NULL ohne Schritte)

achievements                      (per Flyway befüllt)
├─ code         VARCHAR PK
├─ name         VARCHAR
├─ description  VARCHAR
├─ emoji        VARCHAR
├─ requirement  VARCHAR  TOTAL_ACTIVITIES | TOTAL_MINUTES | TOTAL_KCAL | SPORT_ACTIVITIES | STREAK_DAYS | TOTAL_DISTANCE_KM | TOTAL_STEPS
├─ threshold    INT
└─ sport_code   FK → sport_types NULL  (nur bei SPORT_ACTIVITIES)

user_achievements
├─ user_id           FK → users ON DELETE CASCADE
├─ achievement_code  FK → achievements
├─ unlocked_at       TIMESTAMPTZ
└─ PK (user_id, achievement_code)

friendships
├─ requester_id  FK → users ON DELETE CASCADE
├─ addressee_id  FK → users ON DELETE CASCADE
├─ status        VARCHAR  PENDING | ACCEPTED
├─ created_at    TIMESTAMPTZ
└─ PK (requester_id, addressee_id), je Paar nur eine Zeile

activity_photos
├─ activity_id  PK, FK → activities ON DELETE CASCADE
└─ image        BYTEA  (JPEG, höchstens 512 Pixel und 200 KB)

activity_routes
├─ activity_id  PK, FK → activities ON DELETE CASCADE
└─ segments     TEXT  (JSON [[[lat, lon], …], …], ein neuer Abschnitt nach jeder Pause und nach jedem Neustart der Aufzeichnung)
```

### Startdaten

| code | Name | Emoji | MET |
|---|---|---|---|
| WALKING | Gehen | 🚶 | 3,5 |
| RUNNING | Joggen | 🏃 | 8,0 |
| CYCLING | Radfahren | 🚴 | 7,0 |
| SWIMMING | Schwimmen | 🏊 | 6,0 |
| FOOTBALL | Fußball | ⚽ | 7,0 |
| BASKETBALL | Basketball | 🏀 | 6,5 |
| HIKING | Wandern | 🥾 | 5,0 |
| STRENGTH | Krafttraining | 🏋️ | 5,0 |
| BADMINTON | Badminton | 🏸 | 5,5 |
| GOLFING | Golf | ⛳ | 4,5 |
| HOCKEY | Hockey | 🏑 | 8,0 |
| BASEBALL | Baseball | ⚾ | 5,0 |
| BOXING | Boxen | 🥊 | 6,6 |
| CLIMBING | Klettern | 🧗 | 7,3 |
| DIVING | Tauchen | 🤿 | 5,0 |
| FISHING | Angeln | 🎣 | 3,7 |
| HORSE_RIDING | Reiten | 🏇 | 5,5 |
| MARTIAL_ARTS | Kampfsport | 🥋 | 10,0 |
| ROWING | Rudern | 🚣 | 5,9 |
| SKIING | Skifahren | ⛷️ | 7,8 |
| SURFING | Surfen | 🏄 | 5,0 |
| TABLE_TENNIS | Tischtennis | 🏓 | 4,0 |
| TENNIS | Tennis | 🎾 | 5,0 |
| VOLLEYBALL | Volleyball | 🏐 | 6,5 |
| YOGA | Yoga | 🧘 | 2,5 |

Strecke und Schritte (`tracks_route`, `counts_steps`) zeichnen Gehen, Joggen, Wandern und Golf auf, nur die Strecke Radfahren, Reiten, Rudern und Skifahren, die übrigen 17 Sportarten nichts.

| code | Name | Regel |
|---|---|---|
| FIRST_ACTIVITY | 🥉 Erste Schritte | TOTAL_ACTIVITIES ≥ 1 |
| KCAL_1000 | 🔥 Feuer und Flamme | TOTAL_KCAL ≥ 1000 |
| RUNNER_10 | 🏃 Läufer | SPORT_ACTIVITIES (RUNNING) ≥ 10 |
| MINUTES_500 | ⏱️ Ausdauer | TOTAL_MINUTES ≥ 500 |
| STREAK_7 | 🌟 Sportwoche | STREAK_DAYS ≥ 7 |
| MARATHON | 🏆 Marathon | TOTAL_MINUTES ≥ 2520 (42 h) |
| DISTANCE_10 | 🗺️ Unterwegs | TOTAL_DISTANCE_KM ≥ 10 |
| DISTANCE_100 | 🛣️ Hundert Kilometer | TOTAL_DISTANCE_KM ≥ 100 |
| STEPS_10000 | 👟 Zehntausend Schritte | TOTAL_STEPS ≥ 10000 |
| STEPS_100000 | 🦶 Hunderttausend Schritte | TOTAL_STEPS ≥ 100000 |

### Entscheidungen

- Sportarten und Achievements liegen in der Datenbank. Eine neue Sportart oder ein neues Achievement mit einem der sieben Regeltypen ist eine SQL-Zeile in einer neuen Flyway-Migration und braucht weder Code-Änderung noch App-Update. Dasselbe gilt dafür, welche Sportart Strecke oder Schritte aufzeichnet. Eine schon eingespielte Migration wird nie geändert: Flyway bemerkt die Änderung und das Backend startet nicht mehr.
- kcal und Punkte werden beim Anlegen gespeichert. Ändert jemand später sein Gewicht, bleiben alte Aktivitäten unverändert.
- Der Standort ist optional (Datensparsamkeit). Aktivitäten ohne Standort erscheinen nicht auf der Karte.
- Ein freigeschaltetes Achievement bleibt, auch wenn die auslösende Aktivität gelöscht wird.
- Aktivitäten werden nicht bearbeitet, nur angelegt und gelöscht. Nur das Foto lässt sich nach dem Speichern noch hinzufügen, ändern und entfernen. Strecke und Schritte gehen nur beim Anlegen mit und lassen sich danach nicht ändern.
- Fotos liegen in der Datenbank, nicht in einem Ordner auf dem Server, weil Render dessen Inhalt bei jedem Neustart und Deploy löscht. Ein Foto hat meist um 60 KB, höchstens 200 KB. In die 1 GB bei Neon passen damit etwa 15.000 Fotos, im ungünstigsten Fall über 5.000.
- `photo_version` steht in `activities`, deshalb laden Verlauf, Karte, Statistik und Erfolge nie Bilddaten. Hochladen schreibt Bild und neue Nummer aus der Sequenz `photo_versions` in einer Transaktion, Entfernen löscht das Bild aus `activity_photos` und setzt die Spalte auf NULL. Die Nummer wiederholt sich also nie, auch nicht nach Entfernen und erneutem Hochladen.
- Die Strecke liegt als JSON-Text in `activity_routes`, eine Zeile je Aktivität statt einer Zeile je Punkt. Das ist rund fünfmal kleiner, etwa 20 Byte je Punkt, und braucht nur einen Lesezugriff je Aktivität. Das Backend speichert Aktivität und Strecke in einer Transaktion. `distance_m` steht in `activities`, deshalb laden Verlauf, Karte, Statistik und Erfolge nie Punkte.

## 4. Geschäftslogik (Backend)

Alle Regeln sind reine Funktionen in `logic/`.

### kcal-Schätzung

```
kcal = round(MET × Gewicht_kg × Dauer_min / 60)
```

- Ist kein Gewicht hinterlegt, wird mit 70 kg gerechnet. Die App weist dann darauf hin, dass ein eingetragenes Gewicht die Schätzung genauer macht.
- Die App zeigt den Wert immer als Schätzung an: „~480 kcal“.

### Punkte

Die Punkte werden beim Anlegen einer Aktivität berechnet:

| Regel | Punkte |
|---|---|
| je Minute | +1 |
| Aktivität abgeschlossen | +10 |
| erste Aktivität dieser Sportart für diese Person | +20 |
| Wochenziel wird mit dieser Aktivität erreicht | +50 |

Wochenziel-Bonus: Maßgeblich ist die Woche von `started_at`. Den Bonus gibt es, wenn der Fortschritt dieser Woche vor der Aktivität unter dem Ziel lag, danach mindestens beim Ziel liegt und in dieser Woche noch keine Aktivität `goal_bonus = true` hat. So bringt mehrfaches Hochsetzen des Ziels keinen zweiten Bonus.

Die Antwort auf `POST /activities` enthält die Aufschlüsselung (Minuten, Aktivität, neue Sportart, Wochenziel).

Strecke und Schritte ändern weder Punkte noch kcal, Wochenziel oder Leaderboard. Sie zählen nur für Statistik und Achievements.

### Distanz

- Das Backend rechnet die Distanz beim Anlegen aus den Punkten der Strecke und speichert sie in `distance_m`: Summe der Abstände aufeinanderfolgender Punkte nach der Haversine-Formel mit Erdradius 6.371.000 m, Abschnitte werden nicht verbunden, mit `Math.round` auf ganze Meter gerundet.
- Die App rechnet die Live-Distanz im Timer mit derselben Formel.

### Achievements

Nach jeder neuen Aktivität:

1. `UserStats` ermitteln: Anzahl Aktivitäten, Summe Minuten, Summe kcal, Anzahl je Sportart, längste Serie, Summe der Distanz in ganzen Kilometern (abgerundet) und Summe der Schritte. Aktivitäten ohne Strecke oder Schritte zählen dabei 0.
2. Jedes noch nicht freigeschaltete Achievement gegen seine Regel prüfen (`Wert ≥ threshold`).
3. Neu erfüllte in `user_achievements` eintragen und in der Antwort zurückgeben.

Für `GET /achievements` liefert dieselbe Auswertung auch den Fortschritt gesperrter Achievements, z. B. 7/10.

### Anlegen als Transaktion

Aktivität, Punkte und neue Achievements werden in einer Transaktion gespeichert: Scheitert ein Schritt, bleibt nichts gespeichert. Die Transaktion sperrt zuerst die Zeile der Person (`SELECT … FOR UPDATE`, Isolationsstufe READ COMMITTED). Ein gleichzeitiges zweites Anlegen derselben Person wartet und sieht danach die erste Aktivität, damit Sportart- und Wochenziel-Bonus nicht doppelt vergeben werden.

### Streak

- Grundlage ist die Menge der Kalendertage (Europe/Berlin), an denen die Person mindestens eine Aktivität hat.
- **Aktuelle Serie:** aufeinanderfolgende Tage bis heute. War heute noch keine Aktivität, wird ab gestern gezählt, damit die Serie erst nach Mitternacht reißt.
- **Längste Serie:** längste Folge aufeinanderfolgender Tage überhaupt. Nachgetragene Aktivitäten zählen mit. Sie ist der Wert für `STREAK_DAYS`.

### Wochenziel

Der aktuelle Wert ist die Summe der Minuten, die Anzahl der Aktivitäten oder die Summe der kcal in der laufenden Woche, je nach `goal_type`.

### Leaderboard

- Zeitraum: laufende Woche oder laufender Monat
- Wertung: Summe `points` oder Summe `duration_min`. kcal wird bewusst nicht gewertet, weil sonst das Körpergewicht entscheidet.
- Auswahl: alle Personen oder nur die eigene Person und ihre Freunde.
- Es erscheinen alle Personen mit mindestens einer Aktivität im Zeitraum.
- Ausgegeben werden die Top 50 und der eigene Platz. Gleicher Wert bedeutet gleichen Rang (1, 2, 2, 4).

### Statistiken

| Kennzahl | Zeitraum |
|---|---|
| Zusammenfassung: Anzahl, Minuten, kcal | laufende Woche |
| Minuten pro Woche | letzte 8 Wochen |
| Kilometer pro Woche (aus `distance_m`) | dieselben 8 Wochen |
| Schritte pro Woche | dieselben 8 Wochen |
| Aktivitäten je Sportart | gesamt |
| kcal pro Monat | letzte 6 Monate |

### Bewusste Grenzen (für die Doku)

- Eingaben werden nicht auf Plausibilität geprüft. Wer unrealistische Zeiten einträgt, steigt im Leaderboard.
- JWTs lassen sich nicht vorzeitig sperren. Logout löscht nur den Token in der App.
- Fotos werden nicht inhaltlich geprüft, nur Format, Dateigröße und Seitenlänge.
- Die Zahl der Fotos ist nicht begrenzt, auch nicht je Konto. Ein einzelnes Konto kann mit rund 5.000 Fotos zu je 200 KB die 1 GB bei Neon füllen. Danach scheitert dort für alle Konten jedes Speichern, das mehr Platz braucht.
- Fotos auf dem Handy bleiben nur bis zum Abmelden: ein Foto, das noch auf das Hochladen wartet, und eines aus einem Formular, das ohne Speichern verlassen wird. Ein Foto aus der Kamera legt die App nicht in der Galerie ab, nach dem Abmelden ist es also weg.
- Wird das Formular während des Speicherns verlassen, auch mit „Verwerfen“, oder die App weggewischt, kann die Aktivität trotzdem gespeichert sein, aber ohne Foto und ohne „Foto erneut hochladen“.
- Beendet Android den Dienst der Aufzeichnung, etwa nach einem Neustart des Handys oder bei Akku „Eingeschränkt“, startet ihn die App erst beim nächsten Öffnen neu. Die Strecke hat dann eine Lücke, gezählte Schritte bleiben. Auf Akku „Eingeschränkt“ weist die App nicht hin. Bei Samsung hilft Einstellungen → Apps → TouchGrass → Akku → „Nicht eingeschränkt“.
- Ohne genauen Standort entsteht keine Strecke. Ist der Standort am Handy ausgeschaltet, entsteht ebenfalls keine, dann ohne Hinweis.
- Die Strecke ist nur so genau wie der Standort des Handys. Punkte mit mehr als 10 m Ungenauigkeit fallen weg; zwischen hohen Häusern, unter Bäumen oder kurz nach dem Start fehlen deshalb manchmal Punkte, und die Linie schneidet Ecken ab. Unterschätzt Android die Ungenauigkeit, bleibt ein Punkt neben dem Weg trotzdem drin. So kann die Strecke am Start einen kurzen falschen Strich haben: Bei einer Messung mit reinen GPS-Punkten zum Vergleich lagen die ersten drei Punkte, die der Filter behielt, 20 bis 29 m daneben, obwohl `FUSED_PROVIDER` sie mit höchstens 10 m Ungenauigkeit meldete. Ab etwa 30 Sekunden nach dem Start lagen die Punkte weniger als 2 m daneben.
- Langes Stehen erhöht die Distanz, weil die Punkte um einige Meter wandern und jeder Sprung über 5 m zählt. Bei derselben Messung speicherte die App 306 m, laut der Geschwindigkeit, die das GPS meldete, waren es etwa 160 m.
- Den Empfänger für Umstellungen des Energiesparmodus und die Abfrage des `PowerManager` prüft kein automatischer Test, dafür gibt es einen Prüfpunkt in der Test-Checkliste.
- Ohne Schrittzähler-Sensor gibt es keine Schritte.
- Eine Strecke hat höchstens 20.000 Punkte. Bei einem Punkt alle 5 Sekunden reicht das für über 27 Stunden, mehr als die 1440 Minuten, die das Backend annimmt.
- Die App weist nicht eigens darauf hin, dass bei öffentlichen Aktivitäten alle die Strecke sehen (siehe Abschnitt 7).
- Die Anmeldung gilt 30 Tage und wird nicht verlängert. Läuft sie während einer Aufzeichnung ab, meldet die nächste Anfrage die App ab, und wie bei jedem Abmelden sind Strecke und Schritte gelöscht. Der Timer bleibt, nach dem neuen Anmelden lässt sich die Aktivität mit der Dauer speichern.
- Wie bei den Fotos kann ein Konto beliebig viele Aktivitäten mit Strecke anlegen. Rund 1.000 absichtlich aufgeblähte Strecken mit je 20.000 Punkten in voller Genauigkeit (rund 1 MB je Strecke, aus der App höchstens rund 0,5 MB) füllen die 1 GB bei Neon. Danach scheitert für alle Konten jedes Speichern, das mehr Platz braucht.
- Das Backend liest eine neue Aktivität ganz ein und prüft die 20.000 Punkte erst danach. Eine einzige manipulierte Anfrage von rund 10 MB belegt dabei über 200 MB der 256 MB Arbeitsspeicher, die das Backend bei Render für seine Daten hat. Solange sie läuft, scheitern andere Anfragen, mehrere kleinere gleichzeitig wirken genauso. Die App schickt höchstens rund 0,5 MB.

## 5. REST-API

Basis-Pfad `/api`, JSON. Außer `/auth/*` brauchen alle Aufrufe `Authorization: Bearer <JWT>`. Die Details mit Beispiel-JSON stehen in `docs/api.md`, das in M0 entsteht.

### Konto

| Methode | Pfad | Zweck |
|---|---|---|
| POST | `/auth/register` | Konto anlegen (`username`, `email`, `password`), liefert `token` + `user` |
| POST | `/auth/login` | `login` (Benutzername oder E-Mail) + `password`, liefert `token` + `user` |
| GET | `/me` | Eigenes Profil inkl. Gewicht und Wochenziel |
| PATCH | `/me` | `weightKg`, `goalType`, `goalTarget` ändern |
| PUT | `/me/password` | `oldPassword`, `newPassword` |
| DELETE | `/me` | Konto mit allen Aktivitäten löschen |

### Aktivitäten

| Methode | Pfad | Zweck |
|---|---|---|
| GET | `/sports` | Sportarten (`code`, `name`, `emoji`, `met`, `tracksRoute`, `countsSteps`) |
| POST | `/activities` | Anlegen, optional mit `route` und `steps`, liefert `activity`, `pointsBreakdown`, `newAchievements` |
| GET | `/activities?sport=&from=&to=` | Eigener Verlauf, neueste zuerst |
| GET | `/activities/{id}` | Details (eigene, öffentliche oder „Freunde“ von Freunden) |
| DELETE | `/activities/{id}` | Nur eigene |
| PUT | `/activities/{id}/photo` | Foto als JPEG hochladen oder ersetzen, nur eigene, liefert die Aktivität mit neuer `photoVersion` |
| DELETE | `/activities/{id}/photo` | Foto entfernen, nur eigene, auch wenn keins da ist |
| GET | `/activities/{id}/photo?v={photoVersion}` | Das Foto als JPEG für alle, die die Aktivität sehen dürfen |
| GET | `/activities/{id}/route` | Die Strecke (`segments`) für alle, die die Aktivität sehen dürfen |
| GET | `/map/activities` | Eigene, öffentliche anderer und „Freunde“ von Freunden, nur mit Standort, inkl. `username` und `friend` |

Jede Aktivität enthält `photoVersion`, solange sie ein Foto hat. Das Foto geht als Body mit `Content-Type: image/jpeg`. Das Backend prüft zuerst die Größe anhand von `Content-Length` und beim Lesen, dann die JPEG-Kennung am Anfang und am Ende, und liest Breite und Höhe nur aus dem Kopf des JPEGs, ohne das Bild zu entpacken. `GET` antwortet mit `Cache-Control: private, max-age=31536000, immutable`, `v` dient nur dem Zwischenspeicher der App. Ein Foto, das man nicht sehen darf, ergibt 404, nie 401.

`route` ist eine Liste von Abschnitten, jeder Abschnitt eine Liste von Punkten `[Breite, Länge]`. Abschnitte entstehen durch Pausen und durch einen Neustart der Aufzeichnung, nachdem Android sie beendet hat, und werden nicht verbunden. Verletzt eine Strecke oder die Zahl der Schritte die Prüfregeln, antwortet das Backend mit 400 `VALIDATION_ERROR` und `field` `route` bzw. `steps`; hat der Body nicht die erwartete JSON-Form, etwa `NaN` als Koordinate oder Schritte mit Nachkommastellen, wie bei allen Feldern mit 400 „Ungültige Anfrage.“ ohne `field`. Jede Aktivität enthält `hasRoute`, mit Strecke dazu `distanceM`, mit Schritten `steps`. Die Punkte liefert nur `GET /activities/{id}/route`, die App ruft es nur in den Details und im Fenster der Karte auf. Gibt es die Aktivität nicht, darf man sie nicht sehen, hat sie keine Strecke oder ist die Id keine Zahl, antwortet das Backend mit 404 „Strecke nicht gefunden.“, nie mit 401. `GET /stats` liefert dazu Meter und Schritte pro Woche für dieselben 8 Wochen wie die Minuten.

### Erfolge und Auswertung

| Methode | Pfad | Zweck |
|---|---|---|
| GET | `/achievements` | Alle Achievements mit `unlockedAt` bzw. `progress`/`threshold` |
| GET | `/progress` | Wochenziel (`type`, `target`, `current`), Streak (`current`, `longest`), `weekDays` (7 × bool, Mo–So) |
| GET | `/leaderboard?period=WEEK\|MONTH&metric=POINTS\|MINUTES&scope=ALL\|FRIENDS` | `entries` (`rank`, `username`, `value`) + `me` |
| GET | `/stats` | Diagrammdaten aus Abschnitt 4 |

### Freunde

| Methode | Pfad | Zweck |
|---|---|---|
| GET | `/friends` | `friends`, `incoming`, `outgoing` als Listen von Benutzernamen |
| POST | `/friends/requests` | `username` anfragen, bei Gegenanfrage sofort befreundet |
| POST | `/friends/requests/{username}/accept` | Anfrage annehmen |
| DELETE | `/friends/requests/{username}` | Anfrage ablehnen oder eigene zurückziehen |
| DELETE | `/friends/{username}` | Freundschaft beenden |

### Fehlerformat

```json
{ "error": "EMAIL_TAKEN", "message": "Diese E-Mail ist bereits registriert.", "field": "email" }
```

`field` gibt es nur bei Eingabefehlern.

| Status | Wann | Beispiel-Codes |
|---|---|---|
| 400 | Eingabe ungültig | `VALIDATION_ERROR` |
| 401 | Token fehlt/abgelaufen, Login falsch | `UNAUTHORIZED`, `INVALID_CREDENTIALS` |
| 403 | Fremde Aktivität | `FORBIDDEN` |
| 404 | Nicht gefunden | `NOT_FOUND`, `USER_NOT_FOUND` |
| 409 | Konflikt | `USERNAME_TAKEN`, `EMAIL_TAKEN`, `ALREADY_FRIENDS`, `REQUEST_PENDING` |
| 413 | Foto größer als 200 KB | `PAYLOAD_TOO_LARGE` |

Bei 401 auf einem geschützten Aufruf löscht die App den Token und springt zum Login.

### Prüfregeln

| Feld | Regel |
|---|---|
| username | 3–20 Zeichen, `[a-zA-Z0-9_]` |
| email | gültiges Format |
| password | mindestens 8 Zeichen |
| durationMin | 1–1440 |
| startedAt | nicht in der Zukunft (5 Minuten Toleranz) |
| latitude / longitude | −90…90 / −180…180, nur zusammen |
| description | höchstens 500 Zeichen |
| weightKg | 30–300 |
| goalTarget | größer als 0 |
| photo | JPEG, höchstens 200 KB, längste Seite höchstens 512 Pixel |
| route | optional; mindestens ein Abschnitt, höchstens 20.000 Punkte, jeder Abschnitt mindestens 2 Punkte, jeder Punkt genau Breite und Länge mit −90…90 / −180…180 |
| steps | optional; 0–300.000 |

Keine Pagination: Der Verlauf liefert alle passenden Einträge.

## 6. App

### Start

Liegt ein Token im `TokenStore`, öffnet die App die Karte, sonst Login (mit Wechsel zu Registrieren).

### Navigation

Bottom-Bar: 🗺️ Karte · ➕ Aktivität · 🏆 Erfolge · 👤 Profil

Alle Screens wechseln sofort, ohne Überblendung: zwischen den Tabs, zu Unterseiten und zwischen Login und Registrieren. Jeder Screen liegt auf einem eigenen deckenden Hintergrund, damit beim Wechsel der vorige Screen nicht durchscheint.

### 🗺️ Karte

- Eigene Marker in Akzentfarbe, die von Freunden in einer zweiten Farbe, alle anderen in Grau.
- Tippen öffnet ein Bottom Sheet mit Sportart, Dauer, kcal, Datum, Beschreibung und Benutzername, bei Freunden mit „👥 Freund“. Hat die Aktivität ein Foto, zeigt das Bottom Sheet es unbeschnitten in einem Rahmen 4:3 über die volle Breite. Hat sie eine Strecke, folgt darunter die starre Karte mit der Strecke (siehe „Strecke und Schritte“), und die Angaben lauten etwa „45 Minuten · 2,43 km · 3.120 Schritte · ~480 kcal“.
- Die Karte startet über der letzten eigenen Aktivität, sonst über Deutschland.
- Der Knopf „📍 Mein Standort“ fragt erst beim Antippen nach der Standortberechtigung.

### ➕ Aktivität

**Timer-Screen**

- Sportart-Auswahl, große Zeitanzeige, ▶ Start / ⏸ Pause / ▶ Weiter / ⏹ Stopp.
- Nach Wahl der Sportart steht vor dem Start, was aufgezeichnet wird: „📍 Strecke und 👟 Schritte werden aufgezeichnet“, „📍 Strecke wird aufgezeichnet“ oder „👟 Schritte werden aufgezeichnet“, sonst nichts. Während der Aufzeichnung stehen unter der Zeit „📍 2,43 km“ und „👟 3.120 Schritte“, vor dem ersten Wert „📍 0,00 km“ und „👟 0 Schritte“. In der Pause stehen sie still. Darunter erscheinen bei Bedarf die Hinweise aus „Strecke und Schritte“.
- Link „Ohne Timer nachtragen“ öffnet das Formular leer.
- Läuft der Timer, zeigt der ➕-Tab die laufende Zeit an.
- Ein Griff mit Pfeil sitzt mittig über der Tab-Leiste. Antippen oder Hochziehen schiebt den Verlauf über den Timer, derselbe Griff sitzt dann oben und schließt ihn wieder, ebenso „Zurück“. Der Timer läuft dabei weiter. Ein Tipp auf einen Tab oder auf die Benachrichtigung schließt den Verlauf.

**Verlauf**

Liste mit Filtern (Sportart-Auswahl mit „Alle Sportarten“, Zeitraum), Aktivitäten mit Foto haben links ein kleines quadratisches Vorschaubild. Die Zusammenfassung nennt eine Distanz mit einer Nachkommastelle, Schritte nicht: „45 min · 2,4 km · ~480 kcal · 75 Punkte“. Tippen öffnet die Details mit dem Foto, unbeschnitten in einem Rahmen 4:3 über die volle Breite, darunter bei einer Strecke die starre Karte mit der Strecke. Nach „… Minuten“ stehen dann Distanz und Schritte („2,43 km“, „3.120 Schritte“). Dort gibt es „Foto hinzufügen“, mit Foto „Foto ändern“ und „Foto entfernen“ (Rückfrage „Foto entfernen?“ mit „Entfernen“ und „Abbrechen“), außerdem Löschen mit Rückfrage. Wartet noch ein Foto auf das Hochladen, steht dort zusätzlich „Foto erneut hochladen“. Das wartende Foto zeigen die Details nicht an. Ein neues Foto ersetzt es, „Foto entfernen“ betrifft nur das Foto auf dem Server. Löschen der Aktivität auf demselben Handy löscht auch das wartende Foto, wenn man in den Details die Antwort des Servers abwartet.

**Timer-Logik (nur App)**

- `TimerStore` speichert in DataStore: Sportart, Startzeitpunkt, Summe der Pausen und ggf. Beginn der aktuellen Pause.
- Die angezeigte Dauer ist `jetzt − Start − Pausen`. Der Timer übersteht dadurch App-Schließen und Neustart, für die Zeit allein braucht er keinen Hintergrunddienst. Den Foreground Service gibt es nur für Strecke und Schritte (siehe „Strecke und Schritte“).
- Die Rechnung ist eine reine Funktion (testbar).

**Speichern-Formular**

| Feld | Inhalt |
|---|---|
| Sportart | Sportart-Auswahl |
| Datum/Uhrzeit | vom Timer vorausgefüllt; das Datum im Kalender, die Uhrzeit in einem Dialog mit zwei Scrollrädern für Stunden und Minuten, die endlos weiterlaufen (nach 59 kommt 00); TalkBack bedient jedes Rad als Schieberegler „Stunde“ bzw. „Minute“ |
| Dauer | vom Timer vorausgefüllt, änderbar |
| Strecke, Schritte | vom Timer, nicht änderbar: „📍 Strecke: 2,43 km“ und „👟 Schritte: 3.120“, nur wenn sie mitgehen |
| Ort | auf kleiner Karte tippen, „📍 Aktueller Standort“ oder „Ohne Standort“; kommt vom Timer eine Strecke, mit ihrem Startpunkt vorbelegt |
| Beschreibung | optional |
| Sichtbarkeit | 🔒 Privat (Standard) / 👥 Freunde / 🌎 Öffentlich |
| Foto | optional: „🖼️ Galerie“ oder „📷 Kamera“, danach Vorschau mit „Entfernen“ |

Nach dem Speichern erscheint eine Meldung mit kcal und Punkte-Aufschlüsselung, neue Achievements kommen als Dialog. Der Timer wird erst nach erfolgreichem Speichern zurückgesetzt, oder wenn man im Formular „Verwerfen“ wählt (mit Rückfrage).

Das Foto lädt die App erst nach dem Anlegen der Aktivität hoch. Scheitert das, bleibt die Aktivität gespeichert, und die Meldung lautet „Gespeichert, aber das Foto konnte nicht hochgeladen werden. Du kannst es in den Details erneut hinzufügen.“ Nach Netz- oder Serverfehlern behält die App das Foto, die Details bieten dann „Foto erneut hochladen“ an. Das Formular sichert Sportart, Datum, Uhrzeit, Dauer, Ort, Beschreibung, Sichtbarkeit und den Pfad des Fotos. Sie bleiben also erhalten, auch wenn Android die App beendet, während die Kamera offen ist. Vor dem Speichern löscht „Verwerfen“ ein gewähltes Foto sofort.

### 🏆 Erfolge

Drei Tabs:

- **Übersicht:** Wochenziel-Fortschrittsbalken, Streak mit Mo–So-Häkchen, aktuelle und längste Serie
- **Achievements:** Raster mit zehn Karten, gesperrte ausgegraut mit Fortschritt „x / y“, Zahlen ab 1.000 mit Tausenderpunkt („3.120 / 10.000“)
- **Leaderboard:** Umschalter Woche/Monat, Punkte/Minuten und Alle/Freunde, eigener Platz hervorgehoben

### 👤 Profil

Kopf mit Benutzername und den Zahlen dieser Woche, darunter drei Einträge:

- **Freunde:** Anfragen senden, annehmen und ablehnen, Freundschaften beenden. Bei offenen Anfragen steht ihre Zahl unter dem Eintrag.
- **Statistik:** die Zahlen der laufenden Woche als Text, dazu fünf Säulendiagramme mit Vico (Minuten pro Woche, Aktivitäten je Sportart, kcal pro Monat, Kilometer pro Woche mit einer Nachkommastelle, Schritte pro Woche; die Wochen wie bei den Minuten mit „KW nn“). Ohne Strecken bzw. Schritte steht dort „Noch keine Strecken.“ bzw. „Noch keine Schritte.“
- **Einstellungen:** eine Übersicht ohne Emojis mit den Abschnitten „Training“ (Wochenziel und Körpergewicht mit dem gespeicherten Wert, etwa „150 Minuten pro Woche“ und „78,5 kg“ oder „Nicht angegeben“) und „Konto“ (Passwort ändern, Abmelden), darunter mit Abstand „Konto löschen“ mit Rückfrage. Wochenziel, Körpergewicht und Passwort ändert man auf je einer eigenen Unterseite mit eigenem Knopf. Nach Erfolg geht es zurück zur Übersicht mit „Gespeichert.“ bzw. „Passwort geändert.“, Fehler bleiben auf der Unterseite. Zurück ohne Speichern verwirft die Eingaben, ein leeres Gewicht ändert nichts.

### Fotos

- Ein Foto pro Aktivität. „🖼️ Galerie“ öffnet die Fotoauswahl von Android, „📷 Kamera“ die Kamera-App. Die Kamera schreibt in eine Datei im Cache der App, die ein eigener `FileProvider` freigibt.
- Die App verkleinert das Foto im Hintergrund auf höchstens 512 Pixel an der längsten Seite, ohne kleinere Fotos zu vergrößern, dreht es nach seiner EXIF-Angabe und rechnet seine Farben nach sRGB um. Sie speichert es als JPEG mit Qualität 85. Ist es dann größer als 200 KB, speichert sie es mit stärkerer Kompression erneut. Dabei fallen alle Zusatzdaten weg, auch der Aufnahmeort, ab Android 14 auch der Ultra-HDR-Anteil. Transparente Bilder bekommen einen weißen Hintergrund.
- Bilder, die das Handy nicht lesen kann (zum Beispiel HEIC unter Android 8), meldet die App mit „Dieses Bildformat wird nicht unterstützt.“ Dasselbe gilt, wenn sich ein Foto nicht als JPEG mit höchstens 200 KB speichern lässt.
- Das fertige JPEG liegt bis zum erfolgreichen Hochladen in einem Ordner der App, der nicht in die Datensicherung von Android geht. Scheitert das Hochladen nach dem Anlegen der Aktivität an Netz oder Server oder bricht es ab, wartet es dort unter ihrer Nummer, bis man es in den Details mit „Foto erneut hochladen“ noch einmal schickt. Lehnt der Server es ab, löscht die App es. Nach einem Abbruch bieten die Details es auch dann erneut an, wenn der Server es schon gespeichert hat. Lädt das Formular nach einem Tab-Wechsel noch hoch, zeigen schon offene Details das Ergebnis erst nach erneutem Öffnen; wählt man dort zugleich ein neues Foto, behält der Server das zuletzt angekommene.
- Coil lädt die Bilder über den OkHttp-Client der App, mit eigener Warteschlange, von `<API_BASE_URL>activities/{id}/photo?v={photoVersion}`, nur wenn `photoVersion` gesetzt ist. Abmelden leert den Bildzwischenspeicher und löscht alle Fotos der App auf dem Handy, egal ob von Hand, durch Konto löschen oder durch ein 401.

### Strecke und Schritte

- **Auswahl:** Was aufgezeichnet wird, legt die Sportart fest (`tracksRoute`, `countsSteps` aus `/sports`, siehe Startdaten), ohne Schalter in der App. Nachgetragene Aktivitäten haben nie Strecke oder Schritte.
- **Start:** Zeichnet die Sportart etwas auf, fragt die App beim Tippen auf „▶ Start“ nur nach dem Nötigen: genauer Standort für die Strecke (`ACCESS_FINE_LOCATION` zusammen mit `ACCESS_COARSE_LOCATION`), „Körperliche Aktivität“ für die Schritte ab Android 10 und nur mit Schrittzähler, Benachrichtigungen ab Android 13. Der Timer startet in jedem Fall. Fehlt etwas, entfällt nur der betroffene Teil, und unter dem Timer steht ein Hinweis: „Ohne genauen Standort keine Strecke.“, „Dieses Handy hat keinen Schrittzähler.“, „Ohne „Körperliche Aktivität“ keine Schritte.“ oder „Ohne Benachrichtigungen siehst du die Aufzeichnung nicht in der Statusleiste.“ Die App prüft die Berechtigungen beim Öffnen des Timers, bei jeder Rückkehr in den Timer (etwa aus den Einstellungen), beim Start und bei „▶ Weiter“.
- **Energiesparmodus:** Schränkt der Energiesparmodus von Android den Standort ein, zeigt der Timer bei einer Aufzeichnung mit Strecke (Sportart mit Strecke, genauer Standort erlaubt) ein Popup mit dem Titel „Energiesparmodus ist an“ in der Fehlerfarbe und dem Text „Im Energiesparmodus wird die Strecke ungenau, solange der Bildschirm aus ist. Schalte den Energiesparmodus für eine genaue Strecke aus.“ Den Standort schränkt der Energiesparmodus ein, wenn er an ist und `PowerManager.getLocationPowerSaveMode()` einen Modus liefert, der den Standort bei ausgeschaltetem Bildschirm abschaltet oder drosselt: `LOCATION_MODE_GPS_DISABLED_WHEN_SCREEN_OFF`, `LOCATION_MODE_ALL_DISABLED_WHEN_SCREEN_OFF` oder `LOCATION_MODE_THROTTLE_REQUESTS_WHEN_SCREEN_OFF`. `LOCATION_MODE_FOREGROUND_ONLY` zählt nicht: Er nimmt nur Apps im Hintergrund den Standort, die Aufzeichnung läuft aber als Foreground Service. Auf Android 8 gibt es die Abfrage nicht, dort zählt jeder Energiesparmodus. Das Popup erscheint während der Aufzeichnung und in der Pause. Nach „OK“ bleibt es weg, bis der Energiesparmodus aus- und wieder eingeschaltet wird oder eine neue Aufzeichnung startet. Wird der Energiesparmodus ausgeschaltet, schließt es sich von selbst. Ohne genauen Standort steht stattdessen unter km und Schritten „Ohne genauen Standort keine Strecke.“ Die App prüft den Energiesparmodus wie die Berechtigungen beim Öffnen des Timers, bei jeder Rückkehr in den Timer, beim Start und bei „▶ Weiter“, außerdem sofort bei jeder Umstellung, auch über die Schnellleiste. Dafür empfängt der Timer `PowerManager.ACTION_POWER_SAVE_MODE_CHANGED`, solange er zu sehen ist.
- **Hintergrunddienst:** Ein Foreground Service zeichnet auf, auch bei ausgeschaltetem Bildschirm, mit dem Typ `location` für die Strecke und `health` für die Schritte. Er läuft, solange der Timer läuft und nicht pausiert ist, und startet nur, wenn Strecke oder Schritte möglich sind. Die Benachrichtigung zeigt „TouchGrass zeichnet auf“, die Sportart mit Emoji und die laufende Zeit, im Kanal „Aufzeichnung“ ohne Ton. Ein Tipp darauf öffnet den Timer, auch wenn darüber das Formular zum Nachtragen offen war. Beendet Android den Dienst, startet die App ihn beim nächsten Öffnen neu, solange der Timer läuft und nicht pausiert ist.
- **Messen:** Den Standort liefert der `LocationManager` von Android alle 5 Sekunden mit hoher Genauigkeit, ab Android 12 über `FUSED_PROVIDER`, wenn das Handy ihn hat, sonst über `GPS_PROVIDER`. Punkte mit mehr als 10 m Ungenauigkeit verwirft die App, ebenso Punkte weniger als 5 m neben dem letzten behaltenen. Breite und Länge rundet sie auf 6 Nachkommastellen. Die Schritte liefert `Sensor.TYPE_STEP_COUNTER` als Differenz zum ersten Wert nach dem Start oder nach „▶ Weiter“. Springt der Zähler nach einem Neustart des Handys zurück, zählt die App ab dem neuen Wert weiter. Der Schrittzähler meldet gebündelt bis zu 5 Sekunden später, Schritte unmittelbar vor „⏸ Pause“ und „⏹ Stopp“ können deshalb fehlen.
- **Pause:** „⏸ Pause“ beendet den Dienst, die Benachrichtigung verschwindet. In der Pause entstehen weder Punkte noch Schritte. „▶ Weiter“ startet den Dienst neu und beginnt einen neuen Abschnitt der Strecke.
- **Zwischenspeicher:** Punkte und Schritte landen laufend in `track.json` in einem Ordner der App, der nicht in die Datensicherung von Android geht. Die Datei übersteht App-Ende und Prozess-Tod. Gelöscht wird sie nach erfolgreichem Speichern, bei „Verwerfen“ und beim Abmelden. Abmelden beendet auch eine laufende Aufzeichnung, egal ob von Hand, durch Konto löschen oder durch ein 401, der Timer bleibt.
- **Stopp und Formular:** „⏹ Stopp“ beendet die Aufzeichnung. Das Formular zeigt Strecke und Schritte als feste Werte, nur wenn sie mitgehen. Der Ort ist mit dem Startpunkt der Strecke vorbelegt und bleibt änderbar. „Speichern“ schickt Strecke und Schritte mit, scheitert es, bleibt alles für den nächsten Versuch. „Verwerfen“ löscht die Aufzeichnung mit dem Timer.
- **Anzeige:** Die eigenen Details und das Fenster der Karte laden die Strecke nach und zeigen sie unter dem Foto auf einer starren Karte über die volle Breite im Rahmen 4:3, ohne Wischen und Zoomen. Die Linie ist 4 dp breit, in der Hauptfarbe der App und hat runde Enden. Der Start ist ein weißer Punkt mit Rand in der Hauptfarbe, das Ziel ein Punkt in der Hauptfarbe mit weißem Rand, der Ausschnitt zeigt die ganze Strecke. Während des Ladens steht dort eine graue Fläche, scheitert es, „Strecke konnte nicht geladen werden.“ ohne „Erneut versuchen“. Verlauf und Karte laden nie Punkte.
- **Zahlen:** Kilometer mit Komma, kaufmännisch gerundet, mit zwei Nachkommastellen in Timer, Formular, Details und Fenster der Karte, mit einer in Verlauf und Statistik. Schritte mit Tausenderpunkt, „1 Schritt“ in der Einzahl.

### Gemeinsame Muster

- Jeder Screen-Zustand ist `Loading`, `Content` oder `Error` (Meldung + „Erneut versuchen“).
- Fehlertexte kommen aus dem `message` der API, Netzwerkfehler bekommen einen eigenen Text („Server nicht erreichbar“).
- **Sportart-Auswahl:** ein Feld mit Dropdown, die Sportarten von A bis Z nach deutschem Alphabet. Jeder getippte Buchstabe filtert die Liste sofort. Treffer zählen überall im Namen, Groß- und Kleinschreibung, Umlaute und ß zählen nicht: „fuss“ findet „Fußball“. Ohne Treffer steht dort „Keine Sportart gefunden“.
- **Farben:** ein eigenes Material-3-Farbschema („Tonal Spot“), berechnet aus dem Limettengrün `#ADF224` des Logos, hell oder dunkel nach der Einstellung des Handys. Die Farben des Hintergrundbilds übernimmt die App nicht. Die Akzentfarbe ist Grün, die zweite Farbe für Freunde Petrol.
- **Sprache:** Die App ist durchgehend auf Deutsch, auch auf einem Handy in anderer Sprache. Die eingebauten Texte von Material 3 (etwa „Datum auswählen“ im Kalender), Datumsformate, Monats- und Wochentagsnamen folgen deshalb nicht der Sprache des Handys, sondern stehen fest auf Deutsch (de-DE), die Woche beginnt am Montag. Die Maßstabsleiste der Karte zeigt immer Meter und Kilometer, auch auf einem Handy mit der Region USA.

### Paket-Struktur

```
de.touchgrass
├── data/           SportApi, dto/, TokenStore, TimerStore, wartende Fotos, Aufzeichnung (Track, TrackStore)
├── recording/      Hintergrunddienst, Benachrichtigung und Berechtigungen der Aufzeichnung
├── ui/auth/
├── ui/map/
├── ui/record/      Timer + Formular
├── ui/achievements/
├── ui/friends/
├── ui/profile/     Profil, Einstellungen
├── ui/photo/       Fotoauswahl, Verkleinern, Größenberechnung
├── AppContainer.kt
├── MainActivity.kt
└── Navigation.kt
```

### Berechtigungen

| Berechtigung | Zweck | Anfrage |
|---|---|---|
| `INTERNET` | Backend und Kartenbilder | bei der Installation |
| `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE` | von MapLibre; den Netzwerkstatus nutzen MapLibre für die Kartenbilder und Coil für die Fotos, den WLAN-Status nutzt kein Code | bei der Installation |
| `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` | Ort einer Aktivität, eigener Standort auf der Karte, Strecke (nur mit genauem Standort) | zur Laufzeit in einer Anfrage, erst beim Antippen von „📍 Mein Standort“ oder „📍 Aktueller Standort“ oder beim Start einer Sportart mit Strecke |
| `ACTIVITY_RECOGNITION` („Körperliche Aktivität“) | Schrittzähler | zur Laufzeit ab Android 10, beim Start einer Sportart mit Schritten und nur, wenn das Handy einen Schrittzähler hat |
| `POST_NOTIFICATIONS` | Benachrichtigung „TouchGrass zeichnet auf“ | zur Laufzeit ab Android 13, beim Start einer Sportart mit Strecke oder Schritten |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_LOCATION`, `FOREGROUND_SERVICE_HEALTH` | Foreground Service der Aufzeichnung, Typ `location` für die Strecke und `health` für die Schritte | bei der Installation |

Nicht verwendet werden `ACCESS_BACKGROUND_LOCATION` (die Aufzeichnung startet nur aus der geöffneten App), `WAKE_LOCK` und `HIGH_SAMPLING_RATE_SENSORS`. Für Fotos braucht die App keine Berechtigung: Die Fotoauswahl von Android und die Kamera-App liefern das Bild, die App braucht weder `CAMERA` noch eine Speicherberechtigung.

## 7. Datenschutz und Sicherheit

- Passwörter nur als BCrypt-Hash, nie im Log.
- Das JWT-Secret kommt aus der Umgebungsvariable `JWT_SECRET`. Ohne Variable erzeugt das Backend beim ersten Start ein zufälliges Secret in `backend/data/`. In der Cloud erzeugt Render den Wert, und die Zugangsdaten der Datenbank stehen nur bei Render. Kein Secret liegt im Git.
- In der Cloud ist jede Verbindung verschlüsselt: App ↔ Render über HTTPS, Render ↔ Neon über SSL.
- Aktivitäten standardmäßig privat. Andere sehen nur öffentliche Aktivitäten auf der Karte, Freunde zusätzlich die „Freunde“-Aktivitäten. Im Leaderboard sehen alle nur Benutzername und Wert.
- Standort, Gewicht und Fotos sind freiwillig.
- Ein Foto sieht nur, wer auch die Aktivität sehen darf. Beim Verkleinern fallen alle Zusatzdaten weg, auch der Aufnahmeort. Die Fotos, die die App auf dem Handy speichert, gehen nicht in die Datensicherung von Android. Abmelden leert den Bildzwischenspeicher und löscht sie.
- Strecke und Schritte zeichnet die App nur bei Sportarten auf, die dafür vorgesehen sind, und nur mit der nötigen Berechtigung. Eine Strecke sieht nur, wer auch die Aktivität sehen darf. Sie wird mit der Aktivität oder dem Konto gelöscht.
- **Öffentliche Strecken:** Bei „🌎 Öffentlich“ sehen alle die ganze Strecke, auch Start und Ziel, die oft an der Wohnung liegen. Wer das nicht will, wählt „🔒 Privat“ oder „👥 Freunde“. Dieser Hinweis steht in README, Entwurf und Projektdokumentation, die App zeigt keinen eigenen.
- Während der Aufzeichnung liegen Punkte und Schritte in einer Datei der App, die nicht in die Datensicherung von Android geht. Sie wird nach erfolgreichem Speichern, bei „Verwerfen“ und beim Abmelden gelöscht.
- Konto löschen entfernt alle personenbezogenen Daten (Recht auf Löschung).
- Die Doku enthält eine Tabelle: welche Daten, wozu, wer sie sieht.

| Datum | Zweck | Sichtbar für |
|---|---|---|
| Benutzername | Anmeldung, Leaderboard, öffentliche Marker | alle Nutzer |
| E-Mail | Anmeldung | nur die Person selbst |
| Passwort-Hash | Anmeldung | nur Backend |
| Gewicht | kcal-Schätzung | nur die Person selbst |
| Aktivitäten inkl. Standort | Kernfunktion | die Person selbst, bei „Freunde“ ihre Freunde, bei „öffentlich“ alle |
| Fotos zu Aktivitäten | Anzeige in Details, Verlauf und Karte | wer die Aktivität sehen darf |
| Strecke mit Distanz | Anzeige in Details und Karte, die Distanz auch in Verlauf, Statistik und Achievements | wer die Aktivität sehen darf |
| Schritte | Anzeige in Details und Karte, Statistik und Achievements | wer die Aktivität sehen darf |
| Zwischenspeicher der Aufzeichnung | Punkte und Schritte bis zum Speichern | nur die App auf dem Handy |
| Freundschaften und Anfragen | Freunde-Funktion | die beiden Beteiligten |

## 8. Tests

### Backend

- **Unit-Tests der reinen Funktionen:** kcal, Punkte inkl. Wochenziel-Bonus (auch zweimaliges Hochsetzen des Ziels), Achievement-Prüfung, aktuelle und längste Serie, Wochengrenzen inkl. Zeitumstellung, Prüfung der Fotos (JPEG-Kennung, Seitenlänge aus dem Kopf), Prüfregeln für Strecke und Schritte, Distanz nach Haversine, Kilometer und Schritte pro Woche, Regeltypen für Kilometer und Schritte.
- **API-Tests** mit Ktor `testApplication` gegen ein eingebettetes PostgreSQL (zonky, ein frisches pro Testlauf):
  - Registrieren und Login, doppelte E-Mail ergibt 409
  - Aktivität anlegen, Punkte und neue Achievements in der Antwort
  - Scheitert beim Anlegen ein Schritt, bleibt nichts gespeichert; gleichzeitiges Anlegen vergibt keinen Bonus doppelt
  - Fremde Aktivität löschen ergibt 403
  - Ungültige Eingaben ergeben 400 mit `field`
  - Ohne Token ergibt 401
  - Freundschaft anfragen und annehmen, „Freunde“-Aktivitäten sehen nur Freunde
  - Foto hochladen, ersetzen, abrufen und entfernen, abrufen nur mit Sicht auf die Aktivität, zu große oder ungültige Fotos ergeben 413 oder 400
  - Aktivität mit Strecke und Schritten anlegen, Strecke abrufen nur mit Sicht auf die Aktivität (privat, Freunde, öffentlich, sonst 404), ungültige Strecken oder Schritte ergeben 400 am Feld, Löschen der Aktivität oder des Kontos löscht die Strecke, Kennzeichen der Sportarten

### App

- Unit-Tests der Timer-Rechnung (Start, Pausen, Fortsetzen nach Neustart).
- Unit-Tests der Sportsuche (Reihenfolge, Treffer im Namen, Umlaute und ß).
- Unit-Tests des endlosen Scrollrads für die Uhrzeit (Startwert in der Mitte, nach 59 kommt 00, die nächste Zahl erst ab einer halben Zeile, der direkte Sprung zu einer Zahl für TalkBack).
- Unit-Tests der Größenberechnung und der Wahl der JPEG-Qualität für Fotos, Tests der wartenden Fotos mit Dateien in einem Testordner, ViewModel-Tests für das Hochladen nach dem Speichern und für Ändern, Entfernen und erneutes Hochladen in den Details.
- Unit-Tests der Aufzeichnung ohne Android (Filter für Genauigkeit und Mindestabstand, Abschnitte bei Pause, Schritte auch nach einem Neustart des Zählers, Live-Distanz, Bedingung für den Hinweis zum Energiesparmodus), Tests des Zwischenspeichers der Aufzeichnung mit einer Datei in einem Testordner, ViewModel-Tests für Timer, Formular, Details und Karten-Fenster mit Strecke und Schritten, Tests der Formate für Kilometer und Schritte und der Hinweise unter dem Timer. Dienst, Sensoren, Berechtigungen und Benachrichtigung prüft die Test-Checkliste von Hand.
- Tests des Zwischenspeichers für Sportarten und ViewModel-Tests, dass Profil, Karte, Statistik, Verlauf und Details ihre Anfragen gleichzeitig stellen.
- Manuelle Test-Checkliste für alle Screens, zugleich Grundlage der Vorführung; den Ablauf der Präsentation legt `docs/projektdoku/praesentation.md` fest.

## 9. Meilensteine

Jeder Meilenstein endet mit etwas Vorführbarem und bekommt einen eigenen Umsetzungsplan. Ab M1 hat jeder Meilenstein eine Backend- und eine App-Hälfte, verbunden über `docs/api.md`.

| # | Meilenstein | Ergebnis |
|---|---|---|
| M0 | Grundgerüst | `backend/` mit Ktor, eingebettetem PostgreSQL, Flyway (Tabelle `sport_types` mit Startdaten), `GET /api/health`; App umbenannt in TouchGrass (`de.touchgrass`), Bottom-Navigation mit Platzhalter-Tabs, Retrofit angebunden, Server-Status auf dem Karten-Tab; `docs/api.md` und `README.md` |
| M1 | Konten | Registrieren, Login, Logout, Profil, Passwort ändern, Konto löschen |
| M2 | Aktivitäten | Sportarten, Formular (manuell), kcal und Punkte, Verlauf mit Filtern, Details, Löschen |
| M3 | Timer und Karte | Timer-Screen, Ortswahl auf der Karte, Karten-Tab mit Markern |
| M4 | Erfolge | Achievements, Wochenziel, Streak, Leaderboard |
| M5 | Statistik und Feinschliff | Diagramme, Einstellungen, leere und Fehler-Zustände, Doku |
| M6 | Ab in die Cloud | Backend als Docker-Dienst bei Render, Datenbank bei Neon (beide kostenlos, Frankfurt), App mit fester HTTPS-Adresse und Hinweis beim Aufwachen des Servers, Anleitung „App auf andere Handys bringen“ |
| M7 | Freunde | Anfragen per Benutzername, Sichtbarkeit „👥 Freunde“, Leaderboard unter Freunden, Hinweis im Profil |
| M8 | Fotos | Ein Foto pro Aktivität aus Galerie oder Kamera, verkleinert auf höchstens 512 Pixel, gespeichert in der Datenbank, sichtbar wie die Aktivität in Details, Verlauf und auf der Karte |
| M9 | Strecke und Schritte | Strecke per GPS und Schritte per Schrittzähler je nach Sportart in einem Foreground Service, auch bei ausgeschaltetem Bildschirm; Distanz und Schritte in Timer, Formular, Details, Karte und Statistik, die Distanz auch im Verlauf, vier Achievements |
