# Baut aus folien.md die Praesentation als PPTX und PDF ueber das installierte PowerPoint.
# Aufruf: powershell -NoProfile -ExecutionPolicy Bypass -File docs\projektdoku\folien\bauen.ps1 [-Vorschau <ordner>]
param(
    [string]$Inhalt = (Join-Path $PSScriptRoot 'folien.md'),
    [string]$Ausgabe = (Join-Path $PSScriptRoot '..\praesentation.pptx'),
    [string]$Wurzel = (Join-Path $PSScriptRoot '..\..\..'),
    [string]$Vorschau = ''
)
$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'lesen.ps1')
. (Join-Path $PSScriptRoot 'gestalten.ps1')

$folien = Read-Folien -Pfad $Inhalt
Set-Kapitel $folien
$pptx = [System.IO.Path]::GetFullPath($Ausgabe)
$pdf = [System.IO.Path]::ChangeExtension($pptx, '.pdf')
$null = New-Item -ItemType Directory -Force (Split-Path $pptx)
$lief = [bool](Get-Process POWERPNT -ErrorAction SilentlyContinue)
$app = New-Object -ComObject PowerPoint.Application
$deck = $app.Presentations.Add(0)
try {
    Initialize-Deck $deck ([System.IO.Path]::GetFullPath($Wurzel))
    $abschnitt = ''
    foreach ($daten in $folien) {
        $folie = Add-Folie $deck $daten
        $name = if ($daten.Teil -eq 'Reserve') { 'Reserve' } else { "Teil $($daten.Teil) $script:Mittelpunkt $($daten.Sprecher)" }
        if ($name -ne $abschnitt) {
            [void]$deck.SectionProperties.AddBeforeSlide($folie.SlideIndex, $name)
            $abschnitt = $name
        }
    }
    $deck.SaveAs($pptx, 24)
    $deck.SaveAs($pdf, 32)
    if ($Vorschau) {
        $Vorschau = (New-Item -ItemType Directory -Force $Vorschau).FullName
        foreach ($folie in $deck.Slides) {
            $folie.Export((Join-Path $Vorschau ('folie-{0:D2}.png' -f $folie.SlideIndex)), 'PNG', 1600, 900)
        }
    }
    "Gebaut: $($deck.Slides.Count) Folien in $pptx und $pdf"
}
finally {
    $deck.Close()
    if (-not $lief) { $app.Quit() }
    [void][System.Runtime.InteropServices.Marshal]::ReleaseComObject($app)
}
