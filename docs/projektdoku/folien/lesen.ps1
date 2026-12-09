# Liest folien.md in Folien-Objekte. Diese Skripte enthalten nur ASCII, weil Windows PowerShell 5.1
# Skripte ohne BOM als ANSI liest; Umlaute und Emojis stehen nur in folien.md (UTF-8).

$script:Mittelpunkt = [string][char]0x00B7

function ConvertTo-Schluessel([string]$Text) {
    $t = $Text.Trim()
    $ersatz = @{ 0x00DF = 'ss'; 0x00E4 = 'ae'; 0x00F6 = 'oe'; 0x00FC = 'ue'; 0x00C4 = 'Ae'; 0x00D6 = 'Oe'; 0x00DC = 'Ue' }
    foreach ($code in $ersatz.Keys) { $t = $t.Replace([string][char]$code, $ersatz[$code]) }
    return $t
}

function Read-Folien {
    param([Parameter(Mandatory = $true)][string]$Pfad)
    $zeilen = [System.IO.File]::ReadAllLines($Pfad, [System.Text.Encoding]::UTF8)
    $folien = New-Object System.Collections.Generic.List[object]
    $aktuell = $null
    $modus = 'aus'
    foreach ($roh in $zeilen) {
        $zeile = $roh.TrimEnd()
        if ($zeile.StartsWith('## ')) {
            if ($zeile.StartsWith('## Folie ')) {
                $teile = $zeile.Substring(9).Split([string[]]@(" $script:Mittelpunkt "), [StringSplitOptions]::None)
                if ($teile.Count -ne 4) { throw "Kopfzeile ungueltig: $zeile" }
                $aktuell = [pscustomobject]@{
                    Nr       = $teile[0].Trim()
                    Typ      = $teile[1].Trim()
                    Teil     = $teile[2].Trim()
                    Sprecher = $teile[3].Trim()
                    Titel    = ''
                    Felder   = New-Object System.Collections.Generic.List[object]
                    Notizen  = New-Object System.Collections.Generic.List[string]
                    Quellen  = ''
                }
                $folien.Add($aktuell)
                $modus = 'felder'
            }
            else {
                $modus = 'aus'
            }
            continue
        }
        if ($modus -eq 'felder') {
            if ($zeile -eq 'Notizen:') { $modus = 'notizen'; continue }
            if ($zeile -eq '') { continue }
            if ($zeile.StartsWith('- ')) {
                $aktuell.Felder.Add([pscustomobject]@{ Name = 'Spaltenpunkt'; Werte = @($zeile.Substring(2).Trim()) })
                continue
            }
            $i = $zeile.IndexOf(':')
            if ($i -lt 1) { throw "Folie $($aktuell.Nr): Zeile ohne Feldnamen: $zeile" }
            $name = ConvertTo-Schluessel $zeile.Substring(0, $i)
            $wert = $zeile.Substring($i + 1).Trim()
            if ($name -eq 'Titel') { $aktuell.Titel = $wert; continue }
            $werte = @($wert.Split([string[]]@(' | '), [StringSplitOptions]::None) | ForEach-Object { $_.Trim() })
            $aktuell.Felder.Add([pscustomobject]@{ Name = $name; Werte = $werte })
            continue
        }
        if ($modus -eq 'notizen') {
            if ($zeile.StartsWith('Quellen:')) {
                $aktuell.Quellen = $zeile.Substring(8).Trim()
                $modus = 'aus'
                continue
            }
            $aktuell.Notizen.Add($zeile)
        }
    }
    foreach ($f in $folien) {
        while ($f.Notizen.Count -gt 0 -and $f.Notizen[$f.Notizen.Count - 1] -eq '') { $f.Notizen.RemoveAt($f.Notizen.Count - 1) }
        while ($f.Notizen.Count -gt 0 -and $f.Notizen[0] -eq '') { $f.Notizen.RemoveAt(0) }
    }
    return , $folien.ToArray()
}

function Get-Feld($Folie, [string]$Name) {
    return , @($Folie.Felder | Where-Object { $_.Name -eq $Name })
}

function Get-Wert($Folie, [string]$Name) {
    $feld = @($Folie.Felder | Where-Object { $_.Name -eq $Name } | Select-Object -First 1)
    if ($feld.Count -eq 0) { return '' }
    return ($feld[0].Werte -join ' | ')
}

function Get-Spalten($Folie) {
    $spalten = New-Object System.Collections.Generic.List[object]
    foreach ($feld in $Folie.Felder) {
        if ($feld.Name -eq 'Spalte') {
            $spalten.Add([pscustomobject]@{ Emoji = $feld.Werte[0]; Kopf = $feld.Werte[1]; Punkte = New-Object System.Collections.Generic.List[string] })
        }
        elseif ($feld.Name -eq 'Spaltenpunkt' -and $spalten.Count -gt 0) {
            $spalten[$spalten.Count - 1].Punkte.Add($feld.Werte[0])
        }
    }
    return , $spalten.ToArray()
}
