<#
Redessine trois figures du dossier dans docs/figures : contextes-coeur, contextes-partenaires
et modele-courant. Windows PowerShell 5.1 ou supérieur, sans dépendance (System.Drawing).
Usage depuis la racine du projet :
  powershell -NoProfile -ExecutionPolicy Bypass -File ./scripts/generer_figures.ps1
Les figures event-storming, core-domain-chart et modele-v1 ne sont pas produites ici.
#>
param([string]$Dossier = (Join-Path $PSScriptRoot '../docs/figures'))
Add-Type -AssemblyName System.Drawing

$navy  = [System.Drawing.ColorTranslator]::FromHtml('#1F4E79')
$teal  = [System.Drawing.ColorTranslator]::FromHtml('#167D8D')
$gray  = [System.Drawing.ColorTranslator]::FromHtml('#647585')
$fill  = [System.Drawing.ColorTranslator]::FromHtml('#F2F6F9')
$ink   = [System.Drawing.ColorTranslator]::FromHtml('#233341')
$line  = [System.Drawing.ColorTranslator]::FromHtml('#667584')
$muted = [System.Drawing.ColorTranslator]::FromHtml('#667584')

function New-Canvas($w, $h) {
    $bmp = New-Object System.Drawing.Bitmap $w, $h
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $g.SmoothingMode = 'AntiAlias'
    $g.TextRenderingHint = 'AntiAliasGridFit'
    $g.Clear([System.Drawing.Color]::White)
    return @($bmp, $g)
}
function F($size, $bold) {
    $style = if ($bold) { [System.Drawing.FontStyle]::Bold } else { [System.Drawing.FontStyle]::Regular }
    return New-Object System.Drawing.Font('Segoe UI', $size, $style, [System.Drawing.GraphicsUnit]::Pixel)
}
function Text($g, $text, $x, $y, $color, $size, $bold) {
    $b = New-Object System.Drawing.SolidBrush $color
    $g.DrawString($text, (F $size $bold), $b, [single]$x, [single]$y)
}
function Box($g, $x, $y, $w, $h, $color, $title, $lines, $lineSize = 26) {
    $g.FillRectangle((New-Object System.Drawing.SolidBrush $fill), $x, $y, $w, $h)
    $g.FillRectangle((New-Object System.Drawing.SolidBrush $color), $x, $y, $w, 62)
    $g.DrawRectangle((New-Object System.Drawing.Pen $color, 3), $x, $y, $w, $h)
    Text $g $title ($x + 24) ($y + 12) ([System.Drawing.Color]::White) 30 $true
    $ty = $y + 80
    foreach ($l in $lines) { Text $g $l ($x + 24) $ty $ink $lineSize $false; $ty += $lineSize + 12 }
}
function Arrow($g, $pts, $dashed = $false, $color = $line) {
    $pen = New-Object System.Drawing.Pen $color, 3
    if ($dashed) { $pen.DashStyle = 'Dash' }
    $cap = New-Object System.Drawing.Drawing2D.AdjustableArrowCap 5, 6
    $pen.CustomEndCap = $cap
    $points = @()
    for ($i = 0; $i -lt $pts.Count; $i += 2) { $points += New-Object System.Drawing.Point $pts[$i], $pts[$i + 1] }
    $g.DrawLines($pen, [System.Drawing.Point[]]$points)
}
function Save($bmp, $g, $name) {
    $path = Join-Path $Dossier ($name + '.png')
    $bmp.Save($path, [System.Drawing.Imaging.ImageFormat]::Png)
    $g.Dispose(); $bmp.Dispose()
    "écrit : $path"
}

# 1. Context map entre contextes métier
$c = New-Canvas 1600 1140; $bmp = $c[0]; $g = $c[1]
Text $g 'Context map — décisions entre les contextes métier' 46 28 $navy 40 $true
Box $g 530 140 540 170 $navy 'Location — core' @('Usager, vélo louable, réservation', 'fr.td.location')
Box $g 40 740 520 170 $teal 'Exploitation' @('Atelier et redistribution', 'fr.td.exploitation (son propre Vélo)')
Box $g 1040 740 520 170 $teal 'Offre et facturation' @('Tarif, prix, course facturée', 'fr.td.facturation')
# Location <-> Exploitation
Arrow $g @(600, 310, 600, 520, 200, 520, 200, 740)
Text $g 'U → D · C/S' 225 545 $teal 26 $false
Text $g 'VeloMisHorsService' 225 580 $teal 26 $false
Arrow $g @(440, 740, 440, 660, 700, 660, 700, 310)
Text $g 'U → D · C/S' 470 670 $teal 26 $false
Text $g 'contrôle atelier, station fermée' 470 705 $teal 26 $false
# Location <-> Facturation
Arrow $g @(1000, 310, 1000, 520, 1480, 520, 1480, 740)
Text $g 'U → D · C/S' 1050 545 $teal 26 $false
Text $g 'LocationTerminee' 1050 580 $teal 26 $false
Arrow $g @(1160, 740, 1160, 640, 900, 640, 900, 310)
Text $g 'U → D · C/S' 1180 655 $teal 24 $false
Text $g 'DebitRefuse → blocage' 1180 688 $teal 24 $false
Text $g 'Chaque flèche exprime un contrat amont U → aval D ; C/S = Customer/Supplier.' 86 1000 $muted 26 $false
Text $g 'Les deux contextes supporting ne partagent avec le core que des identifiants et des événements.' 86 1040 $muted 26 $false
Save $bmp $g 'contextes-coeur'

# 2. Partenaires et intégrations
$c = New-Canvas 1600 1210; $bmp = $c[0]; $g = $c[1]
Text $g "Context map — partenaires et contrats d’intégration" 46 28 $navy 40 $true
Box $g 50 135 440 150 $gray 'Voltrak' @('Boîtiers et plateforme')
Box $g 580 135 440 150 $gray 'PaySûr' @('Caution et débits')
Box $g 1110 135 440 150 $gray 'NotiFlash' @('Notifications et SMS')
Arrow $g @(270, 285, 270, 365, 620, 365, 620, 455)
Text $g 'U → D · ACL' 288 300 $teal 26 $true
Arrow $g @(800, 285, 800, 455)
Text $g 'U → D · ACL' 818 325 $teal 26 $true
Arrow $g @(1330, 285, 1330, 365, 980, 365, 980, 455)
Text $g 'U → D · Conformist' 1068 300 $teal 26 $true
Box $g 500 455 600 165 $teal 'Intégrations' @('Traduit les formats partenaires', 'fr.td.integration (ACL PaySûr codée)')
Arrow $g @(625, 620, 625, 690, 370, 690, 370, 770)
Text $g 'U → D · C/S · télémétrie et caution' 388 702 $teal 24 $false
Arrow $g @(975, 620, 975, 690, 1230, 690, 1230, 770)
Text $g 'U → D · C/S · résultats de débit' 880 702 $teal 24 $false
Box $g 70 770 600 150 $navy 'Location — core' @("Vélo louable, caution de l’usager")
Box $g 930 770 600 150 $navy 'Offre et facturation' @('Course facturée, débit accepté ou refusé')
Text $g 'Contrats sortants : Location, Offre et Exploitation → Intégrations' 66 985 $navy 28 $true
Text $g 'U → D · Customer/Supplier : déverrouillage, demande de débit, notifications.' 66 1055 $ink 26 $false
Text $g 'C/S = Customer/Supplier. Les systèmes externes ne sont pas développés.' 66 1093 $ink 26 $false
Save $bmp $g 'contextes-partenaires'

# 3. Modèle du cœur
$c = New-Canvas 1600 1500; $bmp = $c[0]; $g = $c[1]
Text $g 'Modèle du cœur — fr.td.location' 46 28 $navy 40 $true
Box $g 50 140 650 380 $navy 'Usager — racine principale' @(
    'UsagerId · Caution · Formule · blocage',
    'V2 : caution valide au départ',
    'V3 : au plus une location en cours',
    'V10 : une gratuité station pleine',
    'V16 : crédit de fermeture distinct',
    'V17 : aucun départ si compte bloqué') 25
Box $g 900 140 650 380 $teal 'Velo — racine' @(
    'VeloId = numéro de cadre',
    'BatterieId · Telemetrie · LocationId',
    'V4/V5 : charge et fraîcheur',
    'V8 : verrouillage confirmé à une borne',
    'V11 : anomalie ou deux signalements',
    'V13 : contrôle atelier · H3 batterie') 25
Box $g 50 680 650 330 $navy 'Location — entité interne' @(
    'LocationId · VeloId · UsagerId',
    'Début · fin · formule de départ',
    'Minutes offertes (V10, V16)',
    'V12 : fin sur place si panne',
    'Publiée en LocationTerminee') 25
Box $g 900 680 650 330 $teal 'Réservation — racine' @(
    'ReservationId · UsagerId · VeloId',
    'Échéance à dix minutes (V6)',
    'En cours → expirée : ReservationExpiree',
    'En cours → annulée pour panne (H1)',
    'Exclusivité V6, sanction V7 à intégrer') 25
Arrow $g @(375, 520, 375, 680) $false $navy
Text $g 'Composition' 400 560 $navy 26 $false
Text $g '0..1 location en cours' 400 595 $navy 26 $false
Arrow $g @(900, 350, 800, 350, 800, 845, 700, 845) $true $teal
Text $g 'Référence' 815 560 $teal 26 $false
Text $g 'LocationId' 815 595 $teal 26 $false
Arrow $g @(1225, 680, 1225, 520) $true $teal
Text $g 'Référence VeloId' 1250 585 $teal 26 $false
Box $g 50 1080 1500 330 $gray 'Événements, policies et domain services' @(
    'Événements : LocationCommencee, LocationTerminee, GratuiteStationPleineAccordee, CreditDeFermetureAccorde,',
    'CompteBloque, ImpayesRegularises, VeloMisHorsService, VeloRemisEnCirculation, BatterieChangee, ReservationExpiree',
    'Policy codée (V17) : DebitRefuse (CourseFacturee) → BlocageApresDebitRefuse → Usager.bloquerPourImpaye()',
    'Policy H1 : VeloMisHorsService → AnnulationReservationApresPanne → ReservationAnnuleePourPanne',
    'Domain services : VelosLouablesPour (location) · CalculDuPrixDeLaCourse (facturation)',
    'Value objects : identifiants, Caution, Montant, Formule, Telemetrie, Position, PourcentageBatterie') 23
Text $g 'Entre agrégats, seul un identifiant circule ; commandes séquentielles (H9).' 56 1440 $muted 26 $false
Save $bmp $g 'modele-courant'
