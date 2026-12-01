# Test-Checkliste

Von oben nach unten durchgehen, vor jeder Abgabe und vor der Präsentation. Die Abschnitte 1 bis 9 sind zugleich der Ablauf der Vorführung, ohne den Teil „Nur zum Testen“ in Abschnitt 8. Abschnitt 10 gehört nicht dazu.

## Vorbereitung

- [ ] Die App ist installiert (▶ Run oder APK, siehe README). Etwa eine Minute vor der Vorführung die App einmal öffnen, damit der Server bei Render wach ist.
- [ ] Ein zweites Konto `lisa_k` ist auf einem zweiten Handy angemeldet und hat zwei, drei öffentliche Aktivitäten an verschiedenen Orten, damit Karte und Leaderboard nicht leer sind.
- [ ] Beide Handys haben die aktuelle App-Version, ältere zeigen keine Fotos. In der Galerie des ersten Handys liegen ein mit seiner Kamera aufgenommenes Foto im Hochformat, `kaputt.jpg` und `logo.png`. `kaputt.jpg` ist eine Textdatei mit beliebigem Inhalt, am Rechner in `kaputt.jpg` umbenannt. `logo.png` ist die Datei `app/src/main/res/mipmap-xxxhdpi/ic_launcher_foreground.png` aus dem Repository (Logo auf durchsichtigem Grund), in `logo.png` umbenannt. Beide per USB-Kabel in den Ordner `Pictures` des Handys kopieren. Wer nur Abschnitt 8 durchgeht: Das Konto auf dem ersten Handy ist nicht mit `lisa_k` befreundet, sonst vorher unter 👤 Profil → „👥 Freunde“ bei lisa_k „Entfernen“ → „Beenden“.
- [ ] Im Emulator ist ein Standort gesetzt: **⋮ (Extended Controls) → Location**.

## 1. Konto anlegen

- [ ] Die App startet mit „Anmelden“. Als `lisa_k` mit falschem Passwort anmelden → „Benutzername/E-Mail oder Passwort ist falsch.“
- [ ] „Noch kein Konto? Registrieren“: Benutzername `lisa_k` mit sonst gültigen Angaben → „Dieser Benutzername ist schon vergeben.“ am Feld. Eigener Benutzername, aber Passwort mit weniger als 8 Zeichen → Fehlermeldung am Passwortfeld.
- [ ] Mit gültigen Angaben „Konto anlegen“ → die App öffnet die 🗺️ Karte.
- [ ] 👤 Profil: Benutzername, E-Mail, „Diese Woche: 0 Aktivitäten · 0 min · ~0 kcal“, „Gewicht: nicht angegeben – …“, „Wochenziel: 150 Minuten“ und „✅ Server erreichbar …“.
- [ ] ⚙️ Einstellungen: Gewicht `78,5`, Wochenziel `60` Minuten, „Speichern“ → „Gespeichert.“ Zurück im Profil stehen „Gewicht: 78,5 kg“ und „Wochenziel: 60 Minuten“.

## 2. Aktivität mit Timer

- [ ] ➕ Aktivität: „▶ Start“ ohne Sportart → „Bitte eine Sportart wählen.“
- [ ] „Sportart“ antippen → alle Sportarten von A bis Z. `ball` tippen → nur noch die mit „ball“ im Namen, etwa „🏀 Basketball“ und „⚽ Fußball“. `xyz` → „Keine Sportart gefunden“.
- [ ] Suchtext löschen, `jog` tippen, „🏃 Joggen“ antippen → das Feld zeigt „🏃 Joggen“, Liste und Tastatur gehen zu. „▶ Start“ → die Zeit läuft, und der ➕-Tab zeigt sie statt „Aktivität“. Mindestens eine Minute laufen lassen.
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
- [ ] „📍 Mein Standort“ → die App fragt nach der Standort-Berechtigung, danach springt die Karte zum Standort.

## 5. Erfolge

- [ ] 🏆 Übersicht: Wochenziel-Balken voll mit „… / 60 Minuten – geschafft! 🎉“, „🔥 1 Tag in Folge“, unter dem heutigen Wochentag ✅.
- [ ] Achievements: Der Reiter oben zeigt „Achievements“ in einer Zeile, darunter sechs Karten. „🥉 Erste Schritte“ ist freigeschaltet mit Datum, die anderen sind blass und zeigen „x / y“.
- [ ] Leaderboard: der eigene Platz ist farbig hinterlegt. „Monat“ und „Minuten“ umschalten → Liste und Einheit ändern sich.

## 6. Profil, Statistik und Verlauf

- [ ] 👤 Profil: „Diese Woche: 2 Aktivitäten · … min · ~… kcal“.
- [ ] 📊 Statistik: „Minuten pro Woche“ mit KW-Nummern, „Aktivitäten je Sportart“ mit 🏃 und 🚴, „kcal pro Monat (geschätzt)“ mit Monatskürzeln. „← Zurück“ führt ins Profil.
- [ ] 📜 Verlauf: beide Aktivitäten. Im Feld „Sportart“ „🚴 Radfahren“ wählen → nur noch eine, „Alle Sportarten“ → wieder beide. „7 Tage“, „30 Tage“ und „Alle“ lassen sich umschalten.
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
- [ ] 🥾 Wandern, Dauer `30`, „📍 Aktueller Standort“, „🌎 Öffentlich“, „Speichern“ → „Gespeichert! …“ wie sonst auch. 👤 Profil → 📜 Verlauf: Die Wanderung hat links ein kleines quadratisches Vorschaubild. Antippen → Details mit dem Foto über die ganze Breite, dazu „Foto ändern“ und „Foto entfernen“.
- [ ] Zweites Handy: 🗺️ Karte, war sie schon offen, kurz einen anderen Tab wählen und zurück. Den Marker der Wanderung antippen, liegen dort mehrere Marker übereinander, vorher weit hineinzoomen → das Bottom Sheet zeigt „🥾 Wandern“ und dasselbe Foto im Querformat.
- [ ] Erstes Handy, Details: „Foto ändern“ → „🖼️ Galerie“ → das Foto im Hochformat → die Details zeigen es aufrecht. Zweites Handy: Karte wie oben neu laden, den Marker der Wanderung antippen → „🥾 Wandern“ mit dem neuen Foto.
- [ ] Erstes Handy: „Foto entfernen“ → „Foto entfernen?“ → „Abbrechen“ → das Foto bleibt. Noch einmal, diesmal „Entfernen“ → das Foto ist weg, dafür steht dort „Foto hinzufügen“. „← Zurück“ → im Verlauf fehlt das Vorschaubild. Zweites Handy: Karte neu laden, den Marker der Wanderung antippen → „🥾 Wandern“ ohne Foto.

### Nur zum Testen (nicht vorführen)

- [ ] Erstes Handy am USB-Kabel des Rechners (als einziges Gerät, kein Emulator gestartet): ➕ Aktivität → Formular: 🧘 Yoga, Dauer `20`, Beschreibung `Kameratest`, „📍 Aktueller Standort“, „👥 Freunde“, dann „📷 Kamera“. Solange die Kamera-App offen ist, am Rechner in PowerShell `& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" shell am kill de.touchgrass` ausführen. Derselbe Befehl mit `shell pidof de.touchgrass` statt `shell am kill de.touchgrass` zeigt danach nichts an, Android hat TouchGrass also beendet. Ein Foto aufnehmen und bestätigen → TouchGrass startet neu, Sportart, Dauer, Ort, Beschreibung und „👥 Freunde“ stehen noch da, die Vorschau zeigt das neue Foto. „Speichern“ → „Gespeichert! …“.
- [ ] Zweites Handy: Karte neu laden → die Yoga-Aktivität fehlt, weil ihr seit Abschnitt 7 nicht mehr befreundet seid.
- [ ] Erstes Handy: 👤 Profil → 📜 Verlauf → die Yoga-Aktivität antippen. Flugmodus einschalten (WLAN muss aus sein), „Foto ändern“ → „🖼️ Galerie“ → `logo.png` → „Server nicht erreichbar“ und darunter der Knopf „Foto erneut hochladen“, oben bleibt das Kamera-Foto. Flugmodus aus und warten, bis oben in der Statusleiste wieder das WLAN- oder Mobilfunk-Symbol steht, dann „← Zurück“ und die Yoga-Aktivität wieder antippen → „Foto erneut hochladen“ steht noch da. Antippen → die Details zeigen das Logo auf weißem Grund, der Knopf ist weg. Noch einmal mit Flugmodus „Foto ändern“ → „🖼️ Galerie“ → das Foto im Hochformat → „Foto erneut hochladen“ erscheint. Flugmodus aus und den Knopf für den nächsten Punkt stehen lassen.
- [ ] Einstellungen des Handys → Apps → TouchGrass → Speicher: den Wert bei „Cache“ merken. In TouchGrass 👤 Profil → ⚙️ Einstellungen → „Abmelden“ → in den Einstellungen des Handys ist der Cache kleiner geworden. Wieder anmelden → im Verlauf hat die Yoga-Aktivität das Logo als Vorschaubild, und in ihren Details fehlt „Foto erneut hochladen“: Abmelden hat das wartende Foto gelöscht.

## 9. Passwort, Abmelden, Konto löschen

- [ ] ⚙️ Einstellungen: „Passwort ändern“ mit falschem bisherigen Passwort → „Das bisherige Passwort ist falsch.“ am Feld. Mit dem richtigen → „Passwort geändert.“
- [ ] „Abmelden“ → „Anmelden“. Mit dem neuen Passwort anmelden → klappt.
- [ ] „Konto löschen“ → Rückfrage „Konto löschen?“ → „Löschen“ → zurück bei „Anmelden“. Anmelden mit den alten Daten → „Benutzername/E-Mail oder Passwort ist falsch.“

## 10. Leere Zustände und Fehler (nicht vorführen)

- [ ] Frisch registriertes Konto: Die Statistik zeigt dreimal „Noch keine Daten. Trag eine Aktivität ein, dann erscheint hier ein Diagramm.“, der Verlauf „Noch keine Aktivitäten in diesem Zeitraum.“
- [ ] Mit dem lokalen Backend, nach dem Zurücksetzen der Datenbank (siehe README) und mit einem neuen Konto ohne Aktivitäten: Die Karte zeigt „Noch keine Aktivitäten mit Ort. Wähl beim Speichern einen Ort, dann erscheint hier ein Marker.“, das Leaderboard „In diesem Zeitraum hat noch niemand Sport eingetragen.“
- [ ] Flugmodus einschalten, App ganz schließen und neu öffnen: Karte, Timer, „Ohne Timer nachtragen“, alle drei Erfolge-Reiter, Profil, Freunde, Statistik, Verlauf und Einstellungen zeigen „Server nicht erreichbar“ mit „Erneut versuchen“.
- [ ] Flugmodus aus und überall „Erneut versuchen“ antippen → die Inhalte erscheinen.
- [ ] Mindestens 15 Minuten nichts tun, dann die App öffnen: Nach 5 Sekunden steht unter dem Ladekreis „Der Server wacht gerade auf, das kann bis zu einer Minute dauern.“, danach erscheint die Karte.
