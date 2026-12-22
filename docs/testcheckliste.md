# Test-Checkliste

Von oben nach unten durchgehen, vor jeder Abgabe und vor der Präsentation. Die Abschnitte 1 bis 10 sind Grundlage der Vorführung, ohne die Teile „Nur zum Testen“ in den Abschnitten 8 und 9; den Ablauf legt `docs/projektdoku/praesentation.md` fest. Abschnitt 11 gehört nicht dazu. Hat ein Handy keinen Schrittzähler, steht im Timer statt der Schritte „Dieses Handy hat keinen Schrittzähler.“, und die Prüfungen der Schritte entfallen auf diesem Handy.

## Vorbereitung

- [ ] Die App ist installiert (▶ Run oder APK, siehe README). Etwa eine Minute vor der Vorführung die App einmal öffnen, damit der Server bei Render wach ist.
- [ ] Ein zweites Konto `lisa_k` ist auf einem zweiten Handy angemeldet und hat zwei, drei öffentliche Aktivitäten an verschiedenen Orten, damit Karte und Leaderboard nicht leer sind. Vor einer Vorführung hat `lisa_k` dazu einen draußen mit dem Timer und ohne Energiesparmodus aufgezeichneten Spaziergang mit „🚶 Gehen“ und „🌎 Öffentlich“, der nicht an einer Wohnung beginnt (siehe Abschnitt 9).
- [ ] Beide Handys haben die aktuelle App-Version, ältere zeigen keine Fotos, Strecken und Schritte. In der Galerie des ersten Handys liegen ein mit seiner Kamera aufgenommenes Foto im Hochformat, `kaputt.jpg` und `logo.png`. `kaputt.jpg` ist eine Textdatei mit beliebigem Inhalt, am Rechner in `kaputt.jpg` umbenannt. `logo.png` ist die Datei `app/src/main/res/mipmap-xxxhdpi/ic_launcher_foreground.png` aus dem Repository (Logo auf durchsichtigem Grund), in `logo.png` umbenannt. Beide per USB-Kabel in den Ordner `Pictures` des Handys kopieren. Wer nur Abschnitt 8 durchgeht: Das Konto auf dem ersten Handy ist nicht mit `lisa_k` befreundet, sonst vorher unter 👤 Profil → „👥 Freunde“ bei lisa_k „Entfernen“ → „Beenden“.
- [ ] Im Emulator ist ein Standort gesetzt: **⋮ (Extended Controls) → Location**. Für Abschnitt 9 ist dort unter **Routes** eine Route von etwa 1 km gespeichert (Start und Ziel auf der Karte wählen, dann speichern).

## 1. Konto anlegen

- [ ] Die App startet mit „Anmelden“. Als `lisa_k` mit falschem Passwort anmelden → „Benutzername/E-Mail oder Passwort ist falsch.“
- [ ] „Noch kein Konto? Registrieren“: Benutzername `lisa_k` mit sonst gültigen Angaben → „Dieser Benutzername ist schon vergeben.“ am Feld. Eigener Benutzername, aber Passwort mit weniger als 8 Zeichen → Fehlermeldung am Passwortfeld.
- [ ] Mit gültigen Angaben „Konto anlegen“ → die App öffnet die 🗺️ Karte.
- [ ] 👤 Profil: Benutzername, E-Mail, „Diese Woche: 0 Aktivitäten · 0 min · ~0 kcal“, „Gewicht: nicht angegeben – …“, „Wochenziel: 150 Minuten“ und „✅ Server erreichbar …“.
- [ ] ⚙️ Einstellungen: Unter „Training“ stehen „150 Minuten pro Woche“ und „Nicht angegeben“. „Körpergewicht“ → `78,5` → „Speichern“ → zurück in der Übersicht stehen „Gespeichert.“ und „78,5 kg“. „Wochenziel“ → `60` → „Speichern“ → „60 Minuten pro Woche“. Zurück im Profil stehen „Gewicht: 78,5 kg“ und „Wochenziel: 60 Minuten“.

## 2. Aktivität mit Timer

- [ ] ➕ Aktivität: „▶ Start“ ohne Sportart → „Bitte eine Sportart wählen.“
- [ ] „Sportart“ antippen → alle Sportarten von A bis Z. `ball` tippen → nur noch die mit „ball“ im Namen, etwa „🏀 Basketball“ und „⚽ Fußball“. `xyz` → „Keine Sportart gefunden“.
- [ ] Suchtext löschen, `jog` tippen, „🏃 Joggen“ antippen → das Feld zeigt „🏃 Joggen“, Liste und Tastatur gehen zu, darunter steht „📍 Strecke und 👟 Schritte werden aufgezeichnet“. „▶ Start“ → Android fragt, soweit noch nicht erlaubt, nach dem Standort, nach „Körperliche Aktivität“ und nach Benachrichtigungen: alles erlauben, beim Standort „Genau“. Die Zeit läuft, darunter stehen „📍 … km“ und „👟 … Schritte“, die heruntergezogene Statusleiste zeigt „TouchGrass zeichnet auf“, und der ➕-Tab zeigt die Zeit statt „Aktivität“. Mindestens eine Minute laufen lassen.
- [ ] „⏸ Pause“ → die Zeit steht. „▶ Weiter“ → sie läuft weiter.
- [ ] App ganz schließen (aus den letzten Apps wischen) und neu öffnen → der Timer läuft mit der richtigen Zeit weiter.
- [ ] „⏹ Stopp“ → Formular mit Sportart, Datum, Uhrzeit und Dauer vom Timer.
- [ ] Ort per „📍 Aktueller Standort“ oder Tippen auf die kleine Karte, „🌎 Öffentlich“, eine Beschreibung, „Speichern“ → „Gespeichert! ~… kcal · +… Punkte (… min · +10 · +20 neue Sportart)“ und der Dialog „Neues Achievement!“ mit „🥉 Erste Schritte – Erste Aktivität eingetragen“. „Super!“ schließt ihn.
- [ ] Mit „← Zurück“ zum Timer, noch einmal „▶ Start“ und „⏹ Stopp“, dann „Verwerfen“ → Rückfrage „Aktivität verwerfen?“ → „Verwerfen“ → der ➕-Tab zeigt wieder „Aktivität“.

## 3. Nachtragen

- [ ] Im Timer „Ohne Timer nachtragen“, 🚴 Radfahren wählen, Dauer `abc`, „Speichern“ → „Bitte die Dauer in ganzen Minuten angeben.“
- [ ] Uhrzeit eine Stunde früher, Dauer `60`, „Speichern“ → die Meldung enthält „+20 neue Sportart“ und „+50 Wochenziel“, weil das Wochenziel von 60 Minuten damit erreicht ist.

## 4. Karte

- [ ] 🗺️ Karte: der eigene Marker in Akzentfarbe, die Marker von `lisa_k` grau.
- [ ] Einen Marker antippen → Sportart, Dauer, kcal, Datum, Beschreibung und Benutzername.
- [ ] „📍 Mein Standort“ → die Karte springt zum Standort. Nach der Berechtigung fragt die App nicht mehr, sie ist seit dem Start von „🏃 Joggen“ in Abschnitt 2 erteilt.

## 5. Erfolge

- [ ] 🏆 Übersicht: Wochenziel-Balken voll mit „… / 60 Minuten – geschafft! 🎉“, „🔥 1 Tag in Folge“, unter dem heutigen Wochentag ✅.
- [ ] Achievements: Der Reiter oben zeigt „Achievements“ in einer Zeile, darunter zehn Karten. „🥉 Erste Schritte“ ist freigeschaltet mit Datum, die anderen sind blass und zeigen „x / y“.
- [ ] Leaderboard: der eigene Platz ist farbig hinterlegt. „Monat“ und „Minuten“ umschalten → Liste und Einheit ändern sich.

## 6. Profil, Statistik und Verlauf

- [ ] 👤 Profil: „Diese Woche: 2 Aktivitäten · … min · ~… kcal“.
- [ ] 📊 Statistik: „Minuten pro Woche“ mit KW-Nummern, „Aktivitäten je Sportart“ mit 🏃 und 🚴, „kcal pro Monat (geschätzt)“ mit Monatskürzeln. „← Zurück“ führt ins Profil.
- [ ] ➕ Aktivität: Pfeil über der Tab-Leiste antippen → der Verlauf schiebt sich hoch, noch einmal antippen → er verschwindet. Dasselbe durch Hoch- und Runterziehen am Pfeil. Im Verlauf stehen beide Aktivitäten. Im Feld „Sportart“ „🚴 Radfahren“ wählen → nur noch eine, „Alle Sportarten“ → wieder beide. „7 Tage“, „30 Tage“ und „Alle“ lassen sich umschalten.
- [ ] Eine Aktivität antippen → Details mit Dauer, kcal und Punkten. „Aktivität löschen“ → Rückfrage „Aktivität löschen?“ → „Löschen“ → sie fehlt im Verlauf, und die Statistik zählt sie nicht mehr.

## 7. Freunde (mit dem zweiten Handy)

- [ ] 👤 Profil → „👥 Freunde“: „Noch keine Freunde. Schick jemandem eine Anfrage über seinen Benutzernamen.“
- [ ] „Anfrage senden“ mit leerem Feld → „Bitte einen Benutzernamen eingeben.“ Mit `niemand_xy` → „Diesen Benutzernamen gibt es nicht.“ Mit dem eigenen Namen → „Du kannst dir nicht selbst eine Anfrage schicken.“
- [ ] `LISA_K` → „Anfrage an lisa_k gesendet.“, unter „Gesendete Anfragen“ steht lisa_k. Noch einmal `lisa_k` → „Du hast schon eine Anfrage geschickt.“
- [ ] Zweites Handy: 👤 Profil zeigt unter „👥 Freunde“ „1 offene Anfrage“. Dort „Annehmen“ → „Du und … seid jetzt Freunde.“
- [ ] Zweites Handy: ➕ Die drei Chips heißen „🔒 Privat“, „👥 Freunde“, „🌎 Öffentlich“. Eine Aktivität mit Ort und „👥 Freunde“ speichern.
- [ ] Erstes Handy: 🗺️ Karte zeigt diese Aktivität in der Freundesfarbe, die eigenen Marker in der Akzentfarbe, fremde grau. Antippen → „von lisa_k · 👥 Freund“.
- [ ] 🏆 Leaderboard → „Freunde“: nur du und lisa_k. „Alle“ zeigt wieder alle.
- [ ] 👥 Freunde: bei lisa_k „Entfernen“ → „Freundschaft mit lisa_k beenden?“ → „Beenden“ → „Noch keine Freunde. …“. Auf der Karte ist die „👥 Freunde“-Aktivität von lisa_k verschwunden.

## 8. Fotos (mit dem zweiten Handy)

- [ ] ➕ Aktivität → Formular „Aktivität eintragen“ (vom Timer aus über „Ohne Timer nachtragen“). Es bietet „🖼️ Galerie“ und „📷 Kamera“. „🖼️ Galerie“ öffnet die Fotoauswahl von Android, ohne nach einer Berechtigung zu fragen. `kaputt.jpg` wählen → „Dieses Bildformat wird nicht unterstützt.“, es erscheint keine Vorschau.
- [ ] „🖼️ Galerie“ → `logo.png` → die Vorschau zeigt das Logo auf weißem, nicht auf schwarzem Grund. „Entfernen“, dann „🖼️ Galerie“ → das Foto im Hochformat → die Vorschau zeigt es aufrecht, dazu „Entfernen“. „Entfernen“ → die Vorschau ist weg.
- [ ] „📷 Kamera“ öffnet die Kamera-App, ebenfalls ohne Frage nach einer Berechtigung. Das Handy quer halten, ein Foto aufnehmen und bestätigen → die Vorschau zeigt es im Querformat und richtig herum.
- [ ] 🥾 Wandern, Dauer `30`, „📍 Aktueller Standort“, „🌎 Öffentlich“, „Speichern“ → „Gespeichert! …“ wie sonst auch. ➕ Aktivität → Pfeil über der Tab-Leiste (Verlauf): Die Wanderung hat links ein kleines quadratisches Vorschaubild. Antippen → Details mit dem Foto über die ganze Breite, dazu „Foto ändern“ und „Foto entfernen“.
- [ ] Zweites Handy: 🗺️ Karte, war sie schon offen, kurz einen anderen Tab wählen und zurück. Den Marker der Wanderung antippen, liegen dort mehrere Marker übereinander, vorher weit hineinzoomen → das Bottom Sheet zeigt „🥾 Wandern“ und dasselbe Foto im Querformat.
- [ ] Erstes Handy, Details: „Foto ändern“ → „🖼️ Galerie“ → das Foto im Hochformat → die Details zeigen es aufrecht. Zweites Handy: Karte wie oben neu laden, den Marker der Wanderung antippen → „🥾 Wandern“ mit dem neuen Foto.
- [ ] Erstes Handy: „Foto entfernen“ → „Foto entfernen?“ → „Abbrechen“ → das Foto bleibt. Noch einmal, diesmal „Entfernen“ → das Foto ist weg, dafür steht dort „Foto hinzufügen“. „← Zurück“ → im Verlauf fehlt das Vorschaubild. Zweites Handy: Karte neu laden, den Marker der Wanderung antippen → „🥾 Wandern“ ohne Foto.

### Nur zum Testen (nicht vorführen)

- [ ] Erstes Handy am USB-Kabel des Rechners (als einziges Gerät, kein Emulator gestartet): ➕ Aktivität → Formular: 🧘 Yoga, Dauer `20`, Beschreibung `Kameratest`, „📍 Aktueller Standort“, „👥 Freunde“, dann „📷 Kamera“. Solange die Kamera-App offen ist, am Rechner in PowerShell `& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" shell am kill de.touchgrass` ausführen. Derselbe Befehl mit `shell pidof de.touchgrass` statt `shell am kill de.touchgrass` zeigt danach nichts an, Android hat TouchGrass also beendet. Ein Foto aufnehmen und bestätigen → TouchGrass startet neu, Sportart, Dauer, Ort, Beschreibung und „👥 Freunde“ stehen noch da, die Vorschau zeigt das neue Foto. „Speichern“ → „Gespeichert! …“.
- [ ] Zweites Handy: Karte neu laden → die Yoga-Aktivität fehlt, weil ihr seit Abschnitt 7 nicht mehr befreundet seid.
- [ ] Erstes Handy: ➕ Aktivität → Pfeil über der Tab-Leiste (Verlauf) → die Yoga-Aktivität antippen. Flugmodus einschalten (WLAN muss aus sein), „Foto ändern“ → „🖼️ Galerie“ → `logo.png` → „Server nicht erreichbar“ und darunter der Knopf „Foto erneut hochladen“, oben bleibt das Kamera-Foto. Flugmodus aus und warten, bis oben in der Statusleiste wieder das WLAN- oder Mobilfunk-Symbol steht, dann „← Zurück“ und die Yoga-Aktivität wieder antippen → „Foto erneut hochladen“ steht noch da. Antippen → die Details zeigen das Logo auf weißem Grund, der Knopf ist weg. Noch einmal mit Flugmodus „Foto ändern“ → „🖼️ Galerie“ → das Foto im Hochformat → „Foto erneut hochladen“ erscheint. Flugmodus aus und den Knopf für den nächsten Punkt stehen lassen.
- [ ] Einstellungen des Handys → Apps → TouchGrass → Speicher: den Wert bei „Cache“ merken. In TouchGrass 👤 Profil → ⚙️ Einstellungen → „Abmelden“ → in den Einstellungen des Handys ist der Cache kleiner geworden. Wieder anmelden → im Verlauf hat die Yoga-Aktivität das Logo als Vorschaubild, und in ihren Details fehlt „Foto erneut hochladen“: Abmelden hat das wartende Foto gelöscht.

## 9. Strecke und Schritte (mit dem zweiten Handy)

Für die Vorführung zeichnet das Team den Spaziergang vorher draußen auf, mit `lisa_k` auf dem zweiten Handy (siehe Vorbereitung); im Raum zeigt es dann nur kurz den Start mit Benachrichtigung auf dem ersten Handy (danach dort „⏹ Stopp“ und „Verwerfen“ → „Verwerfen“, damit kein Timer weiterläuft) und danach von diesem Spaziergang auf dem zweiten Handy die Details, die Statistik und die Erfolge und auf dem ersten Handy das Karten-Fenster.

Zum Durchgehen ist das erste Handy etwa zehn Minuten draußen, sein Standort ist eingeschaltet. Der Energiesparmodus ist ausgeschaltet, sonst wird die Strecke ungenau, solange der Bildschirm aus ist. Liegt die letzte Anmeldung auf einem der Handys fast 30 Tage zurück, dort vorher ab- und wieder anmelden, sonst kann sie während der Aufzeichnung ablaufen, und Strecke und Schritte sind weg.

- [ ] ➕ Aktivität, steht dort noch das Formular „Aktivität eintragen“, mit „← Zurück“ zum Timer: „🧘 Yoga“ wählen → unter dem Feld steht nichts. „▶ Start“ → Android fragt nach nichts, die Zeit läuft, darunter stehen weder „📍 …“ noch „👟 …“ noch ein Hinweis, und die heruntergezogene Statusleiste zeigt keine Benachrichtigung von TouchGrass. „⏹ Stopp“, „Verwerfen“ → „Verwerfen“. „🚶 Gehen“ wählen → unter dem Feld steht „📍 Strecke und 👟 Schritte werden aufgezeichnet“. Draußen „▶ Start“ (fragt Android nach Berechtigungen: alles erlauben, beim Standort „Genau“) → die Zeit läuft, darunter stehen „📍 0,00 km“ und „👟 0 Schritte“, aber kein Hinweis. Die heruntergezogene Statusleiste zeigt „TouchGrass zeichnet auf“ mit „🚶 Gehen“ und derselben Zeit wie der Timer.
- [ ] „Ohne Timer nachtragen“ antippen, dann den Bildschirm ausschalten, das Handy einstecken und etwa 200 m gehen. Bildschirm an, die Benachrichtigung antippen → TouchGrass zeigt den Timer, nicht das Formular. Distanz und Schritte sind gestiegen, nach 200 m steht dort etwa „📍 0,20 km“.
- [ ] „⏸ Pause“ → die Benachrichtigung verschwindet, Zeit, Distanz und Schritte stehen still. Etwa 50 m weitergehen → nichts ändert sich. „▶ Weiter“ → die Benachrichtigung ist wieder da, die Zeit läuft ohne die Pause weiter. Noch etwa 100 m gehen → Distanz und Schritte steigen wieder.
- [ ] „⏹ Stopp“ → die Benachrichtigung verschwindet. Im Formular stehen unter der Dauer „📍 Strecke: …“ und „👟 Schritte: …“ mit den letzten Werten aus dem Timer, ohne Eingabefeld. Die kleine Karte zeigt als Ort den Punkt, an dem die Aufzeichnung begann.
- [ ] „🌎 Öffentlich“, „Speichern“ → „Gespeichert! …“. ➕ Aktivität → Pfeil über der Tab-Leiste (Verlauf): Der Spaziergang nennt die Distanz mit einer Nachkommastelle, etwa „… min · 0,4 km · ~… kcal · … Punkte“, aber keine Schritte.
- [ ] Den Spaziergang antippen → über der Sportart steht kurz eine graue Fläche, an ihrer Stelle zeigen die Details dann eine Karte mit der Strecke als grüne Linie, mit einer Lücke für das Stück in der Pause. Der Start ist ein weißer Punkt mit grünem Rand, das Ziel ein grüner Punkt mit weißem Rand, die ganze Strecke ist zu sehen. Wischen über der Karte scrollt die Details, die Karte bewegt sich nicht, auch nicht beim Zoomen mit zwei Fingern. Das „i“ unten rechts öffnet die Quellenangabe. Unter „… Minuten“ stehen die Distanz mit zwei Nachkommastellen, etwa „0,35 km“, und die Schritte, etwa „480 Schritte“.
- [ ] Zweites Handy: 🗺️ Karte, kurz einen anderen Tab wählen und zurück. Den Marker des Spaziergangs antippen → das Fenster zeigt dieselbe starre Karte mit der Strecke, darunter „… Minuten · 0,35 km · 480 Schritte · ~… kcal“ mit den Werten aus den Details. Wischen nach oben oder unten über der Karte zieht das Fenster mit, die Karte bewegt sich nicht.
- [ ] Erstes Handy: 🏆 Erfolge → Achievements: „🗺️ Unterwegs“ zeigt die ganzen Kilometer aller Strecken, etwa „0 / 10“, „👟 Zehntausend Schritte“ die Schritte aller Aktivitäten, ab 1.000 mit Tausenderpunkt. 👤 Profil → 📊 Statistik: Unter „kcal pro Monat (geschätzt)“ stehen „Kilometer pro Woche“ mit einer Säule für die laufende Woche und Kommazahlen an der Achse, unter 1 km Werte wie „0,1“ bis „0,4“, sowie „Schritte pro Woche“ mit ganzen Zahlen an der Achse, ab 1.000 mit Tausenderpunkt. Beide sind wie „Minuten pro Woche“ mit „KW …“ beschriftet.
- [ ] ➕ Aktivität, mit „← Zurück“ zum Timer: „🚴 Radfahren“ wählen → „📍 Strecke wird aufgezeichnet“. „▶ Start“ → unter der Zeit steht nur „📍 0,00 km“, die Benachrichtigung nennt „🚴 Radfahren“. Etwa 50 m gehen, „⏹ Stopp“ → im Formular steht nur „📍 Strecke: …“. Die Sichtbarkeit bleibt „🔒 Privat“, „Speichern“. Zweites Handy: Karte neu laden → die Radfahrt fehlt.

### Nur zum Testen (nicht vorführen)

- [ ] ➕ Aktivität, mit „← Zurück“ zum Timer: „🚶 Gehen“, „▶ Start“, warten, bis die Benachrichtigung erscheint, sie antippen → der Timer erscheint. 👤 Profil → ⚙️ Einstellungen → „Abmelden“ → die Benachrichtigung verschwindet. Wieder anmelden → TouchGrass zeigt die Karte, nicht den Timer. ➕ Aktivität → der Timer läuft weiter, aber ohne „📍 …“ und „👟 …“. „⏹ Stopp“ → das Formular zeigt weder Strecke noch Schritte. „Verwerfen“ → „Verwerfen“.
- [ ] Einstellungen des Handys → Apps → TouchGrass → Berechtigungen: „Körperliche Aktivität“ auf „Nicht zulassen“, beim Standort „Genauen Standort verwenden“ ausschalten. In TouchGrass „🚶 Gehen“, „▶ Start“, fragt Android nach, ablehnen bzw. beim ungefähren Standort bleiben → die Zeit läuft, darunter stehen nur „Ohne genauen Standort keine Strecke.“ und „Ohne „Körperliche Aktivität“ keine Schritte.“, eine Benachrichtigung erscheint nicht. In den Einstellungen „Körperliche Aktivität“ erlauben und zu TouchGrass zurück → der zweite Hinweis ist weg, unter der Zeit steht „👟 0 Schritte“, die Benachrichtigung erscheint (nur am Handy mit Schrittzähler). Ein paar Schritte gehen, dann „⏹ Stopp“ → im Formular steht nur „👟 Schritte: …“, keine Strecke. „Verwerfen“ → „Verwerfen“. Dann den genauen Standort wieder erlauben und nur die Benachrichtigungen von TouchGrass ausschalten. „🚶 Gehen“, „▶ Start“, fragt Android nach Benachrichtigungen, „Nicht zulassen“ → unter „📍 0,00 km“ und „👟 0 Schritte“ steht „Ohne Benachrichtigungen siehst du die Aufzeichnung nicht in der Statusleiste.“ Etwa 20 m gehen → die Distanz steigt trotzdem. „⏹ Stopp“, „Verwerfen“ → „Verwerfen“, danach die Benachrichtigungen wieder einschalten.
- [ ] Energiesparmodus einschalten. In TouchGrass „🚶 Gehen“, „▶ Start“ → ein Popup „Energiesparmodus ist an“ mit rotem Titel erscheint: „Im Energiesparmodus wird die Strecke ungenau, solange der Bildschirm aus ist. Schalte den Energiesparmodus für eine genaue Strecke aus.“ Den Energiesparmodus über die Schnellleiste ausschalten → das Popup verschwindet sofort. Wieder einschalten → es erscheint sofort. „OK“, dann „⏸ Pause“ und „▶ Weiter“ → es bleibt weg. „⏹ Stopp“, „Verwerfen“ → „Verwerfen“, danach den Energiesparmodus wieder ausschalten. Auf dem Galaxy A34 muss das Popup erscheinen; schränkt der Energiesparmodus des anderen Handys den Standort nicht ein, fehlt es dort zu Recht.
- [ ] Emulator: ➕ Aktivität, „🚴 Radfahren“, „▶ Start“, den genauen Standort erlauben. Unter **⋮ (Extended Controls) → Location → Routes** die gespeicherte Route abspielen → „📍 …“ steigt. Nach dem Ende der Route „⏹ Stopp“ → im Formular steht „📍 Strecke: …“, etwa so lang wie die Route. „Speichern“, dann ➕ Aktivität → Pfeil über der Tab-Leiste (Verlauf) → die Radfahrt antippen → die Karte zeigt die Route.

## 10. Passwort, Abmelden, Konto löschen

- [ ] ⚙️ Einstellungen → „Passwort ändern“ mit falschem bisherigen Passwort → „Das bisherige Passwort ist falsch.“ am Feld, die Seite bleibt offen. Mit dem richtigen → zurück in der Übersicht steht „Passwort geändert.“
- [ ] „Abmelden“ → „Anmelden“. Mit dem neuen Passwort anmelden → klappt.
- [ ] „Konto löschen“ → Rückfrage „Konto löschen?“ → „Löschen“ → zurück bei „Anmelden“. Anmelden mit den alten Daten → „Benutzername/E-Mail oder Passwort ist falsch.“

## 11. Leere Zustände und Fehler (nicht vorführen)

- [ ] Frisch registriertes Konto: Die Statistik zeigt dreimal „Noch keine Daten. Trag eine Aktivität ein, dann erscheint hier ein Diagramm.“, darunter „Noch keine Strecken.“ und „Noch keine Schritte.“, der Verlauf „Noch keine Aktivitäten in diesem Zeitraum.“
- [ ] Mit dem lokalen Backend, nach dem Zurücksetzen der Datenbank (siehe README) und mit einem neuen Konto ohne Aktivitäten: Die Karte zeigt „Noch keine Aktivitäten mit Ort. Wähl beim Speichern einen Ort, dann erscheint hier ein Marker.“, das Leaderboard „In diesem Zeitraum hat noch niemand Sport eingetragen.“
- [ ] Flugmodus einschalten, App ganz schließen und neu öffnen: Karte, Timer, „Ohne Timer nachtragen“, alle drei Erfolge-Reiter, Profil, Freunde, Statistik, Verlauf und Einstellungen zeigen „Server nicht erreichbar“ mit „Erneut versuchen“.
- [ ] Flugmodus aus und überall „Erneut versuchen“ antippen → die Inhalte erscheinen.
- [ ] Mindestens 15 Minuten nichts tun, dann die App öffnen: Nach 5 Sekunden steht unter dem Ladekreis „Der Server wacht gerade auf, das kann bis zu einer Minute dauern.“, danach erscheint die Karte.
