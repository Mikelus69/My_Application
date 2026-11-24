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

**Stretch Goals** (Architektur berücksichtigt sie, gebaut wird erst nach dem MVP, jeweils mit eigenem Entwurf)

- Fotos zu Aktivitäten (eigener Entwurf: `2026-11-18-fotos-design.md`)
- GPS-Tracking während der Aktivität

**Nicht geplant:** Höhenmeter, Navigation/Routenplanung, Offline-Betrieb.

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
| Zustand | Ein ViewModel je Screen, Zustand als `StateFlow` |
| Abhängigkeiten | Kein DI-Framework, ein `AppContainer` erzeugt API-Client, `TokenStore` und `TimerStore` einmal |
| HTTP | Retrofit + kotlinx.serialization, ein OkHttp-Interceptor setzt `Authorization: Bearer <JWT>` |
| Lokale Daten | DataStore nur für Token und Timer-Zustand, keine lokale Datenbank |
| Karte | MapLibre Compose mit OpenFreeMap-Style (OSM-Daten, kostenlos, kein API-Key) |
| Diagramme | Vico |
| Netzwerk | Klartext-HTTP nur im Debug-Build über eine Network Security Config erlaubt |

Hinweis: osmdroid ist seit November 2024 archiviert und wird deshalb nicht verwendet. MapLibre Compose ist eine 0.x-Version, die API kann sich ändern. Die Version wird fest gepinnt.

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
├─ code    VARCHAR PK
├─ name    VARCHAR
├─ emoji   VARCHAR
└─ met     NUMERIC(4,1)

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
└─ created_at     TIMESTAMPTZ

achievements                      (per Flyway befüllt)
├─ code         VARCHAR PK
├─ name         VARCHAR
├─ description  VARCHAR
├─ emoji        VARCHAR
├─ requirement  VARCHAR  TOTAL_ACTIVITIES | TOTAL_MINUTES | TOTAL_KCAL | SPORT_ACTIVITIES | STREAK_DAYS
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

| code | Name | Regel |
|---|---|---|
| FIRST_ACTIVITY | 🥉 Erste Schritte | TOTAL_ACTIVITIES ≥ 1 |
| KCAL_1000 | 🔥 Feuer und Flamme | TOTAL_KCAL ≥ 1000 |
| RUNNER_10 | 🏃 Läufer | SPORT_ACTIVITIES (RUNNING) ≥ 10 |
| MINUTES_500 | ⏱️ Ausdauer | TOTAL_MINUTES ≥ 500 |
| STREAK_7 | 🌟 Sportwoche | STREAK_DAYS ≥ 7 |
| MARATHON | 🏆 Marathon | TOTAL_MINUTES ≥ 2520 (42 h) |

### Entscheidungen

- Sportarten und Achievements liegen in der Datenbank. Eine neue Sportart oder ein neues Achievement mit einem der fünf Regeltypen ist eine SQL-Zeile in einer neuen Flyway-Migration und braucht weder Code-Änderung noch App-Update. Eine schon eingespielte Migration wird nie geändert: Flyway bemerkt die Änderung und das Backend startet nicht mehr.
- kcal und Punkte werden beim Anlegen gespeichert. Ändert jemand später sein Gewicht, bleiben alte Aktivitäten unverändert.
- Der Standort ist optional (Datensparsamkeit). Aktivitäten ohne Standort erscheinen nicht auf der Karte.
- Ein freigeschaltetes Achievement bleibt, auch wenn die auslösende Aktivität gelöscht wird.
- Aktivitäten werden im MVP nicht bearbeitet, nur angelegt und gelöscht.

### Erweiterungen für die Stretch Goals

Jede Erweiterung ist eine neue Flyway-Migration. Bestehende Migrationen werden nie verändert.

- Fotos: Tabelle `activity_photos` mit dem JPEG als `bytea` und Spalte `activities.photo_version`. Ein Ordner auf dem Server scheidet aus, weil Render ihn bei jedem Neustart leert.
- GPS-Tracking: Tabelle `gps_points` (activity_id, seq, latitude, longitude, recorded_at)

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

### Achievements

Nach jeder neuen Aktivität:

1. `UserStats` ermitteln: Anzahl Aktivitäten, Summe Minuten, Summe kcal, Anzahl je Sportart, längste Serie.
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
| Aktivitäten je Sportart | gesamt |
| kcal pro Monat | letzte 6 Monate |

### Bewusste Grenzen (für die Doku)

- Eingaben werden nicht auf Plausibilität geprüft. Wer unrealistische Zeiten einträgt, steigt im Leaderboard.
- JWTs lassen sich nicht vorzeitig sperren. Logout löscht nur den Token in der App.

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
| GET | `/sports` | Sportarten (`code`, `name`, `emoji`, `met`) |
| POST | `/activities` | Anlegen, liefert `activity`, `pointsBreakdown`, `newAchievements` |
| GET | `/activities?sport=&from=&to=` | Eigener Verlauf, neueste zuerst |
| GET | `/activities/{id}` | Details (eigene, öffentliche oder „Freunde“ von Freunden) |
| DELETE | `/activities/{id}` | Nur eigene |
| GET | `/map/activities` | Eigene, öffentliche anderer und „Freunde“ von Freunden, nur mit Standort, inkl. `username` und `friend` |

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

Keine Pagination: Der Verlauf liefert alle passenden Einträge.

## 6. App

### Start

Liegt ein Token im `TokenStore`, öffnet die App die Karte, sonst Login (mit Wechsel zu Registrieren).

### Navigation

Bottom-Bar: 🗺️ Karte · ➕ Aktivität · 🏆 Erfolge · 👤 Profil

### 🗺️ Karte

- Eigene Marker in Akzentfarbe, die von Freunden in einer zweiten Farbe, alle anderen in Grau.
- Tippen öffnet ein Bottom Sheet mit Sportart, Dauer, kcal, Datum, Beschreibung und Benutzername, bei Freunden mit „👥 Freund“.
- Die Karte startet über der letzten eigenen Aktivität, sonst über Deutschland.
- Der Knopf „📍 Mein Standort“ fragt erst beim Antippen nach der Standortberechtigung.

### ➕ Aktivität

**Timer-Screen**

- Sportart-Auswahl, große Zeitanzeige, ▶ Start / ⏸ Pause / ▶ Weiter / ⏹ Stopp.
- Link „Ohne Timer nachtragen“ öffnet das Formular leer.
- Läuft der Timer, zeigt der ➕-Tab die laufende Zeit an.

**Timer-Logik (nur App)**

- `TimerStore` speichert in DataStore: Sportart, Startzeitpunkt, Summe der Pausen und ggf. Beginn der aktuellen Pause.
- Die angezeigte Dauer ist `jetzt − Start − Pausen`. Der Timer übersteht dadurch App-Schließen und Neustart ohne Foreground Service.
- Die Rechnung ist eine reine Funktion (testbar).

**Speichern-Formular**

| Feld | Inhalt |
|---|---|
| Sportart | Sportart-Auswahl |
| Datum/Uhrzeit | vom Timer vorausgefüllt |
| Dauer | vom Timer vorausgefüllt, änderbar |
| Ort | auf kleiner Karte tippen, „📍 Aktueller Standort“ oder „Ohne Standort“ |
| Beschreibung | optional |
| Sichtbarkeit | 🔒 Privat (Standard) / 👥 Freunde / 🌎 Öffentlich |

Nach dem Speichern erscheint eine Meldung mit kcal und Punkte-Aufschlüsselung, neue Achievements kommen als Dialog. Der Timer wird erst nach erfolgreichem Speichern zurückgesetzt, oder wenn man im Formular „Verwerfen“ wählt (mit Rückfrage).

### 🏆 Erfolge

Drei Tabs:

- **Übersicht:** Wochenziel-Fortschrittsbalken, Streak mit Mo–So-Häkchen, aktuelle und längste Serie
- **Achievements:** Raster, gesperrte ausgegraut mit Fortschritt
- **Leaderboard:** Umschalter Woche/Monat, Punkte/Minuten und Alle/Freunde, eigener Platz hervorgehoben

### 👤 Profil

Kopf mit Benutzername und den Zahlen dieser Woche, darunter vier Einträge:

- **Freunde:** Anfragen senden, annehmen und ablehnen, Freundschaften beenden. Bei offenen Anfragen steht ihre Zahl unter dem Eintrag.
- **Statistik:** die Zahlen der laufenden Woche als Text, dazu drei Säulendiagramme mit Vico (Minuten pro Woche, Aktivitäten je Sportart, kcal pro Monat)
- **Verlauf:** Liste mit Filtern (Sportart-Auswahl mit „Alle Sportarten“, Zeitraum). Tippen öffnet die Details, dort ist Löschen mit Rückfrage möglich.
- **Einstellungen:** Gewicht, Wochenziel, Passwort ändern, Logout, Konto löschen (mit Rückfrage)

### Gemeinsame Muster

- Jeder Screen-Zustand ist `Loading`, `Content` oder `Error` (Meldung + „Erneut versuchen“).
- Fehlertexte kommen aus dem `message` der API, Netzwerkfehler bekommen einen eigenen Text („Server nicht erreichbar“).
- **Sportart-Auswahl:** ein Feld mit Dropdown, die Sportarten von A bis Z nach deutschem Alphabet. Jeder getippte Buchstabe filtert die Liste sofort. Treffer zählen überall im Namen, Groß- und Kleinschreibung, Umlaute und ß zählen nicht: „fuss“ findet „Fußball“. Ohne Treffer steht dort „Keine Sportart gefunden“.
- **Farben:** ein eigenes Material-3-Farbschema („Tonal Spot“), berechnet aus dem Limettengrün `#ADF224` des Logos, hell oder dunkel nach der Einstellung des Handys. Die Farben des Hintergrundbilds übernimmt die App nicht. Die Akzentfarbe ist Grün, die zweite Farbe für Freunde Petrol.

### Paket-Struktur

```
de.touchgrass
├── data/           SportApi, dto/, TokenStore, TimerStore
├── ui/auth/
├── ui/map/
├── ui/record/      Timer + Formular
├── ui/achievements/
├── ui/friends/
├── ui/profile/     Statistik, Verlauf, Einstellungen
├── AppContainer.kt
├── MainActivity.kt
└── Navigation.kt
```

### Berechtigungen

- `INTERNET`
- `ACCESS_COARSE_LOCATION`, `ACCESS_FINE_LOCATION`, erst bei Bedarf zur Laufzeit angefragt

## 7. Datenschutz und Sicherheit

- Passwörter nur als BCrypt-Hash, nie im Log.
- Das JWT-Secret kommt aus der Umgebungsvariable `JWT_SECRET`. Ohne Variable erzeugt das Backend beim ersten Start ein zufälliges Secret in `backend/data/`. In der Cloud erzeugt Render den Wert, und die Zugangsdaten der Datenbank stehen nur bei Render. Kein Secret liegt im Git.
- In der Cloud ist jede Verbindung verschlüsselt: App ↔ Render über HTTPS, Render ↔ Neon über SSL.
- Aktivitäten standardmäßig privat. Andere sehen nur öffentliche Aktivitäten auf der Karte, Freunde zusätzlich die „Freunde“-Aktivitäten. Im Leaderboard sehen alle nur Benutzername und Wert.
- Standort und Gewicht sind freiwillig.
- Konto löschen entfernt alle personenbezogenen Daten (Recht auf Löschung).
- Die Doku enthält eine Tabelle: welche Daten, wozu, wer sie sieht.

| Datum | Zweck | Sichtbar für |
|---|---|---|
| Benutzername | Anmeldung, Leaderboard, öffentliche Marker | alle Nutzer |
| E-Mail | Anmeldung | nur Backend |
| Passwort-Hash | Anmeldung | nur Backend |
| Gewicht | kcal-Schätzung | nur die Person selbst |
| Aktivitäten inkl. Standort | Kernfunktion | die Person selbst, bei „Freunde“ ihre Freunde, bei „öffentlich“ alle |
| Freundschaften und Anfragen | Freunde-Funktion | die beiden Beteiligten |

## 8. Tests

### Backend

- **Unit-Tests der reinen Funktionen:** kcal, Punkte inkl. Wochenziel-Bonus (auch zweimaliges Hochsetzen des Ziels), Achievement-Prüfung, aktuelle und längste Serie, Wochengrenzen inkl. Zeitumstellung.
- **API-Tests** mit Ktor `testApplication` gegen ein eingebettetes PostgreSQL (zonky, ein frisches pro Testlauf):
  - Registrieren und Login, doppelte E-Mail ergibt 409
  - Aktivität anlegen, Punkte und neue Achievements in der Antwort
  - Scheitert beim Anlegen ein Schritt, bleibt nichts gespeichert; gleichzeitiges Anlegen vergibt keinen Bonus doppelt
  - Fremde Aktivität löschen ergibt 403
  - Ungültige Eingaben ergeben 400 mit `field`
  - Ohne Token ergibt 401
  - Freundschaft anfragen und annehmen, „Freunde“-Aktivitäten sehen nur Freunde

### App

- Unit-Tests der Timer-Rechnung (Start, Pausen, Fortsetzen nach Neustart).
- Unit-Tests der Sportsuche (Reihenfolge, Treffer im Namen, Umlaute und ß).
- Manuelle Test-Checkliste für alle Screens, gleichzeitig Demo-Ablauf für die Präsentation.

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
| danach | Stretch Goals | Fotos → GPS-Tracking, jeweils mit eigenem Entwurf |
