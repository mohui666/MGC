# Read-only checks for the installed client and MGC. No account data is sent.
[CmdletBinding()]
param(
    [string]$GameDirectory,
    [string]$ProfilePath,
    [switch]$ClientOnly
)
$ErrorActionPreference = 'Stop'
$project = Split-Path (Split-Path $PSScriptRoot -Parent) -Parent
$expected = '7.3.0'
if (-not $GameDirectory) {
    $environmentFile = Join-Path $project 'local/environment.json'
    $saved = Join-Path $PSScriptRoot 'game-path.txt'
    $candidates = @()
    if (Test-Path -LiteralPath $environmentFile -PathType Leaf) {
        $candidates += (Get-Content -LiteralPath $environmentFile -Raw -Encoding UTF8 | ConvertFrom-Json).gameDirectory
    }
    if (Test-Path -LiteralPath $saved -PathType Leaf) {
        $candidates += [IO.File]::ReadAllText($saved).Trim()
    }
    $candidates += $env:GAME_PATH
    foreach ($key in @('HKCU:\Software\miHoYo\HYP\1_1\hk4e_cn','HKLM:\Software\WOW6432Node\miHoYo\HYP\1_1\hk4e_cn')) {
        $candidates += (Get-ItemProperty -LiteralPath $key -ErrorAction SilentlyContinue).GameInstallPath
    }
    $candidates += Join-Path $env:ProgramFiles 'miHoYo Launcher\games\Genshin Impact Game'
    $GameDirectory = $candidates | Where-Object {
        $_ -and (Test-Path -LiteralPath (Join-Path $_ 'YuanShen.exe') -PathType Leaf)
    } | Select-Object -First 1
}
if (-not $GameDirectory) { throw 'CN game not found. Supply -GameDirectory.' }
$game = (Resolve-Path -LiteralPath $GameDirectory).ProviderPath
$ini = Get-Content -LiteralPath (Join-Path $game 'config.ini') -Raw -Encoding UTF8
$version = [regex]::Match($ini, '(?m)^\s*game_version\s*=\s*([0-9.]+)\s*$').Groups[1].Value
if ($version -ne $expected) { throw "Expected CN client $expected. Found '$version'." }
$manifest = @{}
foreach ($line in [IO.File]::ReadLines((Join-Path $game 'pkg_version'))) {
    if (-not $line.Trim()) { continue }
    $row = $line | ConvertFrom-Json
    $manifest[$row.remoteName.Replace('\','/')] = $row
}
$required = @('YuanShen.exe','YuanShen_Data/Plugins/AccountPlatNative.dll',
    'YuanShen_Data/Plugins/Astrolabe.dll','YuanShen_Data/StreamingAssets/asb_settings.json')
foreach ($relative in $required) {
    $file = Get-Item -LiteralPath (Join-Path $game $relative)
    $record = $manifest[$relative]
    if (-not $record -or $file.Length -ne $record.fileSize -or
        (Get-FileHash -LiteralPath $file.FullName -Algorithm MD5).Hash -ne $record.md5) {
        throw "Package manifest mismatch for $relative"
    }
}
Write-Output "CN $version checked against local manifest ($($required.Count) files)."
if ($ClientOnly) { return }

if (-not $ProfilePath) {
    $localProfile = Join-Path $PSScriptRoot 'profile.json'
    if (Test-Path -LiteralPath $localProfile -PathType Leaf) { $ProfilePath = $localProfile }
}
if ($ProfilePath) {
    $base = (Get-Content -LiteralPath $ProfilePath -Raw -Encoding UTF8 | ConvertFrom-Json).serverUrl
} else {
    $config = Join-Path $project 'config.json'
    $port = 8088
    if (Test-Path -LiteralPath $config -PathType Leaf) {
        $port = (Get-Content -LiteralPath $config -Raw -Encoding UTF8 | ConvertFrom-Json).server.http.bindPort
    }
    $base = "http://127.0.0.1:$port"
}
$uri = $null
if (-not [Uri]::TryCreate($base,[UriKind]::Absolute,[ref]$uri) -or
    $uri.Scheme -notin @('http','https') -or $uri.UserInfo -or $uri.Query -or
    $uri.Fragment -or $uri.AbsolutePath -ne '/' -or $uri.Port -lt 1) {
    throw 'Invalid profile serverUrl. Use a root HTTP(S) URL without credentials.'
}
try {
    $status = Invoke-RestMethod -Uri ($uri.GetLeftPart([UriPartial]::Authority) + '/status/server') -TimeoutSec 8 -MaximumRedirection 0
} catch {
    throw 'MGC status unavailable. Check the address and start the server in the MGC panel.'
}
if ($null -eq $status.retcode -or $status.retcode -ne 0 -or $status.status.version -ne $version) {
    throw "MGC server status or version mismatch. Expected $version."
}
Write-Output "MGC $version HTTP status OK. This does not test game login or UDP."
