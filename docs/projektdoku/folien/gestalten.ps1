# Baut aus den Folien-Objekten von lesen.ps1 die Folien in PowerPoint. Masse in Punkt, Folie 960 x 540 (16:9).
# Farben aus dem Farbschema der App (app/src/main/java/de/touchgrass/ui/theme/Color.kt) und dem Limettengruen des Logos.

$script:Farben = @{
    Dunkel      = '131F00'
    Text        = '1A1C15'
    Grau        = '45483D'
    Umriss      = '75786C'
    Gruen       = '4F6628'
    Limette     = 'ADF224'
    Petrol      = '396661'
    Hellgruen   = 'D1ECA0'
    Hellpetrol  = 'BCECE5'
    Karte       = 'EFF3E4'
    Kartepetrol = 'E6F2EF'
    Rot         = 'BA1A1A'
    Weiss       = 'FFFFFF'
    Nachtgruen  = '3A5320'
    Nachtgrau   = '263314'
    Nachttext   = '9AA68A'
}
# Leiste oben auf jeder Folie nach dem Inhaltsverzeichnis: Fuellung, Schrift und wahlweise Rand je Zustand eines Teils.
$script:Leiste = @{
    hell   = @{ aktiv = @('Gruen', 'Weiss'); erledigt = @('Hellgruen', 'Gruen'); offen = @('Weiss', 'Umriss', 'Umriss') }
    dunkel = @{ aktiv = @('Limette', 'Dunkel'); erledigt = @('Nachtgruen', 'Hellgruen'); offen = @('Nachtgrau', 'Nachttext', 'Nachttext') }
}
$script:Links = 48
$script:Breite = 864
$script:Layout = $null
$script:Logo = ''
$script:Kapitel = @()

function Get-Rgb([string]$Name) {
    $hex = $script:Farben[$Name]
    if (-not $hex) { throw "Unbekannte Farbe: $Name" }
    return [Convert]::ToInt32($hex.Substring(0, 2), 16) + 256 * [Convert]::ToInt32($hex.Substring(2, 2), 16) + 65536 * [Convert]::ToInt32($hex.Substring(4, 2), 16)
}

function Set-Textrahmen($Form, [string]$Anker = 'oben') {
    $rahmen = $Form.TextFrame
    $rahmen.WordWrap = -1
    $Form.TextFrame2.AutoSize = 0
    $rahmen.MarginLeft = 0
    $rahmen.MarginRight = 0
    $rahmen.MarginTop = 0
    $rahmen.MarginBottom = 0
    $rahmen.VerticalAnchor = @{ oben = 1; mitte = 3; unten = 4 }[$Anker]
}

function Set-Format($Bereich, [double]$Groesse, [string]$Farbe, [bool]$Fett = $false, [string]$Ausrichtung = 'links') {
    $Bereich.Font.Size = $Groesse
    $Bereich.Font.Bold = if ($Fett) { -1 } else { 0 }
    $Bereich.Font.Color.RGB = Get-Rgb $Farbe
    $Bereich.ParagraphFormat.Alignment = @{ links = 1; mitte = 2; rechts = 3 }[$Ausrichtung]
    $Bereich.LanguageID = 1031
}

function Set-Text($Rahmen, [string]$Text, [double]$Groesse, [string]$Farbe, [bool]$Fett = $false, [string]$Ausrichtung = 'links') {
    $Rahmen.TextRange.Text = $Text
    Set-Format $Rahmen.TextRange $Groesse $Farbe $Fett $Ausrichtung
}

function Add-Text {
    param($Folie, [double]$X, [double]$Y, [double]$B, [double]$H, [string]$Text, [double]$Groesse = 16,
        [string]$Farbe = 'Text', [switch]$Fett, [string]$Ausrichtung = 'links', [string]$Anker = 'oben', [string]$Name = 'Text')
    $form = $Folie.Shapes.AddTextbox(1, $X, $Y, $B, $H)
    $form.Name = $Name
    Set-Textrahmen $form $Anker
    $form.Width = $B
    $form.Height = $H
    Set-Text $form.TextFrame $Text $Groesse $Farbe $Fett.IsPresent $Ausrichtung
    return $form
}

function Measure-Breite($Folie, [string]$Text, [double]$Groesse, [switch]$Fett) {
    $form = Add-Text $Folie 0 0 900 100 $Text $Groesse 'Text' -Fett:$Fett
    $form.TextFrame.WordWrap = 0
    $breite = [double]$form.TextFrame.TextRange.BoundWidth
    $form.Delete()
    return $breite
}

function Add-Flaeche($Folie, [double]$X, [double]$Y, [double]$B, [double]$H, [string]$Fuellung = 'Karte') {
    $form = $Folie.Shapes.AddShape(5, $X, $Y, $B, $H)
    $form.Name = 'Flaeche'
    $form.Adjustments.Item(1) = [math]::Min(0.5, 14 / [math]::Min($B, $H))
    $form.Fill.Solid()
    $form.Fill.ForeColor.RGB = Get-Rgb $Fuellung
    $form.Line.Visible = 0
    $form.Shadow.Visible = 0
    return $form
}

function Add-Kreis($Folie, [double]$X, [double]$Y, [double]$D, [string]$Fuellung, [string]$Name) {
    $form = $Folie.Shapes.AddShape(9, $X, $Y, $D, $D)
    $form.Name = $Name
    $form.Fill.Solid()
    $form.Fill.ForeColor.RGB = Get-Rgb $Fuellung
    $form.Line.Visible = 0
    $form.Shadow.Visible = 0
    return $form
}

function Add-Plakette($Folie, [double]$X, [double]$Y, [double]$D, [string]$Emoji, [string]$Fuellung = 'Hellgruen') {
    $form = Add-Kreis $Folie $X $Y $D $Fuellung 'Plakette'
    Set-Textrahmen $form 'mitte'
    $form.TextFrame.WordWrap = 0
    Set-Text $form.TextFrame $Emoji ([math]::Max(14, [math]::Round($D * 0.45))) 'Text' $false 'mitte'
    return $form
}

function Set-Notizen($Folie, $Zeilen) {
    foreach ($platz in $Folie.NotesPage.Shapes.Placeholders) {
        if ($platz.PlaceholderFormat.Type -eq 2) {
            $platz.TextFrame.TextRange.Text = ($Zeilen -join "`r")
            $platz.TextFrame.TextRange.LanguageID = 1031
        }
    }
}

function Set-Kapitel($Folien) {
    $inhalt = @($Folien | Where-Object { $_.Typ -eq 'inhalt' })
    if ($inhalt.Count -ne 1) { throw 'folien.md braucht genau eine Folie vom Typ inhalt.' }
    $felder = Get-Feld $inhalt[0] 'Kapitel'
    $script:Kapitel = @(foreach ($feld in $felder) {
            [pscustomobject]@{ Teil = $feld.Werte[0]; Emoji = $feld.Werte[1]; Kurz = $feld.Werte[2]; Text = $feld.Werte[3]; Sprecher = $feld.Werte[4] }
        })
}

function Get-Marke($Kapitel) {
    if ($Kapitel.Teil -match '^\d+$') { return "$($Kapitel.Teil) $($Kapitel.Kurz)" }
    return $Kapitel.Kurz
}

function Add-Navigation($Folie, [string]$Teil, [switch]$Dunkel) {
    $n = $script:Kapitel.Count
    $abstand = 6
    $b = ($script:Breite - ($n - 1) * $abstand) / $n
    $aktiv = -1
    for ($i = 0; $i -lt $n; $i++) { if ($script:Kapitel[$i].Teil -eq $Teil) { $aktiv = $i } }
    if ($aktiv -lt 0) { throw "Teil $Teil fehlt im Inhaltsverzeichnis." }
    $stil = $script:Leiste[$(if ($Dunkel) { 'dunkel' } else { 'hell' })]
    for ($i = 0; $i -lt $n; $i++) {
        $zustand = if ($i -lt $aktiv) { 'erledigt' } elseif ($i -eq $aktiv) { 'aktiv' } else { 'offen' }
        $form = Add-Flaeche $Folie ($script:Links + $i * ($b + $abstand)) 24 $b 20 $stil[$zustand][0]
        $form.Name = if ($zustand -eq 'aktiv') { 'Navigation aktiv' } else { 'Navigation' }
        if ($stil[$zustand].Count -gt 2) {
            $form.Line.Visible = -1
            $form.Line.ForeColor.RGB = Get-Rgb $stil[$zustand][2]
            $form.Line.Weight = 0.75
        }
        Set-Textrahmen $form 'mitte'
        $form.TextFrame.WordWrap = 0
        Set-Text $form.TextFrame (Get-Marke $script:Kapitel[$i]) 12 $stil[$zustand][1] $true 'mitte'
    }
}

function Find-NurTitel($Deck) {
    foreach ($layout in $Deck.SlideMaster.CustomLayouts) {
        $typen = @($layout.Shapes.Placeholders | ForEach-Object { $_.PlaceholderFormat.Type })
        $titel = @($typen | Where-Object { $_ -eq 1 })
        $andere = @($typen | Where-Object { $_ -notin 1, 13, 15, 16 })
        if ($titel.Count -eq 1 -and $andere.Count -eq 0) { return $layout }
    }
    throw 'Die Standardvorlage hat kein Layout "Nur Titel".'
}

function Initialize-Deck($Deck, [string]$Wurzel) {
    $Deck.PageSetup.SlideWidth = 960
    $Deck.PageSetup.SlideHeight = 540
    $schema = $Deck.SlideMaster.Theme.ThemeColorScheme
    $belegung = @('Text', 'Weiss', 'Dunkel', 'Karte', 'Gruen', 'Limette', 'Petrol', 'Hellgruen', 'Hellpetrol', 'Rot', 'Petrol', 'Gruen')
    for ($i = 0; $i -lt 12; $i++) { $schema.Colors($i + 1).RGB = Get-Rgb $belegung[$i] }
    $schriften = $Deck.SlideMaster.Theme.ThemeFontScheme
    $schriften.MajorFont.Item(1).Name = 'Calibri'
    $schriften.MinorFont.Item(1).Name = 'Calibri'
    $script:Logo = Join-Path $Wurzel 'app\src\main\res\mipmap-xxxhdpi\ic_launcher_foreground.png'
    if (-not (Test-Path $script:Logo)) { throw "Logo fehlt: $($script:Logo)" }
    $script:Layout = Find-NurTitel $Deck
    $script:Layout.Name = 'TouchGrass'
    foreach ($platz in $script:Layout.Shapes.Placeholders) {
        $typ = $platz.PlaceholderFormat.Type
        if ($typ -eq 1) {
            $platz.Left = $script:Links; $platz.Top = 60; $platz.Width = $script:Breite; $platz.Height = 44
            Set-Textrahmen $platz 'oben'
            Set-Format $platz.TextFrame.TextRange 28 'Text' $true 'links'
        }
        elseif ($typ -eq 15) {
            $platz.Left = $script:Links; $platz.Top = 510; $platz.Width = 400; $platz.Height = 16
            Set-Textrahmen $platz 'oben'
            Set-Format $platz.TextFrame.TextRange 10 'Grau' $false 'links'
        }
        elseif ($typ -eq 13) {
            $platz.Left = 812; $platz.Top = 510; $platz.Width = 100; $platz.Height = 16
            Set-Textrahmen $platz 'oben'
            Set-Format $platz.TextFrame.TextRange 10 'Grau' $false 'rechts'
        }
    }
}

function New-Folie($Deck, $Daten, [switch]$Dunkel) {
    $folie = $Deck.Slides.AddSlide($Deck.Slides.Count + 1, $script:Layout)
    $titel = $folie.Shapes.Title
    $titel.TextFrame.TextRange.Text = $Daten.Titel
    $titel.TextFrame.TextRange.LanguageID = 1031
    $kopf = $folie.HeadersFooters
    $kopf.DateAndTime.Visible = 0
    if ($Dunkel) {
        $folie.FollowMasterBackground = 0
        $folie.Background.Fill.Solid()
        $folie.Background.Fill.ForeColor.RGB = Get-Rgb 'Dunkel'
        $titel.TextFrame.TextRange.Font.Color.RGB = Get-Rgb 'Weiss'
        $kopf.Footer.Visible = 0
        $kopf.SlideNumber.Visible = 0
    }
    else {
        $kopf.Footer.Visible = -1
        $kopf.Footer.Text = 'TouchGrass'
        $kopf.SlideNumber.Visible = -1
    }
    if ($Daten.Typ -notin 'titel', 'inhalt') { Add-Navigation $folie $Daten.Teil -Dunkel:$Dunkel }
    Set-Notizen $folie $Daten.Notizen
    return $folie
}

function Add-FolieInhalt($Deck, $Daten) {
    $folie = New-Folie $Deck $Daten
    $y = 124
    foreach ($kapitel in $script:Kapitel) {
        $teil = $kapitel.Teil -match '^\d+$'
        $null = Add-Flaeche $folie $script:Links $y $script:Breite 40 $(if ($teil) { 'Karte' } else { 'Kartepetrol' })
        $null = Add-Plakette $folie ($script:Links + 8) ($y + 4) 32 $kapitel.Emoji $(if ($teil) { 'Hellgruen' } else { 'Hellpetrol' })
        $null = Add-Text $folie ($script:Links + 52) $y 180 40 (Get-Marke $kapitel) 18 $(if ($teil) { 'Gruen' } else { 'Petrol' }) -Fett -Anker 'mitte' -Name 'Kapitel'
        $null = Add-Text $folie ($script:Links + 240) $y 470 40 $kapitel.Text 16 'Text' -Anker 'mitte' -Name 'Kapiteltext'
        $null = Add-Text $folie ($script:Links + 720) $y 128 40 $kapitel.Sprecher 14 'Grau' -Ausrichtung 'rechts' -Anker 'mitte' -Name 'Sprecher'
        $y += 45
    }
    return $folie
}

function Add-FolieTitel($Deck, $Daten) {
    $folie = New-Folie $Deck $Daten -Dunkel
    $titel = $folie.Shapes.Title
    $titel.Left = 64; $titel.Top = 136; $titel.Width = 536; $titel.Height = 80
    $titel.TextFrame.TextRange.Font.Size = 60
    $null = Add-Text $folie 64 222 536 64 (Get-Wert $Daten 'Untertitel') 24 'Limette' -Name 'Untertitel'
    $y = 316
    foreach ($name in 'Zeile 1', 'Zeile 2', 'Zeile 3') {
        $wert = Get-Wert $Daten $name
        if ($wert) {
            $farbe = if ($name -eq 'Zeile 1') { 'Weiss' } else { 'Hellgruen' }
            $null = Add-Text $folie 64 $y 536 26 $wert 18 $farbe -Fett:($name -eq 'Zeile 1') -Name $name
            $y += 34
        }
    }
    $logo = $folie.Shapes.AddPicture($script:Logo, 0, -1, 600, 110, 320, 320)
    $logo.Name = 'Logo'
    return $folie
}

function Add-FolieAbschluss($Deck, $Daten) {
    $folie = New-Folie $Deck $Daten -Dunkel
    $titel = $folie.Shapes.Title
    $titel.Left = 64; $titel.Top = 80; $titel.Width = 560; $titel.Height = 96
    $titel.TextFrame.TextRange.Font.Size = 34
    $null = Add-Text $folie 64 188 560 64 (Get-Wert $Daten 'Botschaft') 24 'Limette' -Fett -Name 'Botschaft'
    [double]$y = 274
    foreach ($zeile in (Get-Feld $Daten 'Zeile')) {
        $null = Add-Kreis $folie 66 ($y + 7) 9 'Limette' 'Punkt'
        $text = Add-Text $folie 86 $y 540 48 $zeile.Werte[0] 18 'Hellgruen' -Name 'Zeile'
        $y += $text.TextFrame.TextRange.BoundHeight + 34
    }
    $logo = $folie.Shapes.AddPicture($script:Logo, 0, -1, 636, 120, 280, 280)
    $logo.Name = 'Logo'
    return $folie
}

function Add-FolieKarten($Deck, $Daten) {
    $folie = New-Folie $Deck $Daten
    $karten = Get-Feld $Daten 'Karte'
    $fuss = Get-Wert $Daten 'Fusszeile'
    $n = $karten.Count
    $abstand = 24
    $b = ($script:Breite - ($n - 1) * $abstand) / $n
    $y = 136
    $h = if ($fuss) { 276 } else { 340 }
    for ($i = 0; $i -lt $n; $i++) {
        $x = $script:Links + $i * ($b + $abstand)
        $null = Add-Flaeche $folie $x $y $b $h 'Karte'
        $null = Add-Plakette $folie ($x + 20) ($y + 20) 52 $karten[$i].Werte[0]
        $null = Add-Text $folie ($x + 20) ($y + 86) ($b - 40) 50 $karten[$i].Werte[1] 20 'Gruen' -Fett -Name 'Kopf'
        $null = Add-Text $folie ($x + 20) ($y + 140) ($b - 40) ($h - 156) $karten[$i].Werte[2] 16 'Text' -Name 'Kartentext'
    }
    if ($fuss) { $null = Add-Text $folie $script:Links ($y + $h + 20) $script:Breite 50 $fuss 18 'Text' -Name 'Fusszeile' }
    return $folie
}

function Add-FolieZahlen($Deck, $Daten) {
    $folie = New-Folie $Deck $Daten
    $zahlen = Get-Feld $Daten 'Zahl'
    $n = $zahlen.Count
    $abstand = 24
    $b = ($script:Breite - ($n - 1) * $abstand) / $n
    $groesse = @{ 1 = 72; 2 = 60; 3 = 48 }[$n]
    for ($i = 0; $i -lt $n; $i++) {
        $x = $script:Links + $i * ($b + $abstand)
        $null = Add-Text $folie $x 132 $b 96 $zahlen[$i].Werte[0] $groesse 'Gruen' -Fett -Ausrichtung 'mitte' -Anker 'unten' -Name 'Zahl'
        $null = Add-Text $folie $x 234 $b 50 $zahlen[$i].Werte[1] 18 'Text' -Ausrichtung 'mitte' -Name 'Label'
    }
    $formel = Get-Wert $Daten 'Formel'
    if ($formel) {
        $null = Add-Flaeche $folie $script:Links 304 $script:Breite 64 'Karte'
        $null = Add-Text $folie ($script:Links + 24) 304 ($script:Breite - 48) 64 $formel 26 'Text' -Fett -Ausrichtung 'mitte' -Anker 'mitte' -Name 'Formel'
    }
    $erklaerung = Get-Wert $Daten 'Erklaerung'
    if ($erklaerung) { $null = Add-Text $folie $script:Links 388 $script:Breite 64 $erklaerung 18 'Grau' -Name 'Erklaerung' }
    return $folie
}

function Test-Symbol([string]$Text) {
    return ($Text -eq [string][char]0x2713 -or $Text -eq [string][char]0x25CB -or $Text -eq [string][char]0x2717)
}

function Add-FolieTabelle($Deck, $Daten) {
    $folie = New-Folie $Deck $Daten
    $kopfzeile = @((Get-Feld $Daten 'Spalten')[0].Werte)
    $zeilen = Get-Feld $Daten 'Zeile'
    $spalten = $kopfzeile.Count
    $form = $folie.Shapes.AddTable($zeilen.Count + 1, $spalten, $script:Links, 128, $script:Breite, 30 * ($zeilen.Count + 1))
    $form.Name = 'Tabelle'
    $tabelle = $form.Table
    $symbol = @()
    $gewicht = @()
    for ($j = 0; $j -lt $spalten; $j++) {
        $werte = @($zeilen | ForEach-Object { $_.Werte[$j] })
        $symbol += (@($werte | Where-Object { -not (Test-Symbol $_) }).Count -eq 0)
        $laengste = (@($werte) + $kopfzeile[$j] | ForEach-Object { $_.Length } | Measure-Object -Maximum).Maximum
        $gewicht += [math]::Max(8, $laengste)
    }
    $schmal = @()
    for ($j = 0; $j -lt $spalten; $j++) {
        $schmal += $(if ($symbol[$j]) { [math]::Max(76, (Measure-Breite $folie $kopfzeile[$j] 15 -Fett) + 20) } else { 0 })
    }
    $rest = $script:Breite - ($schmal | Measure-Object -Sum).Sum
    $summe = 0
    for ($j = 0; $j -lt $spalten; $j++) { if (-not $symbol[$j]) { $summe += $gewicht[$j] } }
    for ($j = 0; $j -lt $spalten; $j++) {
        # PowerShell merkt sich je Aufrufstelle den Zahltyp des ersten COM-Aufrufs; ein anderer Typ scheitert danach, daher [double].
        $tabelle.Columns.Item($j + 1).Width = [double]$(if ($symbol[$j]) { $schmal[$j] } else { $rest * $gewicht[$j] / $summe })
    }
    $zeilenhoehe = [double][math]::Min(40, [math]::Floor(320 / ($zeilen.Count + 1)))
    for ($r = 0; $r -le $zeilen.Count; $r++) {
        $tabelle.Rows.Item($r + 1).Height = $zeilenhoehe
        for ($j = 0; $j -lt $spalten; $j++) {
            $zelle = $tabelle.Cell($r + 1, $j + 1).Shape
            $zelle.Fill.Solid()
            $rahmen = $zelle.TextFrame
            $rahmen.MarginLeft = 8; $rahmen.MarginRight = 8; $rahmen.MarginTop = 4; $rahmen.MarginBottom = 4
            $rahmen.VerticalAnchor = 3
            $ausrichtung = if ($symbol[$j]) { 'mitte' } else { 'links' }
            if ($r -eq 0) {
                $zelle.Fill.ForeColor.RGB = Get-Rgb 'Gruen'
                Set-Text $rahmen $kopfzeile[$j] 15 'Weiss' $true $ausrichtung
            }
            else {
                $zelle.Fill.ForeColor.RGB = Get-Rgb (@('Weiss', 'Karte')[$r % 2])
                $wert = $zeilen[$r - 1].Werte[$j]
                if ($symbol[$j]) {
                    $farbe = if ($wert -eq [string][char]0x2713) { 'Gruen' } elseif ($wert -eq [string][char]0x2717) { 'Rot' } else { 'Grau' }
                    Set-Text $rahmen $wert 18 $farbe $true $ausrichtung
                }
                else {
                    Set-Text $rahmen $wert 14 'Text' $false $ausrichtung
                }
            }
        }
    }
    $quelle = Get-Wert $Daten 'Quelle'
    if ($quelle) { $null = Add-Text $folie $script:Links ($form.Top + $form.Height + 8) $script:Breite 18 $quelle 12 'Grau' -Name 'Quelle' }
    return $folie
}

function Add-FolieZweiSpalten($Deck, $Daten) {
    $folie = New-Folie $Deck $Daten
    $spalten = Get-Spalten $Daten
    $b = ($script:Breite - 24) / 2
    $y = 132
    $h = 352
    $stil = @(@{ Flaeche = 'Kartepetrol'; Plakette = 'Hellpetrol'; Kopf = 'Petrol' }, @{ Flaeche = 'Karte'; Plakette = 'Hellgruen'; Kopf = 'Gruen' })
    for ($k = 0; $k -lt $spalten.Count; $k++) {
        $x = $script:Links + $k * ($b + 24)
        $null = Add-Flaeche $folie $x $y $b $h $stil[$k].Flaeche
        $null = Add-Plakette $folie ($x + 20) ($y + 18) 48 $spalten[$k].Emoji $stil[$k].Plakette
        $null = Add-Text $folie ($x + 82) ($y + 18) ($b - 102) 48 $spalten[$k].Kopf 22 $stil[$k].Kopf -Fett -Anker 'mitte' -Name 'Kopf'
        $liste = Add-Text $folie ($x + 20) ($y + 84) ($b - 40) ($h - 100) ($spalten[$k].Punkte -join "`r") 16 'Text' -Name 'Punkte'
        $absatz = $liste.TextFrame.TextRange.ParagraphFormat
        $absatz.Bullet.Visible = -1
        $absatz.Bullet.Character = 8226
        $absatz.Bullet.Font.Color.RGB = Get-Rgb $stil[$k].Kopf
        $absatz.SpaceAfter = 6
        $liste.TextFrame.Ruler.Levels.Item(1).FirstMargin = 0
        $liste.TextFrame.Ruler.Levels.Item(1).LeftMargin = 16
    }
    return $folie
}

function Add-FolieZeitstrahl($Deck, $Daten) {
    $folie = New-Folie $Deck $Daten
    $punkte = Get-Feld $Daten 'Punkt'
    $n = $punkte.Count
    $x0 = 112
    $x1 = 848
    $linie = 228
    $strich = $folie.Shapes.AddLine($x0 - 40, $linie, $x1 + 40, $linie)
    $strich.Name = 'Linie'
    $strich.Line.ForeColor.RGB = Get-Rgb 'Gruen'
    $strich.Line.Weight = 3
    $schritt = ($x1 - $x0) / ($n - 1)
    for ($i = 0; $i -lt $n; $i++) {
        $cx = $x0 + $i * $schritt
        $null = Add-Kreis $folie ($cx - 9) ($linie - 9) 18 'Gruen' 'Punkt'
        if ($i % 2 -eq 0) {
            $null = Add-Text $folie ($cx - 72) ($linie - 40) 144 20 $punkte[$i].Werte[1] 14 'Gruen' -Fett -Ausrichtung 'mitte' -Name 'Datum'
            $null = Add-Text $folie ($cx - 72) ($linie - 86) 144 44 $punkte[$i].Werte[0] 15 'Text' -Ausrichtung 'mitte' -Anker 'unten' -Name 'Label'
        }
        else {
            $null = Add-Text $folie ($cx - 72) ($linie + 20) 144 20 $punkte[$i].Werte[1] 14 'Gruen' -Fett -Ausrichtung 'mitte' -Name 'Datum'
            $null = Add-Text $folie ($cx - 72) ($linie + 42) 144 44 $punkte[$i].Werte[0] 15 'Text' -Ausrichtung 'mitte' -Name 'Label'
        }
    }
    $kennzahlen = Get-Feld $Daten 'Kennzahl'
    $b = ($script:Breite - 48) / 3
    for ($k = 0; $k -lt $kennzahlen.Count; $k++) {
        $x = $script:Links + $k * ($b + 24)
        $null = Add-Flaeche $folie $x 330 $b 100 'Karte'
        $null = Add-Text $folie ($x + 20) 336 ($b - 40) 44 $kennzahlen[$k].Werte[0] 36 'Gruen' -Fett -Name 'Kennzahl'
        $null = Add-Text $folie ($x + 20) 382 ($b - 40) 40 $kennzahlen[$k].Werte[1] 15 'Text' -Name 'Label'
    }
    $zusatz = Get-Wert $Daten 'Zusatz'
    if ($zusatz) { $null = Add-Text $folie $script:Links 446 $script:Breite 40 $zusatz 16 'Grau' -Name 'Zusatz' }
    return $folie
}

function Add-FolieAblauf($Deck, $Daten) {
    $folie = New-Folie $Deck $Daten
    $kaesten = Get-Feld $Daten 'Kasten'
    $pfeile = Get-Feld $Daten 'Pfeil'
    $hinweise = Get-Feld $Daten 'Hinweis'
    $n = $kaesten.Count
    $abstand = 56
    $b = ($script:Breite - ($n - 1) * $abstand) / $n
    $y = 164
    $h = if ($hinweise.Count -gt 0) { 188 } else { 260 }
    for ($i = 0; $i -lt $n; $i++) {
        $x = $script:Links + $i * ($b + $abstand)
        $null = Add-Flaeche $folie $x $y $b $h 'Karte'
        $null = Add-Plakette $folie ($x + $b / 2 - 22) ($y + 14) 44 $kaesten[$i].Werte[0]
        $null = Add-Text $folie ($x + 12) ($y + 66) ($b - 24) 42 $kaesten[$i].Werte[1] 17 'Gruen' -Fett -Ausrichtung 'mitte' -Name 'Kopf'
        $null = Add-Text $folie ($x + 12) ($y + 112) ($b - 24) ($h - 120) $kaesten[$i].Werte[2] 14 'Text' -Ausrichtung 'mitte' -Name 'Kastentext'
        if ($i -lt $n - 1) {
            $pfeil = $folie.Shapes.AddConnector(1, [double]($x + $b + 8), [double]($y + $h / 2), [double]($x + $b + $abstand - 8), [double]($y + $h / 2))
            $pfeil.Name = 'Pfeil'
            $pfeil.Line.ForeColor.RGB = Get-Rgb 'Gruen'
            $pfeil.Line.Weight = 2.5
            $pfeil.Line.EndArrowheadStyle = 2
            if ($i -lt $pfeile.Count -and $pfeile[$i].Werte[0]) {
                $mitte = $x + $b + $abstand / 2
                $null = Add-Text $folie ($mitte - 80) ($y - 30) 160 22 $pfeile[$i].Werte[0] 14 'Petrol' -Fett -Ausrichtung 'mitte' -Anker 'unten' -Name 'Pfeiltext'
            }
        }
    }
    $yh = $y + $h + 22
    foreach ($hinweis in $hinweise) {
        $null = Add-Plakette $folie $script:Links $yh 32 $hinweis.Werte[0]
        $null = Add-Text $folie ($script:Links + 44) $yh ($script:Breite - 44) 32 $hinweis.Werte[1] 16 'Text' -Anker 'mitte' -Name 'Hinweis'
        $yh += 40
    }
    return $folie
}

function Add-FolieListe($Deck, $Daten) {
    $folie = New-Folie $Deck $Daten
    $punkte = Get-Feld $Daten 'Punkt'
    $h = if ($punkte.Count -le 4) { 76 } else { 62 }
    $y = 132
    foreach ($punkt in $punkte) {
        $null = Add-Flaeche $folie $script:Links $y $script:Breite $h 'Karte'
        $null = Add-Plakette $folie ($script:Links + 16) ($y + ($h - 42) / 2) 42 $punkt.Werte[0]
        $null = Add-Text $folie ($script:Links + 74) $y 240 $h $punkt.Werte[1] 18 'Gruen' -Fett -Anker 'mitte' -Name 'Kopf'
        $null = Add-Text $folie ($script:Links + 330) $y ($script:Breite - 350) $h $punkt.Werte[2] 16 'Text' -Anker 'mitte' -Name 'Punkttext'
        $y += $h + 8
    }
    return $folie
}

function Add-FolieVorfuehrung($Deck, $Daten) {
    $folie = New-Folie $Deck $Daten
    $handys = Get-Feld $Daten 'Handy'
    $punkte = Get-Feld $Daten 'Punkt'
    # Rahmen im Seitenverhaeltnis der Handys (9:19,5): Dort liegen in der Vorfuehrung die Handybilder ueber der Folie, Leiste und Titel bleiben frei.
    $y = 118
    $hoehe = 380
    $breite = [math]::Round($hoehe * 9 / 19.5)
    $abstand = 16
    $x = $script:Links + $script:Breite - $handys.Count * $breite - ($handys.Count - 1) * $abstand
    for ($i = 0; $i -lt $handys.Count; $i++) {
        $xi = $x + $i * ($breite + $abstand)
        $rahmen = Add-Flaeche $folie $xi $y $breite $hoehe 'Weiss'
        $rahmen.Name = 'Handy'
        $rahmen.Line.Visible = -1
        $rahmen.Line.ForeColor.RGB = Get-Rgb 'Gruen'
        $rahmen.Line.Weight = 1.5
        $rahmen.Line.DashStyle = 4
        $null = Add-Plakette $folie ($xi + ($breite - 52) / 2) ($y + $hoehe / 2 - 64) 52 $handys[$i].Werte[0]
        $null = Add-Text $folie $xi ($y + $hoehe / 2) $breite 26 $handys[$i].Werte[1] 18 'Gruen' -Fett -Ausrichtung 'mitte' -Name 'Handyname'
        $null = Add-Text $folie $xi ($y + $hoehe / 2 + 28) $breite 22 $handys[$i].Werte[2] 14 'Grau' -Ausrichtung 'mitte' -Name 'Konto'
    }
    $b = $x - 24 - $script:Links
    $n = $punkte.Count
    $h = ($hoehe - ($n - 1) * 10) / $n
    foreach ($punkt in $punkte) {
        $null = Add-Flaeche $folie $script:Links $y $b $h 'Karte'
        $null = Add-Plakette $folie ($script:Links + 14) ($y + ($h - 40) / 2) 40 $punkt.Werte[0]
        $text = Add-Text $folie ($script:Links + 66) ($y + 6) ($b - 80) ($h - 12) "$($punkt.Werte[1])`r$($punkt.Werte[2])" 15 'Text' -Anker 'mitte' -Name 'Punkttext'
        $kopf = $text.TextFrame.TextRange.Paragraphs(1)
        Set-Format $kopf 18 'Gruen' $true 'links'
        $kopf.ParagraphFormat.SpaceAfter = 4
        $y += $h + 10
    }
    return $folie
}

function Add-Folie($Deck, $Daten) {
    switch ($Daten.Typ) {
        'vorfuehrung' { return Add-FolieVorfuehrung $Deck $Daten }
        'titel' { return Add-FolieTitel $Deck $Daten }
        'inhalt' { return Add-FolieInhalt $Deck $Daten }
        'abschluss' { return Add-FolieAbschluss $Deck $Daten }
        'karten' { return Add-FolieKarten $Deck $Daten }
        'zahlen' { return Add-FolieZahlen $Deck $Daten }
        'tabelle' { return Add-FolieTabelle $Deck $Daten }
        'zwei-spalten' { return Add-FolieZweiSpalten $Deck $Daten }
        'zeitstrahl' { return Add-FolieZeitstrahl $Deck $Daten }
        'ablauf' { return Add-FolieAblauf $Deck $Daten }
        'liste' { return Add-FolieListe $Deck $Daten }
    }
    throw "Folie $($Daten.Nr): unbekannter Typ $($Daten.Typ)"
}
