# Prueft folien.md gegen das Konzept (docs/projektdoku/praesentation.md) und, wenn vorhanden, die gebaute PPTX samt PDF.
# Jeder Fehler erscheint als "FEHLER: ..."; dann endet das Skript mit Exitcode 1, sonst mit "Alles in Ordnung.".
param(
    [string]$Inhalt = (Join-Path $PSScriptRoot 'folien.md'),
    [string]$Deck = (Join-Path $PSScriptRoot '..\praesentation.pptx'),
    [switch]$MitDeck
)
$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'lesen.ps1')
$Inhalt = [System.IO.Path]::GetFullPath($Inhalt)
$Deck = [System.IO.Path]::GetFullPath($Deck)

$script:Fehler = New-Object System.Collections.Generic.List[string]
function Add-Fehler([string]$Text) { $script:Fehler.Add($Text) }
function Get-Laenge([string]$Text) { return [System.Globalization.StringInfo]::new($Text).LengthInTextElements }

# Je Typ die erlaubten Felder: Name=kleinste-groesste Anzahl=Hoechstlaenge jedes Teils (E = ein Emoji, * = eigene Pruefung).
$script:Regeln = @{
    'titel'        = 'Untertitel=1-1=60; Zeile 1=1-1=50; Zeile 2=0-1=50; Zeile 3=0-1=60'
    'inhalt'       = 'Kapitel=8-8=8|E|12|60|20'
    'karten'       = 'Karte=2-4=E|22|90; Fusszeile=0-1=110'
    'zahlen'       = 'Zahl=1-3=10|40; Formel=0-1=70; Erklaerung=0-1=140'
    'tabelle'      = 'Spalten=1-1=*; Zeile=1-7=*; Quelle=0-1=60'
    'zwei-spalten' = 'Spalte=2-2=E|24; Spaltenpunkt=6-10=75'
    'zeitstrahl'   = 'Punkt=4-10=18|13; Kennzahl=0-3=6|30; Zusatz=0-1=120'
    'ablauf'       = 'Kasten=3-5=E|18|50; Pfeil=2-4=20; Hinweis=0-3=E|60'
    'liste'        = 'Punkt=3-5=E|30|110'
    'vorfuehrung'  = 'Punkt=2-4=E|32|90; Handy=1-2=E|10|20'
    'abschluss'    = 'Botschaft=1-1=50; Zeile=1-3=80'
}

# Teile laut Konzept: Folien, Sprecher und Dauer in Sekunden.
$script:Teile = @(
    @{ Teil = '1'; Folien = 4; Sprecher = 'Michael'; Dauer = 120 },
    @{ Teil = '2'; Folien = 1; Sprecher = 'Nils'; Dauer = 240 },
    @{ Teil = '3'; Folien = 1; Sprecher = 'Michael'; Dauer = 240 },
    @{ Teil = '4'; Folien = 2; Sprecher = 'Michael'; Dauer = 120 },
    @{ Teil = '5'; Folien = 2; Sprecher = 'Nils'; Dauer = 180 },
    @{ Teil = '6'; Folien = 2; Sprecher = 'Nils'; Dauer = 150 },
    @{ Teil = '7'; Folien = 2; Sprecher = 'Michael'; Dauer = 150 }
)
$script:Reserve = 9
$script:Reservesprecher = 'Nils oder Michael'
$script:Ueberleitung = [string][char]0x00DC + 'berleitung:'

function Get-Regeln([string]$Typ) {
    $liste = @()
    foreach ($eintrag in $script:Regeln[$Typ].Split(';')) {
        $stuecke = $eintrag.Trim().Split('=')
        $anzahl = $stuecke[1].Split('-')
        $liste += [pscustomobject]@{ Name = $stuecke[0]; Min = [int]$anzahl[0]; Max = [int]$anzahl[1]; Laengen = $stuecke[2].Split('|') }
    }
    return $liste
}

function Get-Kapitel($Folien) {
    $inhalt = @($Folien | Where-Object { $_.Typ -eq 'inhalt' })
    if ($inhalt.Count -ne 1) { return , @() }
    $felder = Get-Feld $inhalt[0] 'Kapitel'
    return , @(foreach ($feld in $felder) {
            $marke = if ($feld.Werte[0] -match '^\d+$') { "$($feld.Werte[0]) $($feld.Werte[2])" } else { $feld.Werte[2] }
            [pscustomobject]@{ Teil = $feld.Werte[0]; Marke = $marke }
        })
}

function Get-Sekunden($Folie) {
    if ($Folie.Notizen.Count -eq 0) { return $null }
    $muster = '^' + [regex]::Escape($Folie.Sprecher) + ' ' + [regex]::Escape($script:Mittelpunkt) + ' (\d+):([0-5]\d)$'
    $treffer = [regex]::Match($Folie.Notizen[0], $muster)
    if (-not $treffer.Success) { return $null }
    return 60 * [int]$treffer.Groups[1].Value + [int]$treffer.Groups[2].Value
}

function Test-SymbolZeichen([string]$Text) {
    return ($Text -eq [string][char]0x2713 -or $Text -eq [string][char]0x25CB -or $Text -eq [string][char]0x2717)
}

function Test-Teil([string]$Wo, [string]$Name, [string]$Wert, [string]$Regel) {
    if ($Regel -eq 'E') {
        if ((Get-Laenge $Wert) -lt 1 -or (Get-Laenge $Wert) -gt 2 -or $Wert -match '[A-Za-z0-9]') { Add-Fehler "${Wo}: '$Wert' in '$Name' ist kein einzelnes Emoji" }
    }
    elseif ((Get-Laenge $Wert) -gt [int]$Regel) { Add-Fehler "${Wo}: '$Wert' in '$Name' ist laenger als $Regel Zeichen" }
    elseif (-not $Wert -and $Name -ne 'Pfeil') { Add-Fehler "${Wo}: leerer Teil in '$Name'" }
}

function Test-Tabelle([string]$Wo, $Folie) {
    $kopf = Get-Feld $Folie 'Spalten'
    if ($kopf.Count -ne 1) { return }
    $spalten = $kopf[0].Werte.Count
    if ($spalten -lt 2 -or $spalten -gt 5) { Add-Fehler "${Wo}: $spalten Spalten, erlaubt 2 bis 5" }
    foreach ($wert in $kopf[0].Werte) { Test-Teil $Wo 'Spalten' $wert '45' }
    $zeilen = Get-Feld $Folie 'Zeile'
    foreach ($zeile in $zeilen) {
        if ($zeile.Werte.Count -ne $spalten) { Add-Fehler "${Wo}: Zeile '$($zeile.Werte -join ' | ')' hat nicht $spalten Zellen"; continue }
        foreach ($wert in $zeile.Werte) { Test-Teil $Wo 'Zeile' $wert '45' }
        $summe = ($zeile.Werte | ForEach-Object { Get-Laenge $_ } | Measure-Object -Sum).Sum
        if ($summe -gt 130) { Add-Fehler "${Wo}: Zeile '$($zeile.Werte -join ' | ')' hat mehr als 130 Zeichen" }
    }
    for ($j = 0; $j -lt $spalten; $j++) {
        $werte = @($zeilen | Where-Object { $_.Werte.Count -eq $spalten } | ForEach-Object { $_.Werte[$j] })
        $symbole = @($werte | Where-Object { Test-SymbolZeichen $_ }).Count
        if ($symbole -gt 0 -and $symbole -ne $werte.Count) { Add-Fehler "${Wo}: Spalte $($j + 1) mischt Symbole und Text" }
    }
}

function Test-Folie($Folie) {
    $wo = "Folie $($Folie.Nr)"
    if (-not $script:Regeln.ContainsKey($Folie.Typ)) { Add-Fehler "${wo}: unbekannter Typ '$($Folie.Typ)'"; return }
    $titelMax = if ($Folie.Typ -eq 'titel') { 20 } else { 55 }
    if (-not $Folie.Titel) { Add-Fehler "${wo}: Titel fehlt" }
    elseif ((Get-Laenge $Folie.Titel) -gt $titelMax) { Add-Fehler "${wo}: Titel ist laenger als $titelMax Zeichen" }
    elseif ($Folie.Titel.EndsWith('.')) { Add-Fehler "${wo}: Titel endet mit einem Punkt" }
    $regeln = Get-Regeln $Folie.Typ
    foreach ($feld in $Folie.Felder) {
        if (-not ($regeln | Where-Object { $_.Name -eq $feld.Name })) { Add-Fehler "${wo}: Feld '$($feld.Name)' passt nicht zum Typ $($Folie.Typ)" }
    }
    foreach ($regel in $regeln) {
        $felder = Get-Feld $Folie $regel.Name
        if ($felder.Count -lt $regel.Min -or $felder.Count -gt $regel.Max) { Add-Fehler "${wo}: $($felder.Count) x '$($regel.Name)', erlaubt $($regel.Min) bis $($regel.Max)" }
        if ($regel.Laengen[0] -eq '*') { continue }
        foreach ($feld in $felder) {
            if ($feld.Werte.Count -ne $regel.Laengen.Count) { Add-Fehler "${wo}: '$($regel.Name)' braucht $($regel.Laengen.Count) Teile, getrennt mit ' | '"; continue }
            for ($i = 0; $i -lt $regel.Laengen.Count; $i++) { Test-Teil $wo $regel.Name $feld.Werte[$i] $regel.Laengen[$i] }
        }
    }
    if ($Folie.Typ -eq 'inhalt') {
        $soll = @($script:Teile | ForEach-Object { $_.Teil }) + 'Reserve'
        $ist = @((Get-Feld $Folie 'Kapitel') | ForEach-Object { $_.Werte[0] })
        if (($ist -join ',') -ne ($soll -join ',')) { Add-Fehler "${wo}: Die Kapitel gehoeren zu den Teilen '$($ist -join ',')', erwartet '$($soll -join ',')'" }
    }
    if ($Folie.Typ -eq 'tabelle') { Test-Tabelle $wo $Folie }
    if ($Folie.Typ -eq 'zwei-spalten') {
        foreach ($spalte in (Get-Spalten $Folie)) {
            if ($spalte.Punkte.Count -lt 3 -or $spalte.Punkte.Count -gt 5) { Add-Fehler "${wo}: Spalte '$($spalte.Kopf)' hat $($spalte.Punkte.Count) Punkte, erlaubt 3 bis 5" }
        }
    }
    if ($Folie.Typ -eq 'ablauf' -and (Get-Feld $Folie 'Pfeil').Count -ne (Get-Feld $Folie 'Kasten').Count - 1) { Add-Fehler "${wo}: Es braucht einen Pfeil weniger als Kaesten" }
    if ($Folie.Notizen.Count -lt 2) { Add-Fehler "${wo}: Notizen fehlen" }
    if (-not $Folie.Quellen) { Add-Fehler "${wo}: Quellen fehlen" }
}

function Test-Aufbau($Folien) {
    $soll = @($script:Teile | ForEach-Object { $t = $_; 1..$t.Folien | ForEach-Object { $t.Teil } }) + @(1..$script:Reserve | ForEach-Object { 'Reserve' })
    $ist = @($Folien | ForEach-Object { $_.Teil })
    if (($ist -join ',') -ne ($soll -join ',')) { Add-Fehler "Teile der Folien sind '$($ist -join ',')', laut Konzept '$($soll -join ',')'" }
    $haupt = ($script:Teile | ForEach-Object { $_.Folien } | Measure-Object -Sum).Sum
    $nummern = @(1..$haupt | ForEach-Object { "$_" }) + @(1..$script:Reserve | ForEach-Object { "R$_" })
    $istNummern = @($Folien | ForEach-Object { $_.Nr })
    if (($istNummern -join ',') -ne ($nummern -join ',')) { Add-Fehler "Nummern der Folien sind '$($istNummern -join ',')', erwartet '$($nummern -join ',')'" }
    $typen = @($Folien | ForEach-Object { $_.Typ })
    if ($typen.Count -lt 2 -or $typen[0] -ne 'titel' -or $typen[1] -ne 'inhalt' -or @($typen | Where-Object { $_ -eq 'inhalt' }).Count -ne 1) { Add-Fehler 'Folie 1 ist die Titelfolie, Folie 2 das einzige Inhaltsverzeichnis' }
    $gesamt = 0
    foreach ($teil in $script:Teile) {
        $imTeil = @($Folien | Where-Object { $_.Teil -eq $teil.Teil })
        $summe = 0
        foreach ($folie in $imTeil) {
            if ($folie.Sprecher -ne $teil.Sprecher) { Add-Fehler "Folie $($folie.Nr): Sprecher ist $($folie.Sprecher), laut Konzept $($teil.Sprecher)" }
            $sekunden = Get-Sekunden $folie
            if ($null -eq $sekunden) { Add-Fehler "Folie $($folie.Nr): Die Notizen beginnen nicht mit '$($folie.Sprecher) $script:Mittelpunkt m:ss'" }
            else { $summe += $sekunden }
        }
        if ($summe -ne $teil.Dauer) { Add-Fehler ("Teil {0} dauert {1}:{2:D2}, laut Konzept {3}:{4:D2}" -f $teil.Teil, [math]::Floor($summe / 60), ($summe % 60), [math]::Floor($teil.Dauer / 60), ($teil.Dauer % 60)) }
        if ($imTeil.Count -gt 0) {
            $letzte = $imTeil[$imTeil.Count - 1]
            if (-not ($letzte.Notizen | Where-Object { $_.StartsWith($script:Ueberleitung) })) { Add-Fehler "Folie $($letzte.Nr): Die letzte Folie von Teil $($teil.Teil) braucht in den Notizen eine Zeile '$script:Ueberleitung ...'" }
        }
        $gesamt += $summe
    }
    foreach ($folie in @($Folien | Where-Object { $_.Teil -eq 'Reserve' })) {
        if ($folie.Sprecher -ne $script:Reservesprecher) { Add-Fehler "Folie $($folie.Nr): Sprecher der Reservefolien ist '$script:Reservesprecher'" }
        if ($folie.Notizen.Count -eq 0 -or $folie.Notizen[0] -ne "$script:Reservesprecher $script:Mittelpunkt Reserve") { Add-Fehler "Folie $($folie.Nr): Die Notizen beginnen nicht mit '$script:Reservesprecher $script:Mittelpunkt Reserve'" }
    }
    "Redezeit laut Notizen: {0}:{1:D2}" -f [math]::Floor($gesamt / 60), ($gesamt % 60)
}

function Show-Platzhalter($Folien) {
    foreach ($folie in $Folien) {
        $texte = @($folie.Titel) + @($folie.Felder | ForEach-Object { $_.Werte }) + @($folie.Notizen)
        $treffer = @($texte | ForEach-Object { [regex]::Matches($_, '\[[^\]]+\]') | ForEach-Object { $_.Value } } | Select-Object -Unique)
        foreach ($wert in $treffer) { "Platzhalter auf Folie $($folie.Nr): $wert" }
    }
}

function Test-Schrift([string]$Wo, $Form, $Bereich, [double]$Minimum) {
    $laeufe = $Bereich.Runs()
    for ($k = 1; $k -le $laeufe.Count; $k++) {
        $lauf = $Bereich.Runs($k, 1)
        if ($lauf.Text.Trim() -and $lauf.Font.Size -lt $Minimum) { Add-Fehler "${Wo}: Schrift $($lauf.Font.Size) pt in '$($Form.Name)' ist kleiner als $Minimum pt" }
    }
}

function Test-Umbruch([string]$Wo, $Form, $Bereich) {
    $absaetze = $Bereich.Paragraphs()
    for ($p = 1; $p -le $absaetze.Count; $p++) {
        $absatz = $Bereich.Paragraphs($p, 1)
        $zeilen = $absatz.Lines()
        for ($i = 1; $i -lt $zeilen.Count; $i++) {
            $ende = $absatz.Lines($i, 1).Text
            $anfang = $absatz.Lines($i + 1, 1).Text
            if ($ende -match '[\p{L}\p{N}]$' -and $anfang -match '^[\p{L}\p{N}]') { Add-Fehler "${Wo}: In '$($Form.Name)' bricht ein Wort mitten im Wort um: '$ende|$anfang'" }
        }
    }
}

function Test-Form([string]$Wo, $Form) {
    $platz = if ($Form.Type -eq 14) { $Form.PlaceholderFormat.Type } else { 0 }
    if ($platz -in 13, 15, 16) {
        if ($Form.TextFrame.HasText) { Test-Schrift $Wo $Form $Form.TextFrame.TextRange 10 }
        return
    }
    if ($Form.Left -lt 39.5 -or $Form.Left + $Form.Width -gt 920.5 -or $Form.Top -lt 23.5 -or $Form.Top + $Form.Height -gt 504.5) {
        Add-Fehler ("{0}: '{1}' liegt ausserhalb des Rands ({2:N0}, {3:N0}, {4:N0} x {5:N0})" -f $Wo, $Form.Name, $Form.Left, $Form.Top, $Form.Width, $Form.Height)
    }
    if ($Form.HasTable) {
        $tabelle = $Form.Table
        for ($r = 1; $r -le $tabelle.Rows.Count; $r++) {
            for ($c = 1; $c -le $tabelle.Columns.Count; $c++) {
                $zelle = $tabelle.Cell($r, $c).Shape.TextFrame.TextRange
                Test-Schrift $Wo $Form $zelle 14
                Test-Umbruch $Wo $Form $zelle
            }
        }
        return
    }
    if (-not $Form.HasTextFrame -or -not $Form.TextFrame.HasText) { return }
    $rahmen = $Form.TextFrame
    $text = $rahmen.TextRange
    if ($text.BoundHeight -gt $Form.Height - $rahmen.MarginTop - $rahmen.MarginBottom + 1) { Add-Fehler "${Wo}: Text in '$($Form.Name)' passt nicht in die Hoehe: '$($text.Text)'" }
    if ($rahmen.WordWrap -eq 0 -and $text.BoundWidth -gt $Form.Width + 1) { Add-Fehler "${Wo}: Text in '$($Form.Name)' passt nicht in die Breite: '$($text.Text)'" }
    $minimum = if ($platz -eq 1) { 28 } elseif ($Form.Name -eq 'Quelle' -or $Form.Name -like 'Navigation*') { 12 } else { 14 }
    Test-Schrift $Wo $Form $text $minimum
    Test-Umbruch $Wo $Form $text
}

function Test-Deck($Praes, $Folien) {
    if ($Praes.Slides.Count -ne $Folien.Count) { Add-Fehler "Die PPTX hat $($Praes.Slides.Count) Folien, folien.md hat $($Folien.Count)"; return }
    $abschnitte = @($Folien | ForEach-Object { $_.Teil } | Select-Object -Unique).Count
    if ($Praes.SectionProperties.Count -ne $abschnitte) { Add-Fehler "Die PPTX hat $($Praes.SectionProperties.Count) Abschnitte, erwartet $abschnitte" }
    $kapitel = Get-Kapitel $Folien
    for ($i = 1; $i -le $Praes.Slides.Count; $i++) {
        $folie = $Praes.Slides.Item($i)
        $daten = $Folien[$i - 1]
        $wo = "Folie $($daten.Nr)"
        if ($folie.Shapes.Title.TextFrame.TextRange.Text -cne $daten.Titel) { Add-Fehler "${wo}: Titel in der PPTX weicht von folien.md ab" }
        $notizen = @($folie.NotesPage.Shapes.Placeholders | Where-Object { $_.PlaceholderFormat.Type -eq 2 } | ForEach-Object { $_.TextFrame.TextRange.Text })
        if ($notizen.Count -ne 1 -or $notizen[0] -cne ($daten.Notizen -join "`r")) { Add-Fehler "${wo}: Notizen in der PPTX weichen von folien.md ab" }
        if ($daten.Typ -notin 'titel', 'inhalt') {
            $leiste = @($folie.Shapes | Where-Object { $_.Name -like 'Navigation*' })
            $aktiv = @($leiste | Where-Object { $_.Name -eq 'Navigation aktiv' })
            $marke = @($kapitel | Where-Object { $_.Teil -eq $daten.Teil } | ForEach-Object { $_.Marke })
            if ($leiste.Count -ne $kapitel.Count -or $aktiv.Count -ne 1 -or $marke.Count -ne 1 -or $aktiv[0].TextFrame.TextRange.Text -cne $marke[0]) { Add-Fehler "${wo}: Die Leiste oben zeigt nicht '$($marke -join '')' als aktuellen Teil" }
        }
        foreach ($form in $folie.Shapes) { Test-Form $wo $form }
    }
}

$folien = Read-Folien -Pfad $Inhalt
foreach ($datei in Get-ChildItem $PSScriptRoot -Filter *.ps1) {
    if (@([System.IO.File]::ReadAllBytes($datei.FullName) | Where-Object { $_ -gt 127 }).Count -gt 0) { Add-Fehler "$($datei.Name) enthaelt Zeichen ausserhalb von ASCII" }
}
foreach ($folie in $folien) { Test-Folie $folie }
Test-Aufbau $folien
Show-Platzhalter $folien

if (Test-Path $Deck) {
    $stand = (Get-Item $Deck).LastWriteTime
    $quellen = @($Inhalt) + @('lesen.ps1', 'gestalten.ps1', 'bauen.ps1' | ForEach-Object { Join-Path $PSScriptRoot $_ } | Where-Object { Test-Path $_ })
    $neuer = @(Get-Item $quellen | Where-Object { $_.LastWriteTime -gt $stand } | ForEach-Object { $_.Name })
    if ($neuer.Count -gt 0) { "Hinweis: $($neuer -join ', ') ist neuer als die PPTX, bauen.ps1 erneut ausfuehren." }
    $pdf = [System.IO.Path]::ChangeExtension($Deck, '.pdf')
    if (-not (Test-Path $pdf)) { Add-Fehler "$pdf fehlt, bauen.ps1 erneut ausfuehren" }
    elseif ((Get-Item $pdf).LastWriteTime -lt $stand.AddMinutes(-5)) { "Hinweis: Die PDF ist mehr als fuenf Minuten aelter als die PPTX, bauen.ps1 erneut ausfuehren." }
    $lief = [bool](Get-Process POWERPNT -ErrorAction SilentlyContinue)
    $app = New-Object -ComObject PowerPoint.Application
    $praes = $app.Presentations.Open($Deck, -1, 0, 0)
    try { Test-Deck $praes $folien }
    finally {
        $praes.Close()
        if (-not $lief) { $app.Quit() }
        [void][System.Runtime.InteropServices.Marshal]::ReleaseComObject($app)
    }
}
elseif ($MitDeck) { Add-Fehler "$Deck fehlt, zuerst bauen.ps1 ausfuehren" }
else { "Hinweis: $Deck fehlt, die PPTX wurde nicht geprueft." }

if ($script:Fehler.Count -gt 0) {
    foreach ($meldung in $script:Fehler) { "FEHLER: $meldung" }
    exit 1
}
'Alles in Ordnung.'
