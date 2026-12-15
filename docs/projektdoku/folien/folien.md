# Folien der Präsentation

Inhalt und Sprechernotizen der 14 Folien für die 20 Minuten und der 9 Reservefolien. `bauen.ps1` baut daraus die PPTX, `pruefen.ps1` prüft beides. Grundlage sind das Konzept `docs/projektdoku/praesentation.md` und die Projektdokumentation. Platzhalter in eckigen Klammern sind offene Punkte des Konzepts.

## Folie 1 · titel · 1 · Michael
Titel: TouchGrass
Untertitel: Standalone-Applikation für sportliche Tätigkeiten
Zeile 1: Nils Appel und Michael Lafutkin
Zeile 2: Staatliche Berufsschule Lauingen
Zeile 3: Präsentation am [Datum laut Teams]
Notizen:
Michael · 0:35
Regie: Folie 1 steht schon vor Beginn. Michael spricht, Nils steht daneben.

Guten Tag! Wir sind Nils Appel und Michael Lafutkin und stellen Ihnen TouchGrass vor, unsere Standalone-Applikation für sportliche Tätigkeiten, also eine einzige App mit allen Funktionen.

Offen gesagt: Einen externen Auftraggeber gibt es nicht, die Anforderungen haben wir selbst festgelegt. Wir stellen die App deshalb einer Familie oder einem Freundeskreis vor.

Der Name greift die englische Redewendung „touch grass“ auf, die jemanden auffordert, nach draußen zu gehen.
Quellen: docs/projektdoku/praesentation.md:7-9; docs/projektdoku/praesentation.md:41; docs/projektdoku/praesentation.md:43; docs/projektdoku/praesentation.md:49; docs/projektdoku/dokumentation.md:13-17; docs/projektdoku/dokumentation.md:51; docs/projektdoku/dokumentation.md:55; docs/projektdoku/dokumentation.md:105

## Folie 2 · inhalt · 1 · Michael
Titel: Sieben Teile, zweimal live, danach Ihre Fragen
Kapitel: 1 | 🎯 | Anliegen | Was Familie und Freundeskreis brauchen und was wir liefern | Michael
Kapitel: 2 | ➕ | Festhalten | Vorführung: Bewegung festhalten und Kalorien schätzen | Nils
Kapitel: 3 | 👥 | Vergleichen | Vorführung: Vergleichen und Daten schützen | Michael
Kapitel: 4 | ✅ | Soll-Ist | Plan und Ergebnis im Vergleich, unser Vorgehen | Michael
Kapitel: 5 | 🛠️ | Technik | Wie TouchGrass gebaut ist | Nils
Kapitel: 6 | 🤖 | KI | Einsatz von KI und wie wir geprüft haben | Nils
Kapitel: 7 | 🏁 | Fazit | Fazit, Grenzen, Kosten und Empfehlung | Michael
Kapitel: Reserve | 💬 | Fragen | Ihre Fragen, dazu Folien zum Nachschlagen | Nils und Michael
Notizen:
Michael · 0:15
Unser Weg durch die 20 Minuten: erst die Anliegen, dann zweimal live. Danach Soll-Ist, also Plan und Ergebnis, dann Technik, KI und Fazit, zum Schluss Ihre Fragen.
Quellen: docs/projektdoku/praesentation.md:17-26; docs/projektdoku/praesentation.md:32-33; docs/projektdoku/praesentation.md:42

## Folie 3 · karten · 1 · Michael
Titel: Familie und Freundeskreis haben vier Anliegen
Karte: ⏱️ | Bewegung festhalten | Per Timer oder nachträglich, je nach Sportart mit Strecke und Schritten
Karte: 🔥 | Kalorien schätzen | Ohne Messgerät, nur über das Körpergewicht und einen Kennwert je Sportart
Karte: 🏆 | Vergleichen, anspornen | Konten auf gemeinsamem Server, Freunde, Leaderboard, Achievements, Wochenziel, Serie
Karte: 🔒 | Daten schützen | Gewicht und Orte sind persönlich: jede Aktivität privat, für Freunde oder öffentlich
Fußzeile: Standalone: eine App mit allen Funktionen, dazu unser Backend in der Cloud – deshalb braucht sie Internet
Notizen:
Michael · 0:45
Erstens: Bewegung festhalten, per Timer oder nachträglich, je nach Sportart mit Strecke und Schritten.

Zweitens: Kalorien schätzen, ohne Messgerät nur über das Körpergewicht und einen Kennwert je Sportart.

Drittens: sich vergleichen und anspornen, mit Freunden, einem Leaderboard, also einer Rangliste, Achievements, also Auszeichnungen, einem Wochenziel und einer Serie von Sporttagen in Folge.

Viertens: Daten schützen, denn Gewicht und Orte sind persönlich. Jede Aktivität ist privat, für Freunde oder öffentlich.

Konten und Auswertungen verwaltet unser Backend, ein Serverprogramm in der Cloud, also bei einem Anbieter im Internet. Deshalb braucht die App Internet.
Quellen: docs/projektdoku/praesentation.md:44-49; docs/projektdoku/dokumentation.md:53-55; docs/projektdoku/dokumentation.md:65

## Folie 4 · tabelle · 1 · Michael
Titel: Erst das Muss, dann die Wünsche, manches bewusst nicht
Spalten: Kriterium | Art
Zeile: Konto: registrieren, anmelden, löschen | Muss
Zeile: Aktivitäten mit kcal, Timer, Karte, Verlauf | Muss
Zeile: Erfolge und Statistik | Muss
Zeile: Betrieb des Backends in der Cloud | Muss
Zeile: Freunde und Fotos | Wunsch
Zeile: Strecke und Schritte | Wunsch
Zeile: Höhenmeter, Navigation, Offline-Betrieb | Abgrenzung
Quelle: Eigendarstellung nach Tab. 1 der Projektdokumentation
Notizen:
Michael · 0:25
Daraus ergibt sich der Lieferumfang. Die Musskriterien bilden das MVP, den kleinsten sinnvoll nutzbaren Umfang, vom Konto bis zum Betrieb in der Cloud. Wunschkriterien sind Freunde, Fotos, Strecke und Schritte. Bewusst nicht vorgesehen sind Höhenmeter, Navigation und ein Betrieb ohne Internet.

Überleitung: Jetzt live: Nils erklärt, wie man Bewegung festhält und Kalorien schätzt.

Regie: Sprecherwechsel: Nils spricht, Michael nimmt Handy 1. Weiter zur Vorführfolie mit den Handyfenstern.
Quellen: docs/projektdoku/praesentation.md:50; docs/projektdoku/dokumentation.md:81-97

## Folie 5 · vorfuehrung · 2 · Nils
Titel: 45 Minuten Joggen bei 80 kg ergeben ~480 kcal
Punkt: 🔥 | 8,0 × 80 kg × 0,75 h = 480 kcal | kcal = MET × Gewicht in kg × Stunden (Vgl. Herrmann, Stephen D. et al., 2024, S. 6–12)
Punkt: ⭐ | 125 Punkte | 45 für die Minuten, 10 für die Aktivität, 20 für die neue Sportart, 50 für das Wochenziel
Punkt: 👣 | Timer mit Strecke und Schritten | Im Raum meist nur Schritte: Standorte mit mehr als 10 m Ungenauigkeit verwirft die App
Handy: 📱 | Handy 1 | Vorführkonto
Handy: 📱 | Handy 2 | lisa_k
Notizen:
Nils · 4:00
Regie: Folie 5 bleibt die ganze Vorführung stehen, die Fenster von Handy 1 und Handy 2 liegen über den Rahmen; klappt das nicht, zeigt der Beamer die Handys allein. Handy 1 zeigt das Vorführkonto: 80 kg, Wochenziel 45 Minuten, noch keine Aktivität. Nils spricht, Michael bedient Handy 1.

Regie: Plan B: Steht nach 5 Sekunden „Der Server wacht gerade auf …“ unter dem Ladekreis, die Wartezeit mit dem Ruhezustand des kostenlosen Tarifs erklären und nach etwa einer Minute ohne Antwort zum Video wechseln. Kein Netz: beide Handys auf mobile Daten, sonst Video. Kein Handybild am Beamer: Video. Hakt ein Schritt, ihn überspringen und das passende Kapitel des Videos zeigen.

Wir zeigen jetzt, wie man mit TouchGrass Bewegung festhält. Michael bedient das Handy, ich erkläre.

Regie: Schritt 1: 👤 Profil öffnen.

Das ist unser Vorführkonto mit 80 Kilogramm und einem Wochenziel von 45 Minuten. Das Gewicht dient nur der Schätzung der Kalorien, und sehen kann es nur die Person selbst.

Regie: Schritt 2: ➕ Aktivität → „Ohne Timer nachtragen“. „Sportart“ antippen, „jog“ tippen und „🏃 Joggen“ wählen, Dauer 45, die Sichtbarkeit bleibt „🔒 Privat“. „Speichern“.

Nehmen wir an, jemand war 45 Minuten joggen und hatte das Handy nicht dabei. Dann trägt man die Runde nachträglich ein. Die Suche findet die Sportart schon nach wenigen Buchstaben. Die Sichtbarkeit bleibt auf „Privat“, das ist die Voreinstellung für jede neue Aktivität.

Regie: Schritt 3: Die App meldet „~480 kcal“ und „+125 Punkte“, dazu „Neues Achievement!“ mit „🥉 Erste Schritte“. Nils zeigt links auf die Rechnung. Zeigt der Beamer die Handys allein: Beamer auf Folie 5.

Die App meldet rund 480 Kilokalorien und 125 Punkte. So entsteht der Wert: MET, das metabolische Äquivalent, ist ein Kennwert je Sportart. Joggen hat 8,0, der Körper verbraucht dabei also etwa achtmal so viel wie in Ruhe. 8,0 mal 80 Kilogramm mal eine Dreiviertelstunde ergibt 480. Das Wellenzeichen davor steht für „geschätzt“, denn MET-Werte bilden den Verbrauch einer einzelnen Person nicht genau ab.

Die Punkte: 45 für die Minuten, 10 für die Aktivität, 20 für die neue Sportart und 50, weil das Wochenziel von 45 Minuten jetzt erreicht ist. Dazu kommt das erste Achievement, also eine Auszeichnung: „Erste Schritte“.

Regie: Michael tippt „Super!“. Zeigt der Beamer die Handys allein: Beamer zurück auf Handy 1.

Regie: Schritt 4: ➕ Aktivität, steht dort noch das Formular, mit „← Zurück“ zum Timer. „🚶 Gehen“ wählen, „▶ Start“, die Statusleiste herunterziehen und „TouchGrass zeichnet auf“ zeigen.

Jetzt der Timer, diesmal mit Gehen. Bei dieser Sportart zeichnet die App auch Strecke und Schritte auf. Die Benachrichtigung „TouchGrass zeichnet auf“ gehört zu einem Hintergrunddienst, also einem Teil der App, der auch bei ausgeschaltetem Bildschirm weiterläuft.

Regie: Michael geht mit Handy 1 etwa 20 Schritte durch den Raum und wartet einige Sekunden. Bleiben die Schritte bei 0: weitergehen und kurz warten.

Michael geht ein paar Schritte. Der Schrittzähler des Handys liefert seine Werte gebündelt, deshalb steigt die Zahl erst nach einigen Sekunden. Die Distanz bleibt im Raum meist bei null. Die App verwirft nämlich Standorte, die mehr als 10 Meter ungenau sind, und eine Strecke braucht freien Himmel. Eine draußen aufgezeichnete Strecke sehen Sie gleich im nächsten Teil.

Regie: Schritt 5: „⏹ Stopp“, dann „Verwerfen“ und die Rückfrage mit „Verwerfen“ bestätigen.

Diesen Versuch verwerfen wir, damit kein Timer weiterläuft.

Überleitung: Weiter live: Michael erklärt, wie man sich vergleicht und seine Daten schützt.

Regie: Sprecherwechsel: Michael spricht, Nils bedient Handy 1 und Handy 2.
Quellen: docs/projektdoku/praesentation.md:35; docs/projektdoku/praesentation.md:54-60; docs/projektdoku/praesentation.md:148; docs/projektdoku/praesentation.md:154-157; docs/projektdoku/praesentation.md:159; docs/projektdoku/dokumentation.md:71; docs/projektdoku/dokumentation.md:228; docs/projektdoku/dokumentation.md:632; backend/src/main/resources/db/migration/V1__sport_types.sql:10; backend/src/main/resources/db/migration/V4__achievements.sql:19; app/src/main/java/de/touchgrass/data/Track.kt:10; docs/testcheckliste.md:28-29; docs/testcheckliste.md:89

## Folie 6 · vorfuehrung · 3 · Michael
Titel: Jede Person entscheidet, wer ihre Aktivitäten sieht
Punkt: 🔒 | Privat, Freunde, Öffentlich | Jede Person wählt bei jeder Aktivität, neue Aktivitäten starten privat
Punkt: 📷 | Fotos, Strecke, Schritte | Sieht nur, wer die Aktivität sehen darf; bei „Öffentlich“ die ganze Strecke
Punkt: ⚖️ | Gewicht, E-Mail, Passwort | Gewicht und E-Mail sieht nur die Person selbst, den Passwort-Hash nur das Backend
Punkt: 🏆 | Leaderboard | Zählt auch private Aktivitäten, andere sehen nur Benutzername und Summe
Handy: 📱 | Handy 1 | Vorführkonto
Handy: 📱 | Handy 2 | lisa_k
Notizen:
Michael · 4:00
Regie: Folie 6 bleibt die ganze Vorführung stehen, die Fenster von Handy 1 und Handy 2 liegen über den Rahmen; klappt das nicht, zeigt der Beamer die Handys allein. Michael spricht, Nils bedient beide Handys. Handy 2 steht auf dem Tab 🗺️ Karte. Plan B wie in Teil 2.

Regie: Bei Zeitnot in dieser Reihenfolge streichen: Schritt 5, in Schritt 4 die Reiter Achievements und Leaderboard, Schritt 6 (dann nur mündlich mit der Folie).

Jetzt geht es ums Vergleichen und um den Schutz der Daten. Auf dem zweiten Handy ist Lisa angemeldet. Lisa steht für eine Freundin aus dem Freundeskreis, ihr Konto haben wir vorbereitet.

Regie: Schritt 1: Handy 1: 👤 Profil → „👥 Freunde“, „lisa_k“ eingeben, „Anfrage senden“.

Wir schicken Lisa eine Freundschaftsanfrage. Dafür reicht ihr Benutzername.

Regie: Schritt 2: Handy 2: zum Tab 👤 Profil wechseln, unter „👥 Freunde“ steht „1 offene Anfrage“, dort „Annehmen“.

Lisa findet die Anfrage in ihrem Profil und nimmt sie an.

Regie: Schritt 3: Handy 1: 🗺️ Karte → „📍 Mein Standort“. Findet die Karte im Raum nichts, von Hand auf Lauingen zoomen. Lisas Spaziergang antippen, das Fenster schließen, dann ihre Wanderung antippen.

Auf der Karte erscheinen Lisas Aktivitäten jetzt in Petrol, der Farbe für Freunde, und ihre Aktivität nur für Freunde ist dazugekommen. Grau zeigt die Karte Aktivitäten von Personen, mit denen man nicht befreundet ist. Ein Tipp auf ihren Spaziergang öffnet ein Fenster mit Strecke, Distanz, Schritten und Kalorien. Diesen Spaziergang hat Lisa vorher draußen aufgezeichnet. Ihre Wanderung zeigt ein Foto. Aber Achtung: Bei „Öffentlich“ sehen alle angemeldeten Personen die ganze Strecke, mit Start und Ziel.

Regie: Schritt 4: Handy 1: 🏆 Erfolge, zuerst die Übersicht, dann der Reiter Achievements, dann das Leaderboard mit „Woche“, „Punkte“ und „Freunde“.

In der Übersicht sehen wir das erreichte Wochenziel. Bei den Achievements ist „Erste Schritte“ freigeschaltet, die übrigen zeigen ihren Fortschritt. Im Leaderboard dieser Woche stehen unter Freunden beide Konten. Gewertet werden Punkte oder Minuten, keine Kalorien. Sonst würde das Körpergewicht den Rang mitbestimmen.

Regie: Schritt 5, nur wenn der Puffer reicht: Handy 2: 👤 Profil → 📊 Statistik, nach unten zu „Kilometer pro Woche“ und „Schritte pro Woche“.

Lisas Statistik zeigt Kilometer und Schritte pro Woche. Strecke und Schritte zählen für Statistik und Achievements, nicht für Punkte.

Regie: Schritt 6: Handy 1: 👤 Profil → „👥 Freunde“, bei lisa_k „Entfernen“, dann „Beenden“. Danach 🗺️ Karte.

Zum Schluss beenden wir die Freundschaft. Auf der Karte ist Lisas Aktivität für Freunde verschwunden, ihre öffentlichen bleiben und sind wieder grau.

Regie: Michael zeigt links auf die Übersicht. Zeigt der Beamer die Handys allein: Beamer auf Folie 6.

Wer welche Daten sieht, steht links auf der Folie. Das Gewicht sieht nur die Person selbst. Die E-Mail-Adresse kennt außer dem Backend nur die Person selbst, sie steht in ihrem Profil. Das Passwort speichert das Backend nur als Hash, also als berechneten Wert, aus dem es sich nicht zurückrechnen lässt. Bei jeder Aktivität entscheidet die Person: privat, für Freunde oder öffentlich. Fotos, Strecken und Schritte sieht nur, wer die Aktivität sehen darf. Im Leaderboard zählen auch private Aktivitäten mit, andere sehen dort aber nur Benutzername und Summe.

Überleitung: Ich mache weiter mit Plan, Ergebnis und Vorgehen.

Regie: Michael spricht weiter mit Teil 4.
Quellen: docs/projektdoku/praesentation.md:35; docs/projektdoku/praesentation.md:64-71; docs/projektdoku/praesentation.md:147; docs/projektdoku/praesentation.md:158; docs/projektdoku/praesentation.md:160; docs/testcheckliste.md:17; docs/testcheckliste.md:38; docs/testcheckliste.md:57-64; docs/projektdoku/dokumentation.md:228; docs/projektdoku/dokumentation.md:234-250; docs/projektdoku/dokumentation.md:252; app/src/main/java/de/touchgrass/ui/profile/ProfileScreen.kt:48; app/src/main/java/de/touchgrass/ui/map/Markers.kt:39-42; app/src/main/java/de/touchgrass/ui/map/Markers.kt:51-52; app/src/main/java/de/touchgrass/ui/map/MapScreen.kt:74-75; app/src/main/java/de/touchgrass/ui/map/MapScreen.kt:84-86; backend/src/main/kotlin/de/touchgrass/logic/Calories.kt:8-9; docs/api.md:48

## Folie 7 · tabelle · 4 · Michael
Titel: Umgesetzt, im Energiesparmodus wird die Strecke ungenau
Spalten: Kriterium | Art | Meilenstein | Datum | Umgesetzt
Zeile: Konto: registrieren, anmelden, löschen | Muss | M1 | 20.10. | ✓
Zeile: Aktivitäten mit kcal, Timer, Karte, Verlauf | Muss | M2, M3 | 21.10. | ✓
Zeile: Erfolge und Statistik | Muss | M4, M5 | 26.–27.10. | ✓
Zeile: Betrieb des Backends in der Cloud | Muss | M6 | 27.10.–02.11. | ✓
Zeile: Freunde und Fotos | Wunsch | M7, M8 | 02.–03.11., 18.–30.11. | ✓
Zeile: Strecke und Schritte | Wunsch | M9 | 01.–02.12. | ○
Zeile: Höhenmeter, Navigation, Offline-Betrieb | Abgrenzung | – | – | ✗
Quelle: Eigendarstellung nach Tab. 1/Abb. 3 der Projektdokumentation
Notizen:
Michael · 0:50
Regie: Handys zur Seite legen, Handyfenster schließen, Beamer auf Folie 7.

Das ist die Folie vom Anfang, jetzt mit Meilenstein und Datum. Ein Meilenstein ist ein Zwischenziel mit einem vorführbaren Ergebnis. Alle Musskriterien waren bis zum 2. November umgesetzt, zuletzt der Betrieb in der Cloud. Die Wunschkriterien folgten bis zum 2. Dezember. Der Kreis heißt: umgesetzt, aber im Energiesparmodus wird die Strecke ungenau, weil Android dann das GPS abschalten kann, solange der Bildschirm aus ist. Darauf weist jetzt der Timer hin. Das Kreuz in der letzten Zeile ist gewollt, die Abgrenzung gilt weiter.

Nicht live gezeigt haben wir das Registrieren mit Fehlermeldungen, das Hochladen eines Fotos, das Ändern des Passworts, das Abmelden und das Löschen des Kontos. Diese Abläufe prüft unsere Testcheckliste im Anhang C der Dokumentation.
Quellen: docs/projektdoku/praesentation.md:77-78; docs/projektdoku/dokumentation.md:83-97; docs/projektdoku/dokumentation.md:612; docs/projektdoku/dokumentation.md:321; docs/projektdoku/dokumentation.md:664-666; docs/projektdoku/projekttagebuch.md:14; docs/projektdoku/projekttagebuch.md:228; docs/testcheckliste.md:52-53; docs/superpowers/specs/2026-12-09-hinweis-energiesparmodus-design.md:17; docs/superpowers/specs/2026-12-09-hinweis-energiesparmodus-design.md:25-26

## Folie 8 · zeitstrahl · 4 · Michael
Titel: Zehn Meilensteine, jeder mit vorführbarem Ergebnis
Punkt: Entwurf, M0, M1 | 20.10.
Punkt: M2 Aktivitäten | 21.10.
Punkt: M3 Timer und Karte | 21.10.
Punkt: M4 Erfolge | 26.10.
Punkt: M5 Statistik | 27.10.
Punkt: M6 Cloud | 27.10.–02.11.
Punkt: M7 Freunde | 02.–03.11.
Punkt: Abnahmetest | 04.11.
Punkt: M8 Fotos | 18.–30.11.
Punkt: M9 Strecke | 01.–02.12.
Kennzahl: 14 | Umsetzungspläne
Kennzahl: 93 | Aufgaben in den Plänen
Kennzahl: 70 | davon mit Test zuerst
Zusatz: Phasen nach DIN 69901: Initialisierung, Definition, Planung, Steuerung, Abschluss
Notizen:
Michael · 1:10
Wie sind wir vorgegangen? Der Leitfaden der Schule nennt die Phasen nach DIN 69901, der Norm zum Projektmanagement. Darin entstand TouchGrass vom 20. Oktober bis 2. Dezember in zehn Meilensteinen. Nach M7 folgte am 4. November der Abnahmetest, ein Test aller damaligen Funktionen mit zwei Handys.

Vor dem Code stand ein Entwurf. Für jeden Meilenstein gab es einen Umsetzungsplan, dazu zwei zur Nachbesserung, einen für den Hinweis zum Energiesparmodus und einen für die Einstellungen, zusammen 14 Pläne mit 93 Aufgaben. Für 70 davon sehen die Pläne vor, erst einen Test zu schreiben, der fehlschlägt, und danach den Code. Eine Aufgabe endete in der Regel mit einem Commit, also einem beschriebenen Änderungsschritt in der Versionsverwaltung Git.

Offen gesagt: Einen Zeitplan mit Terminen gab es nicht.

Zur Aufgabenverteilung: Bis zum 2. Dezember stammen 144 der 148 Commits von Nils und 4 von Michael, darunter seine Änderung, dass die Screens ihre Daten gleichzeitig laden. [Aufteilung von Doku und Präsentation, sobald Doku 4.4 sie nennt]

Überleitung: Wie TouchGrass gebaut ist, erklärt jetzt Nils.

Regie: Sprecherwechsel: Nils spricht.
Quellen: docs/projektdoku/praesentation.md:79-81; docs/projektdoku/dokumentation.md:309-321; docs/projektdoku/dokumentation.md:325-351

## Folie 9 · ablauf · 5 · Nils
Titel: TouchGrass besteht aus App, Backend und Datenbank
Kasten: 📱 | Android-App | Kotlin mit Jetpack Compose
Pfeil: HTTPS · JSON · JWT
Kasten: ☁️ | Backend bei Render | Ktor im Docker-Container, Frankfurt
Pfeil: verschlüsselt (SSL)
Kasten: 🗄️ | Datenbank bei Neon | PostgreSQL, Frankfurt
Hinweis: 🗺️ | Kartenbilder lädt die App direkt von OpenFreeMap
Hinweis: 📏 | 26 Endpunkte · 8 Tabellen · ~7.400 Zeilen Kotlin ohne Tests
Hinweis: 🏅 | 25 Sportarten, neue per Migration ohne App-Update
Notizen:
Nils · 1:25
Wie ist TouchGrass gebaut? Es gibt drei Teile.

Die Android-App ist in Kotlin geschrieben, einer Programmiersprache, die Oberfläche mit Jetpack Compose, einem Baukasten von Google. Die App spricht mit dem Backend über HTTPS, also verschlüsselt, und tauscht Daten im Textformat JSON aus. Nach der Anmeldung weist sie sich bei jeder Anfrage mit einem signierten Token aus, einem JWT. Daran erkennt das Backend die Person.

Das Backend haben wir mit Ktor gebaut, einem Programmgerüst für Server. Es läuft als Docker-Container beim Anbieter Render. Ein Container verpackt das Programm mit allem, was es zum Laufen braucht. Die Daten liegen in einer PostgreSQL-Datenbank beim Anbieter Neon, auch diese Verbindung ist verschlüsselt. Beide stehen in Frankfurt. Die Kartenbilder lädt die App direkt vom kostenlosen Kartendienst OpenFreeMap.

In Zahlen: 26 Endpunkte, also Aufrufe wie „Aktivität abrufen“ oder „Aktivität löschen“, die die App beim Backend nutzt, 8 Tabellen und rund 7.400 Zeilen Kotlin ohne Tests. Neue Sportarten, heute 25, kommen ohne App-Update per Migration dazu, also über eine nummerierte Datei, die das Backend beim Start einspielt.
Quellen: docs/projektdoku/praesentation.md:87; docs/projektdoku/praesentation.md:93; docs/projektdoku/dokumentation.md:69; docs/projektdoku/dokumentation.md:121; docs/projektdoku/dokumentation.md:252; docs/projektdoku/dokumentation.md:297; docs/projektdoku/dokumentation.md:409-440

## Folie 10 · liste · 5 · Nils
Titel: Hinter der Vorführung stecken bewusste Entscheidungen
Punkt: 🧮 | Nur das Backend rechnet | Die ~480 kcal von eben kamen vom Server: alle Geräte sehen dieselben Werte, gespeichert beim Anlegen
Punkt: 👀 | Eine Regel, wer was sieht | Dass Lisas Aktivität verschwand, regelt eine Bedingung – für Details, Karte, Fotos und Strecken
Punkt: 🔔 | Aufzeichnen im Hintergrund | Die Benachrichtigung von eben: Ohne Dienst gäbe es im Hintergrund nur wenige Standorte pro Stunde
Punkt: ⚖️ | Abgewogen: eigenes Backend | Datenbank im Handy: keine gemeinsamen Daten; Firebase: kein SQL; Supabase: kein eigenes Backend
Notizen:
Nils · 1:35
Hinter der Vorführung stecken drei Entscheidungen, dazu eine Abwägung.

Erstens: Die rund 480 Kilokalorien von eben hat das Backend gerechnet, nicht die App. Kalorien, Punkte, Achievements und Leaderboard rechnet nur das Backend, so sehen alle Geräte dieselben Werte. Kalorien und Punkte speichert es beim Anlegen. Ein später geändertes Gewicht ändert sie nicht.

Zweitens: Dass Lisas Aktivität verschwand, regelt eine einzige Bedingung im Code. Details, Karte, Fotos und Strecken nutzen dieselbe Regel und können deshalb nicht voneinander abweichen.

Drittens: Die Benachrichtigung von eben gehört zu einem Hintergrunddienst. Ohne ihn bekäme eine App im Hintergrund nur wenige Standorte pro Stunde. Standort und Schritte liefert Android selbst, ohne die Zusatzdienste von Google Play.

Warum überhaupt ein eigenes Backend? Eine Datenbank nur in der App hätte keine gemeinsamen Daten für Karte und Leaderboard. Der fertige Dienst Firebase hat kein SQL, die Abfragesprache für Datenbanken, und keine Verknüpfung von Tabellen; Punkte und Leaderboard liefen dann in der App oder in kleinen Programmen bei Firebase, ganz ohne eigenes Backend. Supabase, ebenfalls ein fertiger Dienst, hätte mit Schnittstelle und Anmeldung genau den Teil ersetzt, den wir selbst programmieren wollten.

Überleitung: Ich mache weiter mit dem Einsatz von KI und unserer Prüfung.
Quellen: docs/projektdoku/praesentation.md:88-92; docs/uebergabe.md:84-85; docs/projektdoku/dokumentation.md:405; docs/projektdoku/dokumentation.md:508-515; docs/projektdoku/dokumentation.md:525

## Folie 11 · zwei-spalten · 6 · Nils
Titel: Großer Anteil der KI, Entscheidungen beim Team
Spalte: 🤖 | Claude Code arbeitet zu
- Arbeitete in Sitzungen, jede mit einem Auftrag des Teams
- Schrieb Entwürfe, Pläne, Code und Tests und ließ die Tests laufen
- Suchte Fehlerursachen, recherchierte Bibliotheken und Tarifgrenzen
- Texte: README, API-Vertrag, Testcheckliste, Doku-Entwürfe, diese Folien
- Bis 02.12. mit „Co-Authored-By: Claude“: Nils 138 von 144, Michael 2 von 4
Spalte: 🧭 | Das Team entscheidet
- Wählte aus Varianten mit Vor- und Nachteilen
- Etwa Farbschema, Fotos, Grenze für Streckenpunkte (10 statt 25 m)
- Richtete Render und Neon ein
- Testete auf zwei Handys mit zwei Konten, meldete Fehler zurück
- Pushte selbst zu GitHub
Notizen:
Nils · 1:15
Wir haben mit Claude Code gearbeitet, dem KI-Assistenten der Firma Anthropic: ich durchgehend, Michael für zwei seiner Commits. Jede Sitzung begann mit unserem Auftrag.

Nach unseren Vorgaben schrieb er Entwürfe, Umsetzungspläne, Code und Tests und führte die Tests aus. Er suchte Fehlerursachen, recherchierte Bibliotheken, also fertige Programmbausteine, und Tarifgrenzen und verfasste Texte: die Anleitung README, den API-Vertrag für die Schnittstelle, die Testcheckliste, Doku-Entwürfe, auch Konzept und Folien dieser Präsentation. 138 meiner 144 Commits bis zum 2. Dezember tragen den Vermerk „Co-Authored-By: Claude“, also „mitverfasst von Claude“.

Entschieden haben wir. Claude Code legte Varianten mit Vor- und Nachteilen vor, wir wählten aus, etwa das Farbschema, Anzahl und Größe der Fotos und die Grenze für ungenaue Streckenpunkte: 10 statt 25 Meter nach dem ersten Test draußen. Wir haben Render und Neon eingerichtet, auf zwei Handys mit zwei Konten getestet, Fehler zurückgemeldet und selbst gepusht, also in unsere Code-Ablage bei GitHub hochgeladen.
Quellen: docs/projektdoku/praesentation.md:99-101; docs/projektdoku/dokumentation.md:385; docs/projektdoku/dokumentation.md:389; docs/projektdoku/dokumentation.md:391; docs/projektdoku/dokumentation.md:598-602

## Folie 12 · zahlen · 6 · Nils
Titel: So wurde geprüft: automatisch, von Hand, im Ganzen
Zahl: 364 | automatisierte Tests, Stand 02.12.
Zahl: 69 | Prüfpunkte von Hand, zwei Handys
Zahl: 15 von 23 | eingebauten Fehlern bei M8 erkannt
Erklärung: Bis zum 04.11., an acht Tagen mit Commits, entstanden App, Backend und 231 Tests. Aber das Team muss jedes Ergebnis verstehen und prüfen.
Notizen:
Nils · 1:15
Geprüft wurde auf mehreren Wegen. Erstens mit automatisierten Tests, also Programmen, die den Code prüfen: 159 im Backend und 205 in der App. Die Pläne sehen vor jedem Commit einen Testlauf vor, außer bei reinen Doku-Aufgaben. Die letzten Läufe am 2. Dezember endeten ohne Fehlschlag.

Zweitens von Hand mit zwei Handys nach der Testcheckliste, die heute 69 Prüfpunkte hat: am 4. November alle Funktionen, am 1. Dezember die Fotos, [Datum] Strecke und Schritte.

Drittens mit Gesamtprüfungen, also Prüfungen ganzer Meilensteine. Bei M8 wurden in einer Kopie des Codes 23 Fehler absichtlich eingebaut, die Tests fanden 15. Die fehlenden Tests kamen dazu. Bei M9 fand die Gesamtprüfung zwei Fehler im Code, die danach behoben wurden. Außerdem haben wir die Dokumentation mit Commits, Plänen und Entwürfen abgeglichen.

Einerseits lagen so bis zum 4. November, an acht Tagen mit Commits, App, Backend und 231 Tests vor. Andererseits müssen wir jedes Ergebnis verstehen und prüfen.

Angabe des KI-Einsatzes: [Ergebnis der Klärung mit der Lehrkraft]

Überleitung: Zum Fazit übergebe ich an Michael.

Regie: Sprecherwechsel: Michael spricht.
Quellen: docs/projektdoku/praesentation.md:102-108; docs/projektdoku/dokumentation.md:546-550; docs/projektdoku/dokumentation.md:604-606; docs/projektdoku/dokumentation.md:618

## Folie 13 · zwei-spalten · 7 · Michael
Titel: Fazit: Anliegen weitgehend erfüllt, drei Schwachstellen
Spalte: ✅ | Erreicht
- Bewegung festhalten: per Timer, nachträglich und mit Strecke und Schritten
- Kalorien schätzen: im Backend über MET-Werte
- Vergleichen und anspornen: Leaderboard, Achievements, Wochenziel
- Daten schützen: privat, für Freunde oder öffentlich
- Tests bis 01.12. bestanden; Strecke, Schritte: [Ergebnis des Tests]
Spalte: 🔍 | Kritisch gesehen
- Meilensteine ohne Termine: kein Plan zum Vergleich
- Großer Anteil der KI: Ergebnisse verstehen und prüfen
- Kostenlose Tarife: Ruhezustand, 1 GB für die Datenbank
Notizen:
Michael · 1:05
Zum Fazit, mit Blick auf die vier Anliegen vom Anfang. Bewegung lässt sich per Timer, nachträglich und mit Strecke und Schritten festhalten, nur wird die Strecke im Energiesparmodus ungenau, und der Timer weist darauf hin. Kalorien schätzt das Backend über MET-Werte. Freunde vergleichen sich im Leaderboard, und drei Sichtbarkeitsstufen schützen die Daten. Den Test aller Funktionen mit zwei Handys hat die App am 4. November bestanden, den Test der Fotos am 1. Dezember. Strecke und Schritte: [Ergebnis des Tests].

Kritisch sehen wir drei Punkte. Erstens hatten die Meilensteine eine Reihenfolge, aber keine Termine. Den Fortschritt konnten wir deshalb nicht mit einem Plan vergleichen. Zweitens ist der Anteil der KI groß. Wir müssen die Ergebnisse verstehen und prüfen, dazu dienten die Entwürfe, die Tests und die Abnahme auf den Handys. Drittens setzen die kostenlosen Tarife Grenzen, etwa den Ruhezustand des Servers und 1 GB Speicher für die Datenbank.
Quellen: docs/projektdoku/praesentation.md:114-115; docs/projektdoku/dokumentation.md:612; docs/projektdoku/dokumentation.md:616-620; docs/projektdoku/projekttagebuch.md:144-146; docs/superpowers/specs/2026-12-09-hinweis-energiesparmodus-design.md:17; docs/superpowers/specs/2026-12-09-hinweis-energiesparmodus-design.md:25-26

## Folie 14 · abschluss · 7 · Michael
Titel: Mit Grenzen für Familie und Freundeskreis geeignet
Botschaft: Empfehlung: so verteilen, für mehr Nutzer ausbauen
Zeile: Grenzen: kcal geschätzt, keine Plausibilitätsprüfung, Server schläft ein
Zeile: Kosten: Betrieb 0 €, Claude Code [Kosten und Kostenträger], [Stunden je Person]
Zeile: Ausbau: bezahlter Tarif, Plausibilitäts- und Bildprüfung, sperrbare Tokens
Notizen:
Michael · 1:25
Was sollten Sie als Familie oder Freundeskreis wissen? Die Kalorien sind geschätzt. Eingaben prüft niemand auf Plausibilität, also darauf, ob sie realistisch sind, auch die eben nachgetragenen 45 Minuten nicht. Nach 15 Minuten ohne Anfrage schläft der Server ein, der erste Aufruf dauert dann etwa eine Minute. Eine Anmeldung gilt 30 Tage und lässt sich nicht vorzeitig sperren. Die Strecke ist nur so genau wie der Standort des Handys. Bei „Öffentlich“ sehen alle angemeldeten Personen die Strecke mit Start und Ziel. Wer an der Wohnung startet, wählt deshalb „Privat“ oder „Freunde“.

Zu den Kosten: Der Betrieb kostet 0 Euro im kostenlosen Tarif von Render und Neon. Claude Code: [Kosten und Kostenträger]. Arbeitszeit: [Stunden je Person].

Unsere Empfehlung: Für eine Familie oder einen Freundeskreis kann die App so verteilt werden. Vor einem Einsatz mit mehr Nutzern empfehlen wir einen bezahlten Server-Tarif, eine Plausibilitätsprüfung der Eingaben, Anmeldetokens, die sich vorzeitig sperren lassen, und eine Prüfung öffentlich sichtbarer Bilder.

Überleitung: Vielen Dank für Ihre Aufmerksamkeit, jetzt freuen wir uns beide auf Ihre Fragen.

Regie: Für die Fragen stehen die Reservefolien bereit.
Quellen: docs/projektdoku/praesentation.md:116-119; docs/projektdoku/dokumentation.md:107; docs/projektdoku/dokumentation.md:213; docs/projektdoku/dokumentation.md:234; docs/projektdoku/dokumentation.md:252; docs/projektdoku/dokumentation.md:365-373; docs/projektdoku/dokumentation.md:624

## Folie R1 · tabelle · Reserve · Nils oder Michael
Titel: Acht verknüpfte Tabellen aus neun Migrationen
Spalten: Tabelle | Inhalt | verknüpft mit
Zeile: users | Name, E-Mail, Passwort-Hash, Gewicht, Ziel | activities, user_achievements, friendships
Zeile: sport_types | 25 Sportarten: MET, ob Strecke, ob Schritte | activities, achievements
Zeile: activities | Dauer, kcal, Punkte, Ort, Sichtbarkeit | users, sport_types, Fotos und Strecken
Zeile: achievements | 10 Achievements: Regel und Schwellenwert | sport_types, user_achievements
Zeile: user_achievements | wer was wann freigeschaltet hat | users, achievements
Zeile: friendships | je Paar eine Zeile, offen oder befreundet | users: wer anfragt und wer angefragt wird
Zeile: activity_photos, activity_routes | Foto als JPEG, Strecke als JSON-Text | activities, je Aktivität höchstens eine Zeile
Quelle: Eigendarstellung nach Abb. 1 der Projektdokumentation
Notizen:
Nils oder Michael · Reserve
PostgreSQL ist eine relationale Datenbank mit verknüpften Tabellen. Das Werkzeug Flyway spielt beim Start neun Migrationen ein, also nummerierte SQL-Dateien. Sie legen acht Tabellen an, V5 und V7 tragen nur Sportarten ein.

Verknüpft wird über Fremdschlüssel, also Verweise auf eine Zeile einer anderen Tabelle. MET ist der kcal-Kennwert einer Sportart. kcal und Punkte stehen fest in activities, eine spätere Gewichtsänderung ändert sie nicht. Fotos liegen getrennt, damit Verlauf und Karte keine Bilddaten laden. „Konto löschen“ entfernt alles, was am Konto hängt. Alle Spalten zeigt Abb. 1 der Doku.
Quellen: docs/projektdoku/dokumentation.md:125-207; backend/src/main/resources/db/migration/V1__sport_types.sql bis V9__strecke_schritte.sql

## Folie R2 · karten · Reserve · Nils oder Michael
Titel: Vier Tabs am unteren Rand führen durch die App
Karte: 🗺️ | Karte | Markierungen: eigene grün, von Freunden petrol, andere grau; Tipp öffnet Detailfenster
Karte: ➕ | Aktivität | Timer mit Start, Pause, Stopp; Formular danach oder über „Ohne Timer nachtragen“
Karte: 🏆 | Erfolge | Drei Reiter: Übersicht mit Wochenziel und Serie, Achievements, Leaderboard
Karte: 👤 | Profil | Freunde, Statistik, Verlauf mit Details und Löschen, Einstellungen
Fußzeile: Beim Start mit gespeichertem Anmeldetoken direkt zur Karte, sonst Anmelden oder Registrieren
Notizen:
Nils oder Michael · Reserve
Abb. 2 in Doku 3.7 zeigt die Navigationsstruktur. Ohne gespeichertes Anmeldetoken, den Ausweis der App nach der Anmeldung, startet sie mit „Anmelden“. Von dort führt „Noch kein Konto? Registrieren“ zum neuen Konto, danach öffnet sie die Karte.

Unten liegen vier Tabs, also Reiter. Ein Tipp auf die Benachrichtigung einer laufenden Aufzeichnung öffnet den Timer. Im Profil stehen Freunde, Statistik, Verlauf und Einstellungen. Aus dem Verlauf geht es zu den Details mit „Aktivität löschen“. Bearbeiten lässt sich nach dem Speichern nur das Foto.
Quellen: docs/projektdoku/dokumentation.md:262-293; app/src/main/java/de/touchgrass/ui/Navigation.kt; app/src/main/java/de/touchgrass/ui/record/TimerScreen.kt:103-115

## Folie R3 · tabelle · Reserve · Nils oder Michael
Titel: Feste Regeln im Backend, gleiche Werte auf jedem Handy
Spalten: Kennzahl | Regel | Besonderheit
Zeile: kcal | MET × Gewicht in kg × Minuten / 60 | ohne Gewicht 70 kg, gerundet
Zeile: Punkte | 1 je Minute, 10 je Aktivität | +20 neue Sportart, +50 Wochenziel
Zeile: Wochenziel | Minuten, Aktivitäten oder kcal der Woche | Bonus höchstens einmal pro Woche
Zeile: Serie | Tage in Folge mit Aktivität bis heute | ohne Aktivität heute: bis gestern
Zeile: Achievements | freigeschaltet ab dem Schwellenwert | bleiben trotz gelöschter Aktivitäten
Zeile: Leaderboard | Punkte/Minuten, Woche/Monat, Alle/Freunde | gleicher Wert, gleicher Rang; die besten 50
Zeile: Distanz | Abstände der Streckenpunkte auf der Erdkugel | ohne Lücken bei Pausen, auf Meter gerundet
Quelle: Eigendarstellung nach Tab. 3 der Projektdokumentation
Notizen:
Nils oder Michael · Reserve
kcal, Punkte, Achievements und Leaderboard rechnet nur das Backend, so sehen alle Geräte dieselben Werte.

Joggen hat den MET-Wert 8,0, den Kennwert der Sportart. In der Vorführung ergaben 45 Minuten bei 80 kg rund 480 kcal und 125 Punkte: 45 plus 10 plus 20 plus 50.

Das Leaderboard wertet keine kcal, sonst bestimmte das Körpergewicht den Rang. Strecke und Schritte zählen nur für Statistik und Achievements. Wochen beginnen montags, Berliner Zeit. Die Statistik zeigt Minuten, Kilometer und Schritte je Woche über acht Wochen, kcal je Monat über sechs Monate.
Quellen: docs/projektdoku/dokumentation.md:215-228; docs/projektdoku/praesentation.md (Vorführkonto und Rechenbeispiel in Teil 2); docs/api.md:323

## Folie R4 · tabelle · Reserve · Nils oder Michael
Titel: Ort und Gewicht freiwillig, neue Aktivitäten privat
Spalten: Daten | Zweck | Sichtbar für
Zeile: Benutzername | Anmeldung, Leaderboard, Markierungen | angemeldete Personen
Zeile: E-Mail-Adresse, Passwort-Hash | Anmeldung | E-Mail: nur die Person, Hash: nur das Backend
Zeile: Gewicht | kcal-Schätzung | nur die Person selbst
Zeile: Aktivitäten mit Ort | Kernfunktion | 🔒 nur die Person · 👥 Freunde · 🌎 Angemeldete
Zeile: Fotos, Strecken, Schritte | Details, Karte, Verlauf, Statistik, Erfolge | wer die Aktivität sehen darf
Zeile: Zwischenspeicher der Aufzeichnung | Streckenpunkte und Schritte bis zum Speichern | nur die App auf dem Handy
Zeile: Freundschaften und Anfragen | Freunde-Funktion | die beiden Beteiligten
Quelle: Eigendarstellung nach Tab. 4 der Projektdokumentation
Notizen:
Nils oder Michael · Reserve
Neue Aktivitäten sind privat, Ort, Gewicht und Fotos freiwillig. Wer eine Aktivität sieht, regelt eine einzige Bedingung im Backend, die Karte, Details, Fotos und Strecken gemeinsam nutzen.

Das Gewicht sieht nur die Person selbst. Im Leaderboard zählen auch private Aktivitäten, andere sehen nur Benutzername und Summe. Bei „🌎 Öffentlich“ sieht jede angemeldete Person die ganze Strecke mit Start und Ziel. Fotos verlieren beim Verkleinern den Aufnahmeort. „Konto löschen“ entfernt die Daten des Kontos. Server und Datenbank stehen in Frankfurt.
Quellen: docs/projektdoku/dokumentation.md:234-250, :525

## Folie R5 · zeitstrahl · Reserve · Nils oder Michael
Titel: Zehn Meilensteine vom 20.10. bis 02.12.2026
Punkt: Entwurf, M0 bis M3 | 20.–21.10.
Punkt: M4 Erfolge | 26.10.
Punkt: M5 Statistik | 27.10.
Punkt: M6 Ab in die Cloud | 27.10.–02.11.
Punkt: M7 Freunde | 02.–03.11.
Punkt: Abnahmetest | 04.11.
Punkt: Beginn der Doku | 18.11.
Punkt: M8 Fotos | 18.–30.11.
Punkt: Test der Fotos | 01.12.
Punkt: M9 Strecke | 01.–02.12.
Kennzahl: 15 | Kalendertage für M0 bis M7
Kennzahl: 8 | Tage mit Commits bis 04.11.
Kennzahl: 148 | Commits bis 02.12.2026
Zusatz: Tatsächliche Termine laut Projekttagebuch und Git, einen Zeitplan mit Terminen gab es nicht
Notizen:
Nils oder Michael · Reserve
Ein Meilenstein ist ein Zwischenziel mit vorführbarem Ergebnis, ein Commit eine gespeicherte Änderung am Projekt. Am 20.10. entstanden Hauptentwurf, M0 Grundgerüst und M1 Konten, am 21.10. M2 Aktivitäten und M3 Timer und Karte.

M6 kam am 27.10. als neuer Meilenstein dazu. Freunde, Fotos und Strecke plante der Hauptentwurf als Stretch Goals, also Erweiterungen nach dem Mindestumfang. Vom 02. bis 18.11. entstanden App-Icon, Sportart-Suche, Farben aus dem Logo und der Entwurf für Fotos. Einen Zeitplan mit Terminen gab es nicht, laut Doku eine Schwachstelle. Mehr zeigt Abb. 3 der Doku.
Quellen: docs/projektdoku/dokumentation.md:321-353, :385-391, :616-618; docs/projektdoku/projekttagebuch.md; git rev-list --count --no-merges --all --until=2026-12-02T23:59:59+01:00 ergibt 148, gezählt am 08.12.2026

## Folie R6 · ablauf · Reserve · Nils oder Michael
Titel: Von Eingaben bis Achievements: eine Transaktion
Kasten: 📱 | App prüft vorab | Sportart gewählt, Dauer ganzzahlig?
Pfeil: POST /api/activities
Kasten: 🔐 | Token prüfen | Sonst 401: Die App meldet die Person ab
Pfeil: Token gültig
Kasten: ✅ | Eingaben prüfen | Sonst 400 mit dem Feldnamen an die App
Pfeil: Eingaben gültig
Kasten: 🧮 | Rechnen, speichern | kcal, Bonus, Punkte, Distanz
Pfeil: gespeichert
Kasten: 🏆 | Achievements | Regeln prüfen, neue eintragen, Antwort 201
Hinweis: 📍 | Vom Timer gehen Strecke und Schritte mit
Hinweis: 📷 | Foto folgt danach; bei Netz- oder Serverfehler wartet es
Hinweis: 🎉 | „Gespeichert! ~… kcal · +… Punkte (…)“ und neue Achievements
Notizen:
Nils oder Michael · Reserve
Abb. 5 zeigt den Weg von „Speichern“ bis zum Dialog. Die App prüft nur Sportart und ganze Minuten und schickt die Aktivität per POST, also zum Anlegen, ans Backend.

Die Antwort trägt einen Statuscode: 401 heißt „nicht angemeldet“, 400 „Eingabe ungültig“, 201 „angelegt“. Vom Sperren der Person bis zu den neuen Achievements läuft im Backend alles in einer Transaktion, also ganz oder gar nicht. Ein gleichzeitiges zweites Anlegen wartet, damit kein Bonus doppelt vergeben wird. Das hat Michael gebaut, seit dem 08.12. ist es im Hauptzweig. Ein Foto lädt die App danach hoch; scheitert das an Netz oder Server, wartet es auf „Foto erneut hochladen“.
Quellen: docs/projektdoku/dokumentation.md:303, :381, :444-504, :523; docs/superpowers/specs/2026-10-20-touchgrass-design.md:299-301; backend/src/main/kotlin/de/touchgrass/activities/ActivityService.kt:31-78; docs/api.md:24, :34, :164-215

## Folie R7 · karten · Reserve · Nils oder Michael
Titel: Vier Alternativen zu PostgreSQL hat das Team verworfen
Karte: 📱 | Nur in der App | SQLite/Room: Karte, Leaderboard und Anmeldung brauchen gemeinsame Daten
Karte: 🔥 | Firebase (Firestore) | Kein SQL, keine Verknüpfung von Tabellen; das eigene Backend fiele weg
Karte: 🧩 | Supabase | Basiert auf PostgreSQL, ersetzt aber den Teil, den das Team selbst programmieren will
Karte: 🔧 | TiDB | Zu MySQL statt PostgreSQL kompatibel: Migrationen umschreiben, Tests passten nicht mehr
Fußzeile: Gewählt: PostgreSQL, relational, kostenlos, lokal eingebettet und bei Neon mit gleichem Code
Notizen:
Nils oder Michael · Reserve
Die Daten hängen eng zusammen: Aktivitäten gehören zu Person und Sportart, und Wochenziel, Leaderboard und Statistik sind Summen über Wochen und Monate. Dafür ist eine relationale Datenbank ausgelegt, eine mit verknüpften Tabellen und der Abfragesprache SQL.

Würde die App eine Datenbank im Internet direkt ansprechen, stünde deren Passwort in der App. Bei Firebase liefen Punkte und Leaderboard in der App oder in Zusatzprogrammen beim Anbieter. Supabase bringt Schnittstelle und Anmeldung fertig mit. TiDB passt zur Datenbank MySQL, nicht zu PostgreSQL. Eingebettet heißt: Beim Entwickeln startet das Backend PostgreSQL selbst.
Quellen: docs/projektdoku/dokumentation.md:442, :506-515; README.md:96-105

## Folie R8 · tabelle · Reserve · Nils oder Michael
Titel: 364 automatisierte Tests, dazu 69 Prüfpunkte von Hand
Spalten: Teil | Art der Tests | Werkzeuge | Anzahl
Zeile: Backend | API-Tests der Endpunkte | Ktor-Testumgebung, eingebettetes PostgreSQL | 93
Zeile: Backend | Rechenregeln | kotlin.test | 35
Zeile: Backend | Prüfregeln für Eingaben | kotlin.test | 16
Zeile: Backend | Konfiguration, Datenbankstart, Sicherheit | kotlin.test | 15
Zeile: App | ViewModels | JUnit 4, Fake-API | 102
Zeile: App | Datenschicht | JUnit 4, teils MockWebServer | 47
Zeile: App | Rechen- und Anzeigeregeln | JUnit 4 | 56
Quelle: Eigendarstellung nach Tab. 9 der Projektdokumentation
Notizen:
Nils oder Michael · Reserve
Stand 02.12.2026 hat das Backend 159 automatisierte Tests und die App 205, die letzten Läufe endeten ohne Fehlschlag. API-Tests schicken Anfragen an die Endpunkte, dafür startet je Testlauf ein eingebettetes PostgreSQL. ViewModels halten den Zustand einer Bildschirmseite, die Datenschicht holt und speichert die Daten. Fake-API und der Testserver MockWebServer liefern vorbereitete Antworten.

Die Oberfläche testet das Team nur von Hand nach der Testcheckliste mit zwei Handys: am 04.11. alle Funktionen, am 01.12. die Fotos, [Datum] Strecke und Schritte: [Ergebnis des Tests].
Quellen: docs/projektdoku/dokumentation.md:405-407, :535-552; docs/projektdoku/praesentation.md (offene Punkte zum Test von Strecke und Schritten)

## Folie R9 · tabelle · Reserve · Nils oder Michael
Titel: 26 Endpunkte, 401 nur bei Token- oder Login-Fehler
Spalten: Bereich | Anzahl | Token nötig | Fehlercodes
Zeile: Health-Check, Registrieren, Login | 3 | ✗ | 400, 409 schon vergeben, 401 Login falsch
Zeile: Profil, Passwort, Konto löschen | 4 | ✓ | 400, auch bei falschem altem Passwort
Zeile: Sportarten | 1 | ✓ | –
Zeile: Aktivitäten und Karte | 5 | ✓ | 400, 403 fremde Aktivität, 404
Zeile: Foto und Strecke | 4 | ✓ | 400, 403, 404, 413 Foto über 200 KB
Zeile: Erfolge, Leaderboard, Statistik | 4 | ✓ | 400 bei unbekannter Leaderboard-Auswahl
Zeile: Freunde | 5 | ✓ | 400, 404, 409 schon Freunde oder angefragt
Quelle: Eigendarstellung nach Anhang B der Projektdokumentation
Notizen:
Nils oder Michael · Reserve
Ein Endpunkt ist Methode plus Adresse, etwa POST, also „anlegen“, an /api/activities. Außer dem Health-Check, der Statusabfrage, sowie Registrieren und Login brauchen alle das JWT, das signierte Anmeldetoken.

Jede Antwort trägt einen Statuscode: 400 heißt „Eingabe ungültig“, 403 „verboten“, 404 „nicht gefunden“. Bei 401 meldet die App die Person ab. Deshalb gibt es 401 nur bei fehlendem oder ungültigem Token und beim falschen Login, ein falsches altes Passwort ergibt 400. Was man nicht sehen darf, ergibt beim Abrufen 404. Jeder Fehler nennt Kennung, Meldung und bei Eingabefehlern das Feld.
Quellen: docs/api.md; docs/projektdoku/dokumentation.md:297-303, :523, :660-662
