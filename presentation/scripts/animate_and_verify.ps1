$ErrorActionPreference = "Stop"

$pptxPath = "d:\WEB PROJECTS\HCM\presentation\HCM_Project_Presentation.pptx"
$previewDir = "d:\WEB PROJECTS\HCM\presentation\preview"
New-Item -ItemType Directory -Force -Path $previewDir | Out-Null

$ppt = New-Object -ComObject PowerPoint.Application
$ppt.Visible = [Microsoft.Office.Core.MsoTriState]::msoTrue
$pres = $ppt.Presentations.Open($pptxPath, $false, $false, $true)

# Verified MsoAnimEffect constants (Office 12.0)
$EFFECT_FADE = 10
$EFFECT_FLY = 2
$EFFECT_WIPE = 22
$EFFECT_ZOOM = 23
$EFFECT_RISE = 38
$EFFECT_GROW = 41
$EFFECT_SPIN = 61
$EFFECT_TEETER = 62

# MsoAnimDirection: 1=Up, 2=Right, 3=Down, 4=Left (Wait: for Fly/Wipe: 1=FromTop, 2=FromRight, 3=FromBottom, 4=FromLeft)
# PpEntryEffect transitions:
$TR_FADE_SMOOTH = 3849
$TR_PUSH_RIGHT = 3851
$TR_COVER_RIGHT = 3846
$TR_WIPE_RIGHT = 2819

$slideTransitions = @{
    1 = $TR_FADE_SMOOTH
    2 = $TR_FADE_SMOOTH
    3 = $TR_PUSH_RIGHT
    4 = $TR_FADE_SMOOTH
    5 = $TR_FADE_SMOOTH
    6 = $TR_COVER_RIGHT
    7 = $TR_FADE_SMOOTH
    8 = $TR_PUSH_RIGHT
    9 = $TR_FADE_SMOOTH
    10 = $TR_COVER_RIGHT
    11 = $TR_PUSH_RIGHT
    12 = $TR_FADE_SMOOTH
    13 = $TR_FADE_SMOOTH
    14 = $TR_WIPE_RIGHT
    15 = $TR_FADE_SMOOTH
    16 = $TR_FADE_SMOOTH
}

$totalAnimations = 0

foreach ($slide in $pres.Slides) {
    $idx = $slide.SlideIndex
    $slide.SlideShowTransition.EntryEffect = $slideTransitions[$idx]
    $slide.SlideShowTransition.Speed = 2 # Medium (~1s)

    # Clear any existing effects
    while ($slide.TimeLine.MainSequence.Count -gt 0) {
        $slide.TimeLine.MainSequence.Item(1).Delete()
    }

    $animShapes = @()
    foreach ($sh in $slide.Shapes) {
        if ($sh.Name -match '^ANIM_(\d+)_(.+)$') {
            $animShapes += [PSCustomObject]@{
                Shape = $sh
                Step = [int]$matches[1]
                Mode = $matches[2]
            }
        }
    }

    $sorted = $animShapes | Sort-Object -Property Step
    $prevStep = -1

    foreach ($item in $sorted) {
        $trigger = if ($item.Step -eq $prevStep) { 2 } else { 3 } # 2=WithPrevious, 3=AfterPrevious
        $prevStep = $item.Step

        $effId = $EFFECT_FADE
        $dur = 0.60
        $dir = $null

        switch ($item.Mode) {
            "FADE"   { $effId = $EFFECT_FADE; $dur = 0.55 }
            "ZOOM"   { $effId = $EFFECT_ZOOM; $dur = 0.65 }
            "RISE"   { $effId = $EFFECT_RISE; $dur = 0.65 }
            "GROW"   { $effId = $EFFECT_GROW; $dur = 0.70 }
            "FLY_L"  { $effId = $EFFECT_FLY; $dur = 0.65; $dir = 4 }
            "FLY_R"  { $effId = $EFFECT_FLY; $dur = 0.65; $dir = 2 }
            "FLY_B"  { $effId = $EFFECT_FLY; $dur = 0.65; $dir = 3 }
            "WIPE_R" { $effId = $EFFECT_WIPE; $dur = 0.50; $dir = 4 }
            "WIPE_D" { $effId = $EFFECT_WIPE; $dur = 0.50; $dir = 1 }
            "WIPE_U" { $effId = $EFFECT_WIPE; $dur = 0.50; $dir = 3 }
            "EMPH"   { $effId = $EFFECT_TEETER; $dur = 0.55 }
            default  { $effId = $EFFECT_FADE; $dur = 0.55 }
        }

        $effect = $slide.TimeLine.MainSequence.AddEffect($item.Shape, $effId, 0, $trigger)
        $effect.Timing.Duration = $dur
        if ($null -ne $dir) {
            try { $effect.EffectParameters.Direction = $dir } catch {}
        }
        $totalAnimations++
    }

    Write-Output ("Slide {0:D2}: Transition={1}, Animations={2}" -f $idx, $slide.SlideShowTransition.EntryEffect, $slide.TimeLine.MainSequence.Count)
}

$pres.Save()

# Export PNG previews of every slide
foreach ($slide in $pres.Slides) {
    $outPng = Join-Path $previewDir ("slide_{0:D2}.png" -f $slide.SlideIndex)
    $slide.Export($outPng, "PNG", 1600, 900)
}

# Verify real SlideShow mode navigation across all 16 slides
$pres.SlideShowSettings.ShowType = 1
$pres.SlideShowSettings.AdvanceMode = 1
$ssWnd = $pres.SlideShowSettings.Run()
Start-Sleep -Milliseconds 600
$visited = @()
for ($s = 1; $s -le $pres.Slides.Count; $s++) {
    $ssWnd.View.GotoSlide($s)
    Start-Sleep -Milliseconds 120
    $visited += $ssWnd.View.CurrentShowPosition
}
$ssWnd.View.Exit()
$pres.Close()
$ppt.Quit()
[System.Runtime.Interopservices.Marshal]::ReleaseComObject($ppt) | Out-Null

Write-Output ("TOTAL_ANIMATIONS={0}" -f $totalAnimations)
Write-Output ("SLIDESHOW_VERIFIED_SLIDES=" + ($visited -join ","))
