# Projekttagebuch TouchGrass

Protokoll der Arbeit am Projekt mit Datum. Die Einträge bis zum 18.11.2026 sind rückwirkend aus der Git-Historie, den Entwürfen, den Plänen und den Rückmeldungen aus den Tests entstanden. Ab dem 18.11.2026 bekommt jede erledigte Aufgabe im selben Commit einen Eintrag. Die Kürzel in Klammern sind die Commits.

## 20.10.2026 – Projektstart, Entwurf, M0 Grundgerüst, M1 Konten

- Repository auf GitHub angelegt (`1c3518e`).
- Entwurf für TouchGrass mit Architektur, Datenmodell, REST-API und Meilensteinen geschrieben (`98b33b4`). Das Backend startet ein eingebettetes PostgreSQL statt eines Docker-Containers (`6ad116b`, `6419136`).
- **M0 Grundgerüst:**
  - Backend mit Health-Endpunkt, einheitlichem Fehlerformat, eingebettetem PostgreSQL, Flyway und Sportarten-Tabelle (`cf157dc`, `c800f01`, `c48a1c9`).
  - App in TouchGrass umbenannt (Paket `de.touchgrass`), Retrofit angebunden, Server-Status und Bottom-Navigation mit Platzhalter-Tabs (`0c60afb`, `9a2ce9d`, `a4b7810`, `5df0730`).
  - API-Vertrag `docs/api.md` und README (`fb965e9`).
- **M1 Konten:** Plan (`43d84b8`).
  - Backend: Prüfregeln mit einheitlichen Validierungsfehlern, JWT-Login mit Passwort-Hashing, Registrierung und Login, Profil, Passwort ändern und Konto löschen (`de5f95e`, `2a1fedf`, `70037f1`, `fe074fb`).
  - App: API-Schicht mit einheitlicher Fehlerbehandlung, Token in DataStore mit Auth-Interceptor, Login und Registrierung, Profil und Einstellungen (`607227c`, `00ae625`, `123c7e8`, `3a25247`).

## 21.10.2026 – M2 Aktivitäten, M3 Timer und Karte

- README: Hinweis auf „roten Code“ in Android Studio nach Gradle-Änderungen (`f1e5d81`).
- **M2 Aktivitäten:** Plan (`65ee4b1`).
  - Backend: Rechenregeln für kcal, Punkte, Wochenziel und Berliner Wochen, Endpunkt für Sportarten, Aktivität anlegen mit kcal, Punkten und Wochenziel-Bonus, Verlauf mit Filtern, Details und Löschen (`babe446`, `910af04`, `69109aa`, `7b13280`).
  - App: API für Sportarten und Aktivitäten mit minSdk 26, Eintragen im Plus-Tab, Verlauf mit Filtern und Details mit Löschen (`3a5fc68`, `a872c7f`, `c2d4d88`).
- **M3 Timer und Karte:** Plan (`1dbc4cb`).
  - Aktivitäten mit Standort, Timer mit Pausen in DataStore, Karten-Tab mit Markern und eigenem Standort, Timer-Screen mit Start, Pause und Stopp (`6dfb966`, `a627e7b`, `ed745ef`, `1517935`).
  - Das Formular übernimmt die Werte des Timers, dazu Ortswahl auf der Karte und Verwerfen (`d279473`).

## 26.10.2026 – M4 Erfolge

- **M4 Erfolge:** Plan (`8c96f6d`).
  - Backend: Rechenregeln für Serie, Achievements und Leaderboard-Plätze, Achievements freischalten und auflisten, Wochenziel, Serie und Leaderboard (`8b5a03d`, `5cc2deb`, `58b366e`).
  - App: API, Erfolge-Tab mit Wochenziel, Serie, Achievements und Leaderboard, Dialog bei neuen Achievements nach dem Speichern (`1087d12`, `f480e3a`, `c6d571d`).
- Entwurf: Das Backend startet aus dem Ordner `backend` (`b417148`).
- **Fehler behoben:** Die Karte stürzte ab, wenn es keine Marker gab. Lösung: spatialk 0.6.1 (`7ab9af9`).

## 27.10.2026 – M5 Statistik und Feinschliff, M6 Ab in die Cloud

- **Fehler behoben:** Ein zweiter Start des Backends beendete die Datenbank des laufenden. Jetzt bricht der zweite Start ab (`4d790df`).
- **M5 Statistik und Feinschliff:** Plan (`9eb6a45`).
  - Sportarten Badminton, Golf und Hockey als Migration V5 (`8316fc1`).
  - Statistik-Rechnung für die Woche, acht Wochen, Sportarten und sechs Monate, Endpunkt `GET /stats`, Abruf in der App, Statistik-Screen mit drei Säulendiagrammen (`b0d5782`, `c7edd69`, `a0ae20c`, `db3de56`, `f2e3a77`).
  - Profil zeigt die Zahlen dieser Woche, „Erneut versuchen“ und Hinweise bei fehlenden Daten (`2fb5134`, `7a2831c`).
  - Doku: Warum PostgreSQL, Datenschutz, Bewusste Grenzen, Testcheckliste (`4c42376`).
- **M6 Ab in die Cloud:**
  - `render.yaml` über GitHub angelegt (`e9d4034`, `d0c5319`, zusammengeführt in `a6c0694`).
  - Entwurf für den Betrieb mit Render und Neon, Plan (`c422063`, `f05bc50`, `6afb247`).
  - Backend als Docker-Dienst für Render, App spricht das Backend bei Render an und wartet bis zu zwei Minuten, Hinweis beim Aufwachen des Servers (`0a87f77`, `f9c59f2`, `152977a`).
  - Doku: Backend in der Cloud, App auf andere Handys bringen (`f3e2bd5`).

## 29.10.2026 – Datenbank bei Neon anbinden

- **Problem:** Die Verbindung zu Neon schlug fehl. `DB_USER` und `DB_PASSWORD` wurden mit der Anmeldung bei Neon verwechselt. Lösung: Die Doku stellt das klar, und das Backend nimmt jetzt die Verbindungszeile von Neon so, wie Neon sie anzeigt (`ac001bd`, `faed274`).

## 02.11.2026 – Feste Cloud-Adresse, Entwurf Freunde

- Die App spricht das Backend unter `touchgrass-backend-pfz7.onrender.com` an (`9e6624d`).
- App-Icon aus dem TouchGrass-Logo (`728f1b4`).
- Entwurf und Plan für das Stretch Goal Freunde (`838a53f`, `bd65d0e`).

## 03.11.2026 – M7 Freunde, Sportart-Auswahl, Health-Check

- **M7 Freunde:**
  - Backend: Freundschaften anfragen, annehmen, ablehnen und beenden, Sichtbarkeit „Freunde“ auf der Karte und in den Details, Leaderboard unter Freunden (`bc5641b`, `faf7598`, `37f2244`).
  - App: Freunde in der Schnittstelle, Freunde-Screen im Profil, Hinweis auf offene Anfragen, Freunde im Formular, in den Details und auf der Karte, Leaderboard-Umschalter (`df1a486`, `8f3bb34`, `0f8eeb7`, `307165f`, `d15f719`).
  - Doku: README, Testcheckliste und Entwurf (`cdea0ef`).
- **Sportart-Auswahl:** Dropdown mit Live-Suche, deutsch sortiert, Umlaute und ß egal (`8ab00ea`). Die inzwischen 25 Sportarten aus der Neon-Datenbank als Migration V7 (`b0e9797`).
- **Problem:** Im Test zeigte das Freunde-Leaderboard alle Nutzer. Ursache: Render hatte den neuen Stand nicht gebaut. Nach einem Manual Deploy funktionierte es.
- Der Health-Check nennt jetzt den laufenden Commit, damit sich das nach jedem Push prüfen lässt (`3613544`).

## 04.11.2026 – Abnahme M7, Code-Analyse, Zeitgrenzen

- Test aller Funktionen mit zwei Handys und zwei Konten: alles funktioniert.
- **Problem gelöst:** Render baute nach einem Push nicht von selbst, weil das Repository dem Kollegen gehört und die Render-App bei GitHub nur im Konto von Nils installiert war. Nach dem Eintragen der Zugangsdaten des Repo-Besitzers bei Render baute Render den nächsten Push von selbst (geprüft mit `d334c0f`).
- Wissensgraph des Codes mit graphify erstellt und ausgewertet: Weg des Login-Tokens, Weg der Fehlermeldungen, Ablauf vom Speichern bis zum Achievement-Dialog. Der Graph bleibt lokal (`6f944dd`).
- Zeitgrenzen geprüft (Mitternacht, Zeitumstellung, Jahreswechsel): alles korrekt. Zwei Tests für die Zeitumstellung im März und den Jahreswechsel ergänzt (`d334c0f`).
- Einstellungen für JSON-Schemas in Android Studio (`3d28cd3`), Git-Hooks von graphify wieder entfernt (`7615b51`).

## 18.11.2026 – Farben, Entwurf Fotos, Beginn der Projektdokumentation

- **App-Farben:** drei Farbschemata aus den Logo-Farben berechnet und verglichen, Variante A gewählt. Die App nutzt keine Farben vom Hintergrundbild mehr (`33053c6`).
- **Entwurf Fotos:**
  - Speicherort geklärt: Render löscht Dateien bei jedem Neustart, Neon bietet 1 GB, deshalb kommen die Fotos in die Datenbank.
  - Recherche zu Coil, Ktor, Exposed sowie Fotoauswahl und Kamera unter Android. Entwurf abgestimmt (`b4f00a6`).
- Übergabe-Dokument `docs/uebergabe.md` und Arbeitsregeln `CLAUDE.md` für neue Chats (`31ea7bd`).
- Projektdokumentation begonnen: Markdown unter `docs/projektdoku/`, mit diesem Projekttagebuch.
- Leitfaden der Berufsschule ausgewertet: Die Vorgaben stehen in `vorgaben.md`, die Gliederung der Dokumentation danach in `dokumentation.md`.
- Projektdokumentation rückwirkend geschrieben:
  - Fakten zu allen Meilensteinen aus Git-Historie, Plänen und Entwürfen gesammelt und gegen die Quellen geprüft.
  - Kapitel 1 bis 7 mit Abkürzungs- und Literaturverzeichnis sowie Anhang verfasst. Einleitung, Ausgangslage und Schluss nach den Angaben des Teams zu Thema, Idee und Arbeitsteilung.
  - Text aus vier Blickwinkeln geprüft (Fakten, Sprache, Struktur und Umfang, Bewertung durch die Lehrkraft) und auf rund 5.000 Wörter gekürzt, damit er mit Tabellen und Abbildungen in 20 Seiten passt.
- **Plan M8 Fotos:**
  - Umsetzungsplan mit acht Aufgaben geschrieben: Backend zum Hochladen, Abrufen und Entfernen, in der App Bildladen, Verkleinern, Formular, Details, Verlauf und Karte, zum Schluss die Doku.
  - Jede Aufgabe vorab in einer Kopie des Repositorys Schritt für Schritt durchgespielt.
  - Plan aus sechs Blickwinkeln geprüft (Abgleich mit der Probe, Entwurf und Vorgaben, Android zur Laufzeit, Sicherheit im Backend, Ausführbarkeit, Doku), jeder Befund von zwei weiteren Prüfungen gegengeprüft. Die bestätigten Befunde sind eingearbeitet, etwa: Das Backend erkennt abgeschnittene Fotos, und ein im Hintergrund gespeichertes Formular kommt nach dem Beenden der App nicht wieder. Danach waren in der Kopie 137 Tests im Backend und 132 in der App grün, Lint meldete keine Fehler.
  - Übergabe auf den Stand mit Plan gebracht.

## 23.11.2026 – M8 Fotos

- **M8 Fotos, Backend:** Fotos hochladen und entfernen (`PUT` und `DELETE /api/activities/{id}/photo`), die API-Doku vorher angepasst. Migration V8 mit der Tabelle `activity_photos`, der Sequenz `photo_versions` und der Spalte `activities.photo_version`. Der Server lehnt Fotos über 200 KB mit 413 ab und prüft JPEG-Kennung und Seitenlänge (höchstens 512 Pixel), ohne das Bild zu entpacken.
- **M8 Fotos, Backend:** Foto abrufen (`GET /api/activities/{id}/photo`) mit derselben Sichtbarkeitsregel wie die Details, als `image/jpeg` mit `Cache-Control: private, max-age=31536000, immutable`. Ohne Foto oder ohne Sicht antwortet der Server mit 404, nie mit 401.
- **M8 Fotos, App – Schnittstelle und Bildladen:** Die App kennt `photoVersion` und kann Fotos hochladen und entfernen. Coil 3.3.0 lädt Bilder über denselben OkHttp-Client wie die API, damit das Login mitgeht. Jedes Abmelden leert den Bildzwischenspeicher, auch nach „Konto löschen“ und nach einem 401.
- **M8 Fotos, App – Foto auswählen und verkleinern:** Galerie über Androids Fotoauswahl, Kamera über die Kamera-App mit eigenem FileProvider, beides ohne neue Berechtigung. Die App verkleinert das Foto im Hintergrund auf höchstens 512 Pixel, dreht es nach der EXIF-Angabe und speichert es ohne Zusatzdaten und Ultra-HDR-Anteil als JPEG mit höchstens 200 KB. Neue Bibliothek androidx.exifinterface 1.4.2.
- **M8 Fotos, App – Foto im Formular:** Foto beim Eintragen aus der Galerie oder mit der Kamera, mit Vorschau und „Entfernen“. Die App lädt das Foto nach dem Speichern der Aktivität hoch. Klappt das nicht, bleibt die Aktivität gespeichert, und die App sagt Bescheid. Formular und Foto bleiben erhalten, wenn Android die App beendet, während die Kamera offen ist.
- **M8 Fotos, App – Foto in den Details:** Foto groß in den Details. Bei eigenen Aktivitäten lässt es sich hinzufügen, ändern und nach einer Rückfrage entfernen.
- **M8 Fotos, App – Verlauf und Karte:** Vorschaubild im Verlauf und Foto im Fenster eines angetippten Markers auf der Karte.

## 25.11.2026 – Gesamtprüfung und Nachbesserung M8

- **Gesamtprüfung M8 (23.11.):** Den Code von M8 als Ganzes geprüft, getrennt nach Backend, App und dem Vertrag zwischen beiden, mit Lint, und jeden Befund gegengeprüft. Backend und Schnittstelle waren in Ordnung, die App brauchte Korrekturen. Wichtigster Befund: Scheitert nach dem Speichern das Hochladen, geht ein Foto aus der Kamera verloren, obwohl die App „Du kannst es in den Details erneut hinzufügen.“ meldet. Dazu kamen ein möglicher Absturz beim Leeren des Bildzwischenspeichers und viele kleinere Punkte, alle am Code geprüft und eingeordnet.
- **Entscheidungen zur Nachbesserung:** Alle Korrekturen für mehr Robustheit und die fehlenden Tests kommen vor dem Abschluss von M8. Die App behält ein Foto bis zum erfolgreichen Hochladen und bietet in den Details „Foto erneut hochladen“ an. Fotoreste verschwinden beim Abmelden und bei „Verwerfen“, und die Fotos der App gehen nicht mehr in die Datensicherung von Android. Bewusst so bleiben der Weg des Login-Tokens, weil Coil nur Adressen des eigenen Servers lädt, und die Reihenfolge der Sperren im Backend.
- **Entwurf Fotos und Arbeitsregeln:** Der Entwurf beschreibt das neue Verhalten, `CLAUDE.md` nennt bei der Regel zu 401 und 400 jetzt auch 413 für zu große Fotos.
- **Plan Nachbesserung M8:** Umsetzungsplan mit fünf Aufgaben geschrieben: Backend-Tests schärfen, Robustheit der App, fehlende Tests in Formular und Details, Fotoreste aufräumen und Foto bis zum Hochladen behalten mit „Foto erneut hochladen“. Code, Anker und Testzahlen sind gegen den Stand des Repositorys abgeglichen. Task 8 des Plans M8 angepasst, damit README, Testcheckliste (neuer Prüfpunkt „Foto erneut hochladen“), Hauptentwurf, Projektdokumentation und Übergabe danach den neuen Stand beschreiben.
- **Nachbesserung M8, Backend-Tests:** Drei Tests sind neu: Entfernen trifft nur das Foto dieser Aktivität, schon ein angekündigter `Content-Length` über 200 KB ergibt 413, und ein kleines JPEG mit riesigen Pixelangaben wird abgelehnt, ohne dass der Server es entpackt. Der Test zu fremden Aktivitäten arbeitet jetzt mit einem vorhandenen Foto, das unverändert bleibt, und jede Antwort beim Hochladen wird geprüft. Eine Gegenprobe mit vier eingebauten Fehlern machte genau diese Tests rot. Backend 140 Tests.
- **Nachbesserung M8, App – Robustheit:** Scheitert beim Abmelden das Leeren des Bildzwischenspeichers, schreibt die App den Fehler ins Log, statt abzustürzen; das Abmelden läuft auch bei jedem Start ohne Anmeldung. Fotos werden beim Verkleinern nach sRGB umgerechnet und immer mit 8 Bit je Farbkanal als JPEG gespeichert. Scheitert das Speichern oder bleibt das JPEG über 200 KB, meldet die App „Dieses Bildformat wird nicht unterstützt.“ und loggt die Ursache. Bilder laden über eine eigene Warteschlange, Login und Verbindungen teilen sie weiter mit der API. Beim Fotowechsel in den Details erscheint kein Hinweis mehr, dass der Server aufwacht. App 135 Tests.
- **Nachbesserung M8, App – fehlende Tests:** Fünf ViewModel-Tests sind neu: Scheitert schon das Anlegen der Aktivität, bleibt das Foto im Formular; solange ein Foto vorbereitet wird, schickt „Speichern“ nichts; „Keine Kamera-App gefunden.“ erscheint im Formular und in den Details; scheitert das Entfernen, bleibt das Foto. Dazu prüfen die Details, dass ein gescheitertes Hochladen ein vorhandenes Foto stehen lässt und dass nach einem nicht lesbaren Bild kein Ladekreis stehen bleibt. Der Test-Fake für das Vorbereiten von Fotos kann jetzt warten. App 140 Tests.
- **Nachbesserung M8, App – Fotoreste:** Die Fotos der App liegen jetzt in einem Ordner, der nicht in die Datensicherung von Android geht. Jedes Abmelden, auch durch „Konto löschen“ oder ein 401, löscht diese Fotos und übrig gebliebene Kamera-Aufnahmen. „Verwerfen“ im Formular löscht ein gewähltes Foto sofort. App 141 Tests.
- **Nachbesserung M8, App – Foto bis zum Hochladen:** Scheitert das Hochladen eines Fotos an Netz oder Server, behält die App es unter der Nummer der Aktivität, auch wenn man den Screen verlässt oder Android die App beendet. Die Details der eigenen Aktivität bieten dann „Foto erneut hochladen“ an. Klappt das Hochladen, lehnt der Server das Foto ab oder wird die Aktivität gelöscht, löscht die App die Datei. So geht auch ein Foto aus der Kamera nicht mehr verloren, und die Meldung „Du kannst es in den Details erneut hinzufügen.“ stimmt. Neue Klasse `PendingPhotos` mit eigenen Tests. App 150 Tests.

## 30.11.2026 – Abschluss M8 Fotos

- **Gesamtprüfung der Nachbesserung:** Den Stand nach der Nachbesserung als Ganzes geprüft, getrennt nach Korrektheit, Android und Datenschutz, Entwurf und Vertrag sowie der geplanten Doku, und jeden Befund gegengeprüft. In einer Kopie des Repositorys liefen 23 absichtlich eingebaute Fehler gegen die Tests, 15 fielen auf. Nichts war kritisch. Entschieden: Die fehlenden Tests kommen dazu. Die Grenzen beim Verlassen des Formulars während „Speichern …“ und rund um ein wartendes Foto beschreibt der Abschluss von M8, der Code bleibt. Abb. 5 und Kapitel 3.5 der Projektdoku, ein Kommentar und die Fehlerregel in `CLAUDE.md` werden genauer.
- **Kommentar und Fehlerregel:** Der Kommentar zum Umrechnen nach sRGB nennt jetzt die Pixelformate, in denen Fotos mit mehr als 8 Bit je Kanal ankommen. Die Regel zu den Fehlerstatus in `CLAUDE.md` passt zu `docs/api.md`: 401 gibt es auch beim falschen Login, 400 mit Feldname bei Eingabefehlern.
- **Tests nach der Gesamtprüfung:** Zwei Tests sind neu: Bricht das Hochladen ab, wartet das Foto weiter unter der Nummer der Aktivität, und „Verwerfen“ löscht das Foto, bevor der Timer zurückgesetzt ist. Fünf Prüfungen sind schärfer: Scheitert das Löschen der Aktivität, bleibt ein wartendes Foto, ebenso bei „Foto entfernen“; eine Ablehnung ohne JSON löscht es. Scheitert das Speichern des JPEGs, gibt es kein Ergebnis, auch wenn eine niedrigere Qualität klappen würde, und „Keine Kamera-App gefunden.“ steht nur am Foto. In der Kopie fiel jede neue Prüfung bei ihrem eingebauten Fehler durch. App 152 Tests.
- **Entwurf Fotos, Grenzen:** Der Fotos-Entwurf nennt dieselben Grenzen, die Task 8 des Plans M8 in README und Hauptentwurf einträgt. Vor dem Speichern löscht „Verwerfen“ ein gewähltes Foto sofort. Wer das Formular während des Speicherns verlässt, auch mit „Verwerfen“, bekommt unter Umständen eine gespeicherte Aktivität ohne Foto und ohne „Foto erneut hochladen“. Die Details zeigen ein wartendes Foto nicht an und bieten „Foto erneut hochladen“ nach einem Abbruch auch dann an, wenn der Server das Foto schon hat. Lädt das Formular nach einem Tab-Wechsel noch hoch, zeigen offene Details das Ergebnis erst nach erneutem Öffnen. Löschen der Aktivität auf demselben Handy löscht auch das wartende Foto, wenn man in den Details die Antwort des Servers abwartet. Der Code bleibt, wie er ist.
- **Plan M8, Task 8 nach der Gesamtprüfung:** Task 8 erwartet jetzt 152 Tests in der App. Nach Task 8 nennen README und Hauptentwurf die Grenzen beim Verlassen des Formulars während „Speichern …“ und rund um ein wartendes Foto. Der Hauptentwurf sagt dann, dass „Verwerfen“ ein Foto vor dem Speichern löscht, die Übergabe, dass ein Foto nach Netz- oder Serverfehlern wartet. Abb. 5 zeigt dann das Hochladen über `PendingPhotos`, Kapitel 3.5 auch das spätere Hinzufügen, und die Übergabe übernimmt die Fehlerregel aus `CLAUDE.md`. Unter „Offene Punkte“ nennt die Übergabe die Prüfungen von Hand aus der Gesamtprüfung, die nach dem Push einmal durchzugehen und im Projekttagebuch festzuhalten sind. Alle Ersetzungen von Task 8 sind gegen den Stand des Repositorys durchgespielt.
- **M8 Fotos abgeschlossen:** README (Datenschutz, Bewusste Grenzen), Testcheckliste mit neuem Abschnitt „8. Fotos“, Hauptentwurf, Übergabe und Projektdokumentation auf den Stand mit Fotos gebracht. Beide Testsuiten komplett grün: 140 Tests im Backend, 152 in der App. Offen sind Push, der Test mit zwei Handys und die Prüfungen von Hand aus der Übergabe.

## 01.12.2026 – Test der Fotos, Nachträge zur Doku, Reiter unter Erfolge, M9 Strecke und Schritte

- **Prüfung der Doku aus Task 8 des Plans M8:** M8 ist seit dem 25.11. bis einschließlich `6eac7cd` gepusht, damit auch alle Änderungen unter `backend/`. `/api/health` nennt am 01.12. den Commit `095ff45`, Render führt also das Backend mit Fotos aus. Weil das Backend Flyway vor dem Start des Servers ausführt und bei Render über `DB_URL` mit Neon verbunden ist, ist auch die Migration V8 für Fotos bei Neon eingespielt. Die Commits seit dem 30.11. sind noch nicht gepusht und ändern nichts unter `backend/`. Da `render.yaml` den Ordner `backend` als Wurzel des Dienstes festlegt, wird Render für sie nicht neu bauen, wie schon beim Push von `6eac7cd`. Übergabe und Projekttagebuch nennen deshalb keinen Deploy mehr als offen. Übergabe und Projektdokumentation sagen jetzt übereinstimmend, dass nur ein Push mit Änderungen unter `backend/` einen Neubau auslöst. Das Fazit sagt jetzt, dass die Foto-Funktion umgesetzt und automatisiert getestet ist und ihr Test mit zwei Handys noch aussteht. In der Testcheckliste stehen die letzten vier Punkte von Abschnitt 8 unter „Nur zum Testen (nicht vorführen)“, weil sie Rechner, Flugmodus oder die Einstellungen des Handys voraussetzen oder darauf aufbauen.
- **Datum in der Projektdoku:** Kapitel 5.3 nennt jetzt wie Projekttagebuch und Übergabe den 04.11.2026 als Tag, an dem das Team die Zugangsdaten des Repository-Besitzers bei Render hinterlegt hat. Der Satz zum Health-Check nennt keinen Zeitpunkt mehr, denn den laufenden Commit meldet `/api/health` schon seit dem 03.11.2026.
- **Test der Fotos von Hand:** Vorher hat das Team die Commits seit dem 30.11. gepusht und beide Handys aktualisiert, Render baute dafür wie erwartet nicht neu. Abschnitt „8. Fotos“ der Testcheckliste lief auf zwei Handys ohne Fehler, auch der Teil „Nur zum Testen“. Die unlesbare Testdatei `kaputt.jpg` erscheint in der Fotoauswahl, beim Auswählen meldet die App wie erwartet „Dieses Bildformat wird nicht unterstützt.“ Auch die Prüfungen von Hand aus der Übergabe ergaben auf den Handys keinen Befund: Abbruch beim Hochladen, Farben von HDR- und Display-P3-Fotos, Beschriftung der Knöpfe auf dem schmalsten Handy. Ein Foto im Format von etwa 16:9 wurde nicht quadratisch. Das ist so vorgesehen: Fotos behalten ihr Seitenverhältnis, Details und Karte zeigen sie ganz in einem Rahmen 4:3, nur das Vorschaubild im Verlauf ist quadratisch. Hauptentwurf und Fotos-Entwurf sagen das jetzt genauer. Drei weitere Prüfungen führte Claude Code am Emulator (Android 17) durch: Bei `kaputt.jpg` schreibt die App „Foto nicht lesbar“ mit der Ursache ins Log. Scheitert im Flugmodus das Hochladen von `logo.png`, wartet das Bild als JPEG mit weißem statt durchsichtigem Grund unter `no_backup/photos/pending/{id}.jpg`. Nach dem Abmelden fehlen `no_backup/photos` und `cache/camera`, und nach einem Neustart zeigt die App ohne Absturz „Anmelden“. Projektdokumentation und Übergabe nennen jetzt den Test vom 01.12.2026. Nicht geprüft ist, ob Fotos im Hochformat unter Android 8.0 und 8.1 aufrecht stehen, weil das Team diese rund neun Jahre alten Versionen für kaum noch verbreitet hält.
- **Farben angesehen:** Das Farbschema aus dem Logo vom 18.11. passt auf beiden Handys. Der offene Punkt dazu in der Übergabe entfällt.
- **Reiter unter Erfolge:** Beim Test stand der Reiter „Achievements“ auf einem Handy in zwei Zeilen, „Achievement“ und darunter „s“. Ursache: Die drei Reiter teilen sich die Breite, Material 3 lässt je Reiter 16 dp Rand, und ein Wort, das nicht in die Zeile passt, bricht Android zeichenweise um. Die Reitertitel bleiben jetzt einzeilig. Fehlt Platz, wird ihre Schrift bis 10 sp kleiner und erst danach gekürzt. Auf dem Handy geprüft, die Testcheckliste prüft es unter „Achievements“ mit (`46170fd`).
- **Entscheidungen und Termine:** Der Wochenziel-Bonus bleibt, wie er ist: Wird die Aktivität gelöscht, die ihn bekommen hat, ist er für diese Woche meist weg. Die Projektdokumentation ist laut Teams voraussichtlich am 22.01.2027 abzugeben. Als Nächstes kommen GPS-Tracking und ein Schrittzähler, die Präsentation bereitet das Team früh vor.
- **M9 Strecke und Schritte, Entscheidungen und Plan:** Ohne eigenen Entwurf entschieden: Ein Hintergrunddienst mit Benachrichtigung zeichnet je nach Sportart Strecke und Schritte auf, mit Bordmitteln von Android ohne Google-Play-Dienste. Die Strecke geht beim Speichern mit, liegt als JSON in `activity_routes` und ist sichtbar wie die Aktivität. Punkte, kcal, Wochenziel und Leaderboard zählen weiter nur die Dauer, neu sind Kilometer und Schritte pro Woche und vier Achievements. Umsetzungsplan mit elf Aufgaben geschrieben, aus mehreren Blickwinkeln geprüft und die gegengeprüften Befunde eingearbeitet.
- **M9 Strecke und Schritte, Backend – API-Doku, Migration und Kennzeichen:** Die API-Doku beschreibt vorab alle Änderungen von M9: `route` und `steps` beim Anlegen mit ihren Prüfregeln, `distanceM`, `steps` und `hasRoute` an jeder Aktivität, den neuen Abruf `GET /api/activities/{id}/route`, Meter und Schritte pro Woche in der Statistik und die Kennzeichen `tracksRoute` und `countsSteps` der Sportarten. Migration V9 legt fest, welche Sportarten Strecke und Schritte aufzeichnen (Gehen, Joggen, Wandern und Golf beides, Radfahren, Reiten, Rudern und Skifahren nur die Strecke), ergänzt die Aktivitäten um `distance_m` und `steps`, legt die Tabelle `activity_routes` an und bringt vier Achievements mit den neuen Regeltypen `TOTAL_DISTANCE_KM` und `TOTAL_STEPS`. Backend 142 Tests.
- **M9 Strecke und Schritte, Backend – Anlegen mit Strecke und Schritten:** `POST /api/activities` nimmt `route` und `steps` an und prüft sie: höchstens 20.000 Punkte, jeder Abschnitt mindestens 2 Punkte, gültige Koordinaten, 0 bis 300.000 Schritte, sonst 400 am Feld. Der Server rechnet die Distanz nach Haversine, ohne die Abschnitte zu verbinden, und speichert Aktivität und Strecke in einer Transaktion. Jede Aktivität nennt jetzt `distanceM`, `steps` und `hasRoute`. Distanz und Schritte zählen für die neuen Achievements, Punkte und kcal rechnen weiter nur mit der Dauer. Wer eine Aktivität oder sein Konto löscht, löscht auch die Strecke. Backend 152 Tests.
- **M9 Strecke und Schritte, Backend – Strecke abrufen, Meter und Schritte pro Woche:** `GET /api/activities/{id}/route` liefert die Strecke mit derselben Sichtbarkeitsregel wie Details und Fotos. Ohne Sicht, ohne Strecke oder ohne Aktivität antwortet der Server mit 404 „Strecke nicht gefunden.“, nie mit 401. Die Statistik nennt zusätzlich Meter und Schritte für dieselben acht Wochen wie die Minuten, mit Wochengrenzen in Berliner Zeit. Backend 159 Tests.
- **M9 Strecke und Schritte, App – Schnittstelle und Zahlenformate:** Die App kennt die neuen Felder der API: ob eine Sportart Strecke und Schritte aufzeichnet, Strecke und Schritte beim Anlegen, Distanz, Schritte und `hasRoute` an jeder Aktivität sowie Meter und Schritte pro Woche in der Statistik. Die Strecke einer Aktivität lädt sie über `GET /api/activities/{id}/route`. Neue Zahlenformate: Kilometer mit Komma und kaufmännisch gerundet („2,43 km“), Schritte mit Tausenderpunkt („3.120 Schritte“, in der Einzahl „1 Schritt“). App 157 Tests.
- **M9 Strecke und Schritte, App – Aufzeichnung und Zwischenspeicher:** Die Regeln der Aufzeichnung stecken in der Klasse `Track`, ohne Android und mit Tests: Punkte mit mehr als 25 m Ungenauigkeit oder weniger als 5 m Abstand zum letzten fallen weg, jede Pause beginnt einen neuen Abschnitt, Schritte zählen ab dem Wert des Schrittzählers beim Start und bei „Weiter“, auch nach einem Neustart des Handys. Gespeichert werden höchstens 20.000 Punkte, gesendet höchstens 300.000 Schritte, die Distanz rechnet die App wie das Backend. `TrackStore` schreibt die Aufzeichnung laufend als JSON in die Datei `track.json`, über eine Zwischendatei, damit nie eine halb geschriebene Datei liegen bleibt; eine kaputte Datei gilt als keine Aufzeichnung, und ein Schreibfehler beendet die Aufzeichnung nicht, er geht an einen Rückruf. App 168 Tests.
- **Plan M9 nach der Prüfung von Task 5:** Ein Schreibfehler beim Zwischenspeicher `track.json` bleibt nicht mehr unbemerkt: `TrackStore` meldet ihn an einen Rückruf, die App schreibt ihn ins Log, und die Aufzeichnung läuft im Speicher weiter. Bei gleichem Zählerstand schreibt die App die Datei nicht neu. Dafür kommt ein Test dazu, nach M9 hat die App also 196 statt 195 Tests; der Plan nennt die neuen Zahlen.
- **M9 Strecke und Schritte, App – Hintergrunddienst:** Neuer Foreground Service `RecordingService` vom Typ `location|health`. Er liest den Standort alle 5 Sekunden über den `LocationManager` von Android und die Schritte über den Schrittzähler des Handys und schreibt beides in den Zwischenspeicher. Seine Benachrichtigung „TouchGrass zeichnet auf“ zeigt die Sportart und die laufende Zeit, ein Tipp darauf öffnet den Timer. Beendet Android den Dienst, startet die App ihn beim nächsten Öffnen neu, solange der Timer läuft. Abmelden beendet die Aufzeichnung und löscht ihren Zwischenspeicher, der Timer bleibt. Neu im Manifest sind die Berechtigungen für den Dienst, „Körperliche Aktivität“ und Benachrichtigungen, nicht aber Standort im Hintergrund. Noch startet nichts den Dienst, das kommt mit dem Timer. App 171 Tests.
