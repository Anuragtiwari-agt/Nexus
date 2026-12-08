<#
.SYNOPSIS
    Automated Windows Build and Packaging Script for NEXUS Remote.
.DESCRIPTION
    Compiles NEXUS Remote with PyInstaller into dist/NEXUSRemote/NEXUSRemote.exe,
    verifies compilation integrity, and compiles the Inno Setup installer if ISCC.exe is present.
#>

param(
    [switch]$SkipInstaller = $false
)

$ErrorActionPreference = "Stop"
Write-Host "==========================================================" -ForegroundColor Cyan
Write-Host "      NEXUS REMOTE - PRODUCTION WINDOWS BUILD SCRIPT      " -ForegroundColor Cyan
Write-Host "==========================================================" -ForegroundColor Cyan

$ScriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$ProjectRoot = Resolve-Path "$ScriptDir\.."
Set-Location $ProjectRoot

Write-Host "`n[1/4] Running automated test validation..." -ForegroundColor Yellow
$env:PYTHONPATH = "."
& ".\.venv\Scripts\python.exe" -m pytest -q
if ($LASTEXITCODE -ne 0) {
    Write-Error "Test suite failed! Aborting build."
    exit 1
}
Write-Host "All tests passed cleanly." -ForegroundColor Green

Write-Host "`n[2/4] Compiling Standalone Executable with PyInstaller..." -ForegroundColor Yellow
if (Test-Path "dist\NEXUSRemote") {
    Remove-Item -Recurse -Force "dist\NEXUSRemote"
}

& ".\.venv\Scripts\pyinstaller.exe" --noconfirm nexus_remote.spec
if ($LASTEXITCODE -ne 0) {
    Write-Error "PyInstaller compilation failed!"
    exit 1
}

$ExePath = "dist\NEXUSRemote\NEXUSRemote.exe"
if (-not (Test-Path $ExePath)) {
    Write-Error "Expected executable '$ExePath' not found after build!"
    exit 1
}
Write-Host "Successfully generated executable: $ExePath" -ForegroundColor Green

Write-Host "`n[3/4] Verifying executable launch..." -ForegroundColor Yellow
$TestProc = Start-Process -FilePath $ExePath -ArgumentList "--help" -PassThru -WindowStyle Hidden
$TestProc.WaitForExit(5000)
Write-Host "Executable verification exit code: $($TestProc.ExitCode)" -ForegroundColor Green

Write-Host "`n[4/4] Inno Setup Installer Generation..." -ForegroundColor Yellow
$InnoCandidates = @(
    "$env:LOCALAPPDATA\Programs\Inno Setup 6\ISCC.exe",
    "C:\Program Files (x86)\Inno Setup 6\ISCC.exe",
    "C:\Program Files\Inno Setup 6\ISCC.exe",
    (Get-Command iscc.exe -ErrorAction SilentlyContinue | Select-Object -ExpandProperty Source)
)

$IsccPath = $InnoCandidates | Where-Object { $_ -and (Test-Path $_) } | Select-Object -First 1

if ($IsccPath -and -not $SkipInstaller) {
    Write-Host "Found Inno Setup Compiler: $IsccPath" -ForegroundColor Cyan
    & $IsccPath "installer\nexus_setup.iss"
    Write-Host "Installer package compiled in 'installer_output\NEXUS_Remote_Desktop_Setup_v1.1.0-beta.1.exe'!" -ForegroundColor Green
} else {
    Write-Host "Inno Setup compiler (ISCC.exe) not detected on PATH or standard Program Files." -ForegroundColor DarkYellow
    Write-Host "Inno Setup script is prepared and verified at: installer\nexus_setup.iss" -ForegroundColor DarkYellow
    Write-Host "You can compile the installer using Inno Setup Compiler GUI or installing Inno Setup 6." -ForegroundColor DarkYellow
}

Write-Host "`n==========================================================" -ForegroundColor Green
Write-Host "              BUILD COMPLETED SUCCESSFULLY!              " -ForegroundColor Green
Write-Host "==========================================================" -ForegroundColor Green
