# TouchGrass REST-API

Verbindliche Absprache zwischen App und Backend. Ändert sich etwas an der API, wird zuerst diese Datei angepasst.

## Grundlagen

- Basis-URL: `https://touchgrass-backend-pfz7.onrender.com/api`, lokal `http://127.0.0.1:8080/api`.
- Format: JSON in UTF-8, Fotos als JPEG (`/activities/{id}/photo`). Felder mit Wert `null` werden weggelassen.
- Zeitpunkte: ISO-8601 mit Offset, z. B. `2026-10-04T09:30:00+02:00`.
- Datumswerte: `YYYY-MM-DD`. Tage und Wochen rechnet das Backend in `Europe/Berlin`, eine Woche geht von Montag bis Sonntag.
- Anmeldung: Außer `/health`, `/auth/register` und `/auth/login` braucht jeder Aufruf den Header `Authorization: Bearer <token>`. Ein Token ist 30 Tage gültig.

## Fehler

Alle Fehler haben dieselbe Form. `field` gibt es nur bei Eingabefehlern.

```json
{ "error": "VALIDATION_ERROR", "message": "Die Dauer muss zwischen 1 und 1440 Minuten liegen.", "field": "durationMin" }
```

| Status | `error` | Wann |
|---|---|---|
| 400 | `VALIDATION_ERROR` | Eingabe ungültig |
| 401 | `UNAUTHORIZED` | Token fehlt, ist ungültig oder abgelaufen |
| 401 | `INVALID_CREDENTIALS` | Login falsch (nur `POST /auth/login`) |
| 403 | `FORBIDDEN` | Fremde Aktivität löschen oder ihr Foto ändern |
| 404 | `NOT_FOUND` | Pfad oder Objekt existiert nicht (auch: Aktivität, die man nicht sehen darf) |
| 404 | `USER_NOT_FOUND` | Benutzername unbekannt (nur `POST /friends/requests`) |
| 409 | `USERNAME_TAKEN`, `EMAIL_TAKEN` | Benutzername oder E-Mail schon vergeben |
| 409 | `ALREADY_FRIENDS`, `REQUEST_PENDING` | Schon befreundet oder eigene Anfrage noch offen |
| 413 | `PAYLOAD_TOO_LARGE` | Foto größer als 200 KB (nur `PUT /activities/{id}/photo`) |
| 500 | `INTERNAL_ERROR` | Unerwarteter Serverfehler |

Eine `401` bedeutet außer beim Login immer: Token fehlt oder ist ungültig. Die App meldet sich dann ab. Deshalb liefern auch ein Foto und eine Strecke, die man nicht sehen darf, `404` und nie `401`. Alle anderen Fehleingaben sind `400`, nur ein zu großes Foto ist `413`.

Hat der Body nicht die erwartete JSON-Form, etwa ein unbekanntes Feld, `null` in einem Pflichtfeld, Buchstaben oder `true` statt einer Zahl, `NaN`, eine Kommazahl oder eine Zahl über 2.147.483.647 statt einer ganzen Zahl, antwortet der Server mit `400 VALIDATION_ERROR` „Ungültige Anfrage.“ ohne `field`.

## Objekte

**User**
```json
{ "id": 1, "username": "max_m", "email": "max@example.com", "weightKg": 80.0, "goalType": "MINUTES", "goalTarget": 150 }
```
`weightKg` fehlt, solange kein Gewicht eingetragen ist. `goalType`: `MINUTES` | `ACTIVITIES` | `KCAL`.

**Sport**
```json
{ "code": "RUNNING", "name": "Joggen", "emoji": "🏃", "met": 8.0, "tracksRoute": true, "countsSteps": true }
```
`tracksRoute`: Bei dieser Sportart zeichnet der Timer der App die Strecke auf. `countsSteps`: Er zählt die Schritte. Beide Felder stehen immer da, auch mit `false`. Welche Sportart was aufzeichnet, steht in der Datenbank und ändert sich nur per Migration.

**Activity**
```json
{
  "id": 42,
  "username": "max_m",
  "mine": true,
  "friend": false,
  "sportCode": "RUNNING",
  "startedAt": "2026-10-04T09:30:00+02:00",
  "durationMin": 48,
  "caloriesKcal": 512,
  "points": 78,
  "latitude": 48.1642,
  "longitude": 11.6056,
  "description": "Schöne Runde",
  "visibility": "PRIVATE",
  "photoVersion": 7,
  "distanceM": 2430,
  "steps": 3120,
  "hasRoute": true
}
```
`latitude`, `longitude`, `description`, `photoVersion`, `distanceM` und `steps` fehlen, wenn nicht gesetzt. `mine` ist `true`, wenn die Aktivität dem angemeldeten Benutzer gehört, `friend`, wenn sie von einem Freund stammt. `visibility`: `PRIVATE` | `FRIENDS` | `PUBLIC`. `photoVersion` gibt es nur bei Aktivitäten mit Foto. Jedes Hochladen vergibt eine neue Nummer, die sich nie wiederholt, auch nicht nach dem Entfernen und erneuten Hochladen. `distanceM` ist die Länge der aufgezeichneten Strecke in ganzen Metern und fehlt ohne Strecke, `steps` sind die gezählten Schritte und fehlen ohne Schritte. `hasRoute` steht immer da und ist genau dann `true`, wenn es eine Strecke gibt (dann gibt es auch `distanceM`). Die Punkte der Strecke liefert nur `GET /activities/{id}/route`.

**Achievement**
```json
{ "code": "RUNNER_10", "name": "Läufer", "description": "10 Laufaktivitäten", "emoji": "🏃", "threshold": 10, "progress": 7 }
```
Freigeschaltete haben zusätzlich `"unlockedAt": "2026-10-04T10:18:00+02:00"`. `progress` geht höchstens bis `threshold`, freigeschaltete haben immer `progress = threshold` (auch wenn Aktivitäten später gelöscht wurden).

**Friends**
```json
{ "friends": ["lisa_k", "max"], "incoming": ["tom_b"], "outgoing": ["anna"] }
```
Benutzernamen der Freunde, der offenen Anfragen an mich (`incoming`) und meiner offenen Anfragen (`outgoing`), jeweils alphabetisch ohne Rücksicht auf Groß- und Kleinschreibung.

## Endpunkte

| Methode | Pfad | Meilenstein |
|---|---|---|
| GET | `/health` | M0 |
| POST | `/auth/register`, `/auth/login` | M1 |
| GET, PATCH, DELETE | `/me` | M1 |
| PUT | `/me/password` | M1 |
| GET | `/sports` | M2 |
| POST, GET | `/activities` | M2 |
| GET, DELETE | `/activities/{id}` | M2 |
| GET | `/map/activities` | M3 |
| GET | `/achievements`, `/progress`, `/leaderboard` | M4 |
| GET | `/stats` | M5 |
| GET | `/friends` | M7 |
| POST | `/friends/requests`, `/friends/requests/{username}/accept` | M7 |
| DELETE | `/friends/requests/{username}`, `/friends/{username}` | M7 |
| PUT, GET, DELETE | `/activities/{id}/photo` | M8 |
| GET | `/activities/{id}/route` | M9 |

### GET /health

Prüft Server und Datenbank. Keine Anmeldung nötig.

`200`
```json
{ "status": "ok", "database": "ok", "commit": "cdea0effab13c011fb1350205d0a5c088aa43778" }
```
`commit` ist der Git-Commit, den Render gerade ausführt. Lokal fehlt das Feld.

### POST /auth/register

```json
{ "username": "max_m", "email": "max@example.com", "password": "geheim123" }
```
`201`
```json
{ "token": "eyJhbGciOi…", "user": { "id": 1, "username": "max_m", "email": "max@example.com", "goalType": "MINUTES", "goalTarget": 150 } }
```
Fehler: `400 VALIDATION_ERROR` (`field`: `username` 3–20 Zeichen aus `a-z A-Z 0-9 _`, `email`, `password` 8–64 Zeichen), `409 USERNAME_TAKEN`, `409 EMAIL_TAKEN`. Benutzernamen sind ohne Beachtung von Groß- und Kleinschreibung eindeutig, E-Mails werden kleingeschrieben gespeichert.

### POST /auth/login

```json
{ "login": "max_m", "password": "geheim123" }
```
`login` ist Benutzername oder E-Mail.
`200`: wie bei `/auth/register`. Fehler: `401 INVALID_CREDENTIALS`.

### GET /me

`200`: `User`

### PATCH /me

Alle Felder optional, nur mitgeschickte werden geändert.
```json
{ "weightKg": 78.5, "goalType": "ACTIVITIES", "goalTarget": 4 }
```
`200`: geänderter `User`. Fehler: `400 VALIDATION_ERROR` (`weightKg` 30–300, `goalTarget` > 0).

### PUT /me/password

```json
{ "oldPassword": "geheim123", "newPassword": "nochgeheimer456" }
```
`204` ohne Inhalt. Fehler: `400 VALIDATION_ERROR` mit `field` `oldPassword` (bisheriges Passwort falsch) oder `newPassword` (nicht 8–64 Zeichen).

### DELETE /me

Löscht das Konto mit allen Aktivitäten und ihren Fotos und Strecken, Achievements, Freundschaften und Anfragen. `204` ohne Inhalt.

### GET /sports

`200`: Liste von `Sport`.

### POST /activities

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
`latitude`, `longitude`, `description`, `route` und `steps` optional. `visibility` optional, Standard `PRIVATE`. `FRIENDS` sehen nur Freunde, `PUBLIC` alle.

`route` ist die im Timer aufgezeichnete Strecke: eine Liste von Abschnitten, jeder Abschnitt eine Liste von Punkten `[Breite, Länge]` (erst `latitude`, dann `longitude`, anders als in GeoJSON). Abschnitte entstehen durch Pausen und durch einen Neustart der Aufzeichnung, nachdem Android sie beendet hat, und werden nicht verbunden. Der Server rechnet daraus `distanceM`: die Abstände aufeinanderfolgender Punkte jedes Abschnitts nach der Haversine-Formel mit dem Erdradius 6.371.000 m, zusammengezählt und auf ganze Meter gerundet. `steps` sind die im Timer gezählten Schritte. Ob die Sportart Strecke oder Schritte aufzeichnet, prüft der Server nicht. Punkte, kcal, Wochenziel und Leaderboard rechnen weiter nur mit `durationMin`. Strecke und Schritte lassen sich nach dem Anlegen nicht mehr ändern.

`201`
```json
{
  "activity": { "id": 42, "username": "max_m", "mine": true, "friend": false, "sportCode": "RUNNING", "startedAt": "2026-10-04T09:30:00+02:00", "durationMin": 48, "caloriesKcal": 512, "points": 78, "latitude": 48.1642, "longitude": 11.6056, "description": "Schöne Runde", "visibility": "PRIVATE", "distanceM": 304, "steps": 3120, "hasRoute": true },
  "pointsBreakdown": { "minutes": 48, "completed": 10, "newSport": 20, "weeklyGoal": 0, "total": 78 },
  "newAchievements": [
    { "code": "FIRST_ACTIVITY", "name": "Erste Schritte", "description": "Erste Aktivität eingetragen", "emoji": "🥉", "threshold": 1, "progress": 1, "unlockedAt": "2026-10-04T10:18:00+02:00" }
  ]
}
```
`newAchievements` enthält die Achievements, die diese Aktivität freigeschaltet hat, sonst `[]`.

Fehler: `400 VALIDATION_ERROR` mit `field`:

| Feld | Regel |
|---|---|
| `sportCode` | unbekannte Sportart |
| `durationMin` | nicht 1–1440 |
| `startedAt` | mehr als 5 Minuten in der Zukunft |
| `latitude`, `longitude` | außerhalb des gültigen Bereichs oder nur eins von beiden gesetzt |
| `description` | länger als 500 Zeichen |
| `route` | leer, mehr als 20.000 Punkte, ein Abschnitt mit weniger als 2 Punkten oder ungültige Koordinaten |
| `steps` | nicht 0–300.000 |

`route` und `steps` prüft der Server nach allen anderen Feldern, in dieser Reihenfolge, und meldet die erste verletzte Regel:

| Prüfung | Status | `error` | `field` | `message` |
|---|---|---|---|---|
| `route` ist `[]` | 400 | `VALIDATION_ERROR` | `route` | Die Strecke braucht mindestens einen Abschnitt. |
| mehr als 20.000 Punkte über alle Abschnitte | 400 | `VALIDATION_ERROR` | `route` | Die Strecke darf höchstens 20.000 Punkte haben. |
| ein Abschnitt mit weniger als 2 Punkten | 400 | `VALIDATION_ERROR` | `route` | Jeder Abschnitt der Strecke braucht mindestens 2 Punkte. |
| ein Punkt mit mehr oder weniger als 2 Zahlen, Breite außerhalb −90…90 oder Länge außerhalb −180…180 | 400 | `VALIDATION_ERROR` | `route` | Die Strecke enthält ungültige Koordinaten. |
| `steps` außerhalb 0…300.000 | 400 | `VALIDATION_ERROR` | `steps` | Die Schritte müssen zwischen 0 und 300.000 liegen. |

### GET /activities

Eigener Verlauf, neueste zuerst. Alle Parameter optional:

- `sport=RUNNING`
- `from=2026-10-01`, `to=2026-10-31` (beide einschließlich)

`200`: Liste von `Activity`. Fehler: `400 VALIDATION_ERROR` mit `field` `from` oder `to`, wenn der Wert kein gültiges Datum im Format `JJJJ-MM-TT` ist: „Datum bitte im Format JJJJ-MM-TT angeben.“

### GET /activities/{id}

`200`: `Activity`. Zu sehen sind eigene, öffentliche und „Freunde“-Aktivitäten von Freunden. Fehler: `404 NOT_FOUND`, wenn es die Aktivität nicht gibt oder man sie nicht sehen darf.

### DELETE /activities/{id}

Löscht die Aktivität mit ihrem Foto und ihrer Strecke. `204` ohne Inhalt. Fehler: `403 FORBIDDEN` (fremde Aktivität), `404 NOT_FOUND`.

### PUT /activities/{id}/photo

Body: das Foto als JPEG mit `Content-Type: image/jpeg`, höchstens 200 KB (204.800 Byte) und höchstens 512 Pixel an der längsten Seite. Ersetzt ein vorhandenes Foto. Geht nur bei eigenen Aktivitäten.
`200`: `Activity` mit der neuen `photoVersion`.

Fehler:

| Status | `error` | `field` | `message` |
|---|---|---|---|
| 400 | `VALIDATION_ERROR` | `photo` | Bitte ein Foto im JPEG-Format schicken. |
| 400 | `VALIDATION_ERROR` | `photo` | Das Foto darf höchstens 512 Pixel lang sein. |
| 403 | `FORBIDDEN` | – | Das ist nicht deine Aktivität. |
| 404 | `NOT_FOUND` | – | Aktivität nicht gefunden. |
| 413 | `PAYLOAD_TOO_LARGE` | `photo` | Das Foto ist zu groß. |

Die Größe prüft der Server vor dem Lesen an `Content-Length` und beim Lesen, danach die JPEG-Kennung am Anfang (`FF D8 FF`) und am Ende (`FF D9`) und die Pixelangaben im Kopf des JPEGs, ohne das Bild zu entpacken. Ein abgeschnittenes Foto gilt als kein JPEG.

### GET /activities/{id}/photo?v={photoVersion}

`200`: das Foto als `image/jpeg` mit `Cache-Control: private, max-age=31536000, immutable`. Das Foto sieht, wer die Aktivität sehen darf (wie bei `GET /activities/{id}`). `v` dient nur dem Zwischenspeicher der App, der Server liefert immer das aktuelle Foto.
Fehler: `404 NOT_FOUND` „Foto nicht gefunden.“, wenn es die Aktivität nicht gibt, man sie nicht sehen darf oder sie kein Foto hat.

### DELETE /activities/{id}/photo

Entfernt das Foto. `204` ohne Inhalt, auch wenn keins da war. Fehler: `403 FORBIDDEN` (fremde Aktivität), `404 NOT_FOUND` (Aktivität fehlt).

### GET /activities/{id}/route

`200`
```json
{ "segments": [[[48.1642, 11.6056], [48.1651, 11.6071]], [[48.1702, 11.6123], [48.1710, 11.6140]]] }
```
Die Punkte der Strecke, wie sie beim Anlegen kamen: Abschnitte aus Punkten `[Breite, Länge]`, die nicht verbunden werden. Die Strecke sieht, wer die Aktivität sehen darf (wie bei `GET /activities/{id}`). Fehler: `404 NOT_FOUND` „Strecke nicht gefunden.“, wenn es die Aktivität nicht gibt, man sie nicht sehen darf, sie keine Strecke hat oder die Id keine Zahl ist. Ohne Token `401`.

### GET /map/activities

Eigene Aktivitäten, öffentliche Aktivitäten anderer und „Freunde“-Aktivitäten von Freunden, jeweils nur mit Standort, neueste zuerst.
`200`: Liste von `Activity`.

### GET /achievements

`200`: Liste aller `Achievement`, freigeschaltete mit `unlockedAt`, sortiert nach `threshold`, bei gleicher Schwelle nach `code`. Der Aufruf schaltet auch Achievements frei, die schon erfüllt, aber noch nicht eingetragen sind (z. B. durch Aktivitäten aus der Zeit vor den Achievements).

### GET /progress

`200`
```json
{
  "weeklyGoal": { "type": "MINUTES", "target": 150, "current": 96 },
  "streak": { "current": 3, "longest": 7 },
  "weekDays": [true, true, false, true, false, false, false]
}
```
`weekDays` steht für Montag bis Sonntag der laufenden Woche: Gab es an dem Tag mindestens eine Aktivität?
`streak.current` zählt die Tage in Folge bis heute, ohne Aktivität heute ab gestern. `streak.longest` ist die längste Folge überhaupt.

### GET /leaderboard

Parameter: `period=WEEK|MONTH`, `metric=POINTS|MINUTES`, `scope=ALL|FRIENDS` (Standard: `WEEK`, `POINTS`, `ALL`). Bei `FRIENDS` zählen nur man selbst und die Freunde.

`200`
```json
{
  "period": "WEEK",
  "metric": "POINTS",
  "entries": [
    { "rank": 1, "username": "max_m", "value": 184 },
    { "rank": 2, "username": "lisa", "value": 162 },
    { "rank": 2, "username": "tom", "value": 162 },
    { "rank": 4, "username": "ali", "value": 148 }
  ],
  "me": { "rank": 2, "username": "lisa", "value": 162 }
}
```
Höchstens 50 Einträge, bei gleichem Wert alphabetisch. `me` fehlt, wenn man im Zeitraum keine Aktivität hat. Private Aktivitäten zählen mit, zu sehen sind nur Benutzername und Wert. Fehler: `400 VALIDATION_ERROR` mit `field` `period`, `metric` oder `scope` bei unbekanntem Wert.

### GET /stats

`200`
```json
{
  "thisWeek": { "activities": 3, "minutes": 156, "kcal": 1420 },
  "minutesPerWeek": [ { "weekStart": "2026-08-31", "minutes": 120 } ],
  "activitiesPerSport": [ { "sportCode": "RUNNING", "count": 12 } ],
  "kcalPerMonth": [ { "month": "2026-05", "kcal": 3400 } ],
  "metersPerWeek": [ { "weekStart": "2026-08-31", "meters": 2430 } ],
  "stepsPerWeek": [ { "weekStart": "2026-08-31", "steps": 3120 } ]
}
```
`minutesPerWeek`, `metersPerWeek` und `stepsPerWeek` haben immer 8 Einträge für dieselben Wochen (älteste zuerst, auch mit 0, der letzte ist die laufende Woche), `kcalPerMonth` immer 6 (der letzte ist der laufende Monat). `metersPerWeek` zählt die Länge der Strecken in ganzen Metern, `stepsPerWeek` die Schritte. Eine Aktivität zählt in der Woche, in der sie beginnt, Aktivitäten ohne Strecke bzw. Schritte zählen 0. `activitiesPerSport` enthält nur Sportarten mit Aktivitäten, die häufigste zuerst, bei Gleichstand nach `sportCode`.

### GET /friends

`200`: `Friends`.

### POST /friends/requests

```json
{ "username": "lisa_k" }
```
Schickt eine Freundschaftsanfrage. Groß- und Kleinschreibung zählen nicht, Leerzeichen am Rand auch nicht. Hat `lisa_k` selbst schon angefragt, sind beide sofort befreundet.
`201`: `Friends` mit dem neuen Stand. Fehler mit `field` `username`: `400 VALIDATION_ERROR` (leer oder eigener Name), `404 USER_NOT_FOUND`, `409 ALREADY_FRIENDS`, `409 REQUEST_PENDING` (eigene Anfrage noch offen).

### POST /friends/requests/{username}/accept

Nimmt die Anfrage von `username` an. `200`: `Friends`. Fehler: `404 NOT_FOUND`, wenn von `username` keine offene Anfrage da ist.

### DELETE /friends/requests/{username}

Lehnt die Anfrage von `username` ab oder zieht die eigene an `username` zurück. `200`: `Friends`. Fehler: `404 NOT_FOUND`, wenn zwischen beiden keine Anfrage offen ist.

### DELETE /friends/{username}

Beendet die Freundschaft für beide. `200`: `Friends`. Fehler: `404 NOT_FOUND`, wenn beide nicht befreundet sind.

In allen Pfaden mit `{username}` zählt Groß- und Kleinschreibung nicht. Ein unbekannter Name ergibt dasselbe `404` wie eine fehlende Anfrage oder Freundschaft.
