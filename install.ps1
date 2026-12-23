# Copies the new version into your project and moves the retired files to a backup folder.
# Nothing is deleted and the database is not touched.
param([string]$Project)
$ErrorActionPreference = 'Stop'
$here = Split-Path -Parent $MyInvocation.MyCommand.Path
if (-not $Project) {
    # unzipped inside the project, or next to it?
    foreach ($p in @((Get-Location).Path, (Split-Path -Parent $here), (Split-Path -Parent (Split-Path -Parent $here)))) {
        if ($p -and (Test-Path (Join-Path $p 'pom.xml'))) { $Project = $p; break }
    }
}
if (-not $Project -or -not (Test-Path (Join-Path $Project 'pom.xml'))) {
    Write-Host 'I could not find your project (the folder with pom.xml).' -ForegroundColor Red
    Write-Host 'Open a terminal in the project folder and run this again.'
    exit 1
}
$Project = (Resolve-Path $Project).Path
if (-not (Test-Path (Join-Path $Project 'src/main/java/com/animechat/story/StoryEngine.java'))) {
    Write-Host 'Note: Story Mode was not found in this project. It will be added now.' -ForegroundColor Yellow
}
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$backup = Join-Path $Project ("_backup_" + $stamp)
Write-Host "Project: $Project"

$moved = 0
foreach ($rel in Get-Content (Join-Path $here 'removed.txt')) {
    if (-not $rel.Trim()) { continue }
    $from = Join-Path $Project $rel
    if (Test-Path $from) {
        $to = Join-Path (Join-Path $backup 'removed') $rel
        New-Item -ItemType Directory -Force -Path (Split-Path -Parent $to) | Out-Null
        Move-Item -Force $from $to
        $moved++
    }
}
$src = (Resolve-Path (Join-Path $here 'src')).Path
$new = 0; $changed = 0
foreach ($f in Get-ChildItem -Path $src -Recurse -File) {
    $rel = 'src' + $f.FullName.Substring($src.Length)
    $to = Join-Path $Project $rel
    if (Test-Path $to) {
        $old = Join-Path (Join-Path $backup 'replaced') $rel
        New-Item -ItemType Directory -Force -Path (Split-Path -Parent $old) | Out-Null
        Copy-Item -Force $to $old
        $changed++
    } else { $new++ }
    New-Item -ItemType Directory -Force -Path (Split-Path -Parent $to) | Out-Null
    Copy-Item -Force $f.FullName $to
}
Copy-Item -Force (Join-Path $here 'run.ps1') (Join-Path $Project 'run.ps1')

# keep secrets and backups out of GitHub
$gi = Join-Path $Project '.gitignore'
$have = @(); if (Test-Path $gi) { $have = @(Get-Content $gi | ForEach-Object { $_.Trim() }) }
foreach ($line in @('.env', '_backup_*/', 'anime-chat-game/', 'anime-chat-game.zip')) {
    if ($have -notcontains $line) { Add-Content -Path $gi -Value ("`n" + $line) -NoNewline }
}
Write-Host ''
Write-Host "Done: $new new files, $changed updated, $moved retired files moved out." -ForegroundColor Green
Write-Host "Your old versions are in $backup"
Write-Host ''
Write-Host 'Now start the site with:'
Write-Host '  powershell -ExecutionPolicy Bypass -File run.ps1' -ForegroundColor Cyan
