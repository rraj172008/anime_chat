# Starts Anime Chat on this computer. Reads your settings from the .env file, so you never have to paste them again.
$ErrorActionPreference = 'Stop'
$here = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $here
$envFile = Join-Path $here '.env'
$names = @('DB_URL', 'DB_USERNAME', 'DB_PASSWORD', 'GEMINI_API_KEY', 'CLOUDINARY_CLOUD_NAME', 'CLOUDINARY_API_KEY', 'CLOUDINARY_API_SECRET')

if (Test-Path $envFile) {
    foreach ($raw in Get-Content $envFile) {
        $line = $raw.Trim()
        if (-not $line -or $line.StartsWith('#') -or -not $line.Contains('=')) { continue }
        $i = $line.IndexOf('=')
        $k = $line.Substring(0, $i).Trim() -replace '^export\s+', ''
        $v = $line.Substring($i + 1).Trim()
        if ($v.Length -ge 2 -and (($v.StartsWith('"') -and $v.EndsWith('"')) -or ($v.StartsWith("'") -and $v.EndsWith("'")))) { $v = $v.Substring(1, $v.Length - 2) }
        # a value already set in this window wins
        if ($v -and -not [Environment]::GetEnvironmentVariable($k)) { [Environment]::SetEnvironmentVariable($k, $v) }
    }
}
$missing = @($names | Where-Object { -not [Environment]::GetEnvironmentVariable($_) })
if ($missing.Count -gt 0) {
    if (-not (Test-Path $envFile)) {
        $text = "# Your private settings. This file stays on your computer and is ignored by Git.`r`n" +
                "DB_URL=jdbc:mysql://localhost:3306/animechat`r`n" +
                (($names | Where-Object { $_ -ne 'DB_URL' } | ForEach-Object { "$_=" }) -join "`r`n") +
                "`r`n`r`n# Optional: automatic story pictures (free Cloudflare account)`r`nCF_ACCOUNT_ID=`r`nCF_API_TOKEN=`r`n"
        [IO.File]::WriteAllText($envFile, $text)
        Write-Host 'I made a file called .env in your project folder.' -ForegroundColor Yellow
    }
    Write-Host ('Fill in these lines in .env, save it, then run this again: ' + ($missing -join ', ')) -ForegroundColor Yellow
    exit 1
}
# "clean" matters: it removes the compiled classes of the retired features
& mvn spring-boot:run
exit $LASTEXITCODE
