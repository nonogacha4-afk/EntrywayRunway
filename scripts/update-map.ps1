param(
    [string]$ProjectRoot = (Split-Path -Parent $PSScriptRoot)
)

$gradlePath = Join-Path $ProjectRoot "app\build.gradle.kts"
$gradleText = Get-Content -Raw -Encoding UTF8 $gradlePath
$verName = if ($gradleText -match 'versionName\s*=\s*"([^"]+)"') { $Matches[1] } else { "unknown" }
$verCode = if ($gradleText -match 'versionCode\s*=\s*(\d+)') { $Matches[1] } else { "?" }

function Get-FileIndexEntry {
    param([string]$FilePath, [string]$BaseRoot)
    $rel = $FilePath.Substring($BaseRoot.Length).TrimStart('\', '/') -replace '\\', '/'
    $lines = Get-Content -Encoding UTF8 $FilePath
    $total = $lines.Count
    $symbols = New-Object System.Collections.Generic.List[string]

    for ($i = 0; $i -lt $lines.Count; $i++) {
        $line = $lines[$i]
        $ln = $i + 1
        if ($line -match '^(?:internal\s+)?(?:data\s+|sealed\s+|enum\s+)?(?:class|interface|object)\s+([A-Za-z_][A-Za-z0-9_]*)') {
            $symbols.Add("$($Matches[1])(L$ln)")
        } elseif ($line -match '^(?:\s{0,4})(?:suspend\s+|override\s+|internal\s+)?fun\s+([A-Za-z_][A-Za-z0-9_]*)\s*\(' -and $line -notmatch '^\s*private\s') {
            $name = $Matches[1]
            if ($symbols -notcontains "$name(L$ln)") {
                $symbols.Add("$name(L$ln)")
            }
        }
    }

    if ($symbols.Count -eq 0) {
        return "- ``$rel`` ($total lines)"
    }
    $preview = $symbols -join ", "
    return "- ``$rel`` ($total L) - $preview"
}

$javaRoot = Join-Path $ProjectRoot "app\src\main\java\com\entryway\runway"
$testRoot = Join-Path $ProjectRoot "app\src\test\java\com\entryway\runway"

$coreFiles = Get-ChildItem -Path $javaRoot -Filter "*.kt" -File | Sort-Object Name
$dataDomainMedia = @()
foreach ($sub in @("data", "domain", "media")) {
    $dir = Join-Path $javaRoot $sub
    if (Test-Path $dir) {
        $dataDomainMedia += Get-ChildItem -Path $dir -Filter "*.kt" -File | Sort-Object Name
    }
}
$uiTheme = @(Get-ChildItem -Path (Join-Path $javaRoot "ui\theme") -Filter "*.kt" -File | Sort-Object Name)
$uiRootFiles = @(Get-ChildItem -Path (Join-Path $javaRoot "ui") -Filter "*.kt" -File | Sort-Object Name)
$uiComponents = @(Get-ChildItem -Path (Join-Path $javaRoot "ui\components") -Filter "*.kt" -File | Sort-Object Name)
$uiScreens = @(Get-ChildItem -Path (Join-Path $javaRoot "ui\screens") -Filter "*.kt" -Recurse -File | Sort-Object FullName)
$testFiles = if (Test-Path $testRoot) { @(Get-ChildItem -Path $testRoot -Filter "*.kt" -Recurse -File | Sort-Object Name) } else { @() }

$em = [string][char]0x2014
$appTitle = [string]::new([char[]]@(0xD604,0xAD00,0x0020,0xB7F0,0xC6E8,0xC774))

$sb = New-Object System.Text.StringBuilder
[void]$sb.AppendLine("# CODEBASE_MAP.md $em EntrywayRunway ($appTitle Android)")
[void]$sb.AppendLine("")
[void]$sb.AppendLine("> Auto-indexed Line Map (``v$verName``, ``versionCode = $verCode``). Refresh after edits with:")
[void]$sb.AppendLine("> ``powershell -ExecutionPolicy Bypass -File scripts/update-map.ps1``")
[void]$sb.AppendLine("")
[void]$sb.AppendLine("## Build, Scripts & Resources")
[void]$sb.AppendLine("- ``gradle/libs.versions.toml`` $em Version catalog (AGP, Kotlin, Compose BOM, CameraX, ONNX Runtime, ML Kit, MediaPipe, Coil)")
[void]$sb.AppendLine("- ``app/build.gradle.kts`` $em App config & dependencies (``v$verName`` / ``versionCode $verCode``)")
[void]$sb.AppendLine("- ``app/src/main/AndroidManifest.xml`` $em ``largeHeap``, ML Kit metadata, FileProvider")
[void]$sb.AppendLine("- ``scripts/update-map.ps1`` $em Automatic Kotlin symbol & line-number indexer")
[void]$sb.AppendLine("- ``scripts/prune-releases.ps1`` $em Prunes older GitHub releases & orphan tags (max 5 retained)")
[void]$sb.AppendLine("- ``GLOSSARY.md`` & ``docs/adr/`` $em Shared domain vocabulary & architecture decision records (ADR-0001..0004)")
[void]$sb.AppendLine("- ``app/src/main/res/drawable-nodpi/`` $em Google Flow art assets (``ic_launcher_foreground.png``, ``ic_cutout_scissors.png``, ``ic_settings_gear.png``)")
foreach ($f in $coreFiles) {
    [void]$sb.AppendLine((Get-FileIndexEntry -FilePath $f.FullName -BaseRoot $ProjectRoot))
}

[void]$sb.AppendLine("")
[void]$sb.AppendLine("## Data, Domain & AI Media Engine")
foreach ($f in $dataDomainMedia) {
    [void]$sb.AppendLine((Get-FileIndexEntry -FilePath $f.FullName -BaseRoot $ProjectRoot))
}

[void]$sb.AppendLine("")
[void]$sb.AppendLine("## UI, Components & Screens")
foreach ($f in ($uiTheme + $uiRootFiles + $uiComponents + $uiScreens)) {
    [void]$sb.AppendLine((Get-FileIndexEntry -FilePath $f.FullName -BaseRoot $ProjectRoot))
}

[void]$sb.AppendLine("")
[void]$sb.AppendLine("## Unit Tests")
foreach ($f in $testFiles) {
    [void]$sb.AppendLine((Get-FileIndexEntry -FilePath $f.FullName -BaseRoot $ProjectRoot))
}

$outPath = Join-Path $ProjectRoot "CODEBASE_MAP.md"
[System.IO.File]::WriteAllText($outPath, $sb.ToString(), (New-Object System.Text.UTF8Encoding($false)))
Write-Output "Updated $outPath (v$verName, versionCode=$verCode)"
