# Para TODO lo que arrancó .\arrancar.ps1. Los datos de PostgreSQL NO se borran (están en un volumen)
$proyecto = $PSScriptRoot
$ficheroPid = Join-Path $env:TEMP 'gestioncomercial-wsl.pid'

# 1. parar y quitar los contenedores (con --profile app, también los servicios)
Write-Host "Parando los contenedores..." -ForegroundColor Cyan
wsl.exe --cd $proyecto -e docker compose --profile app down

# 2. dejar que WSL se apague cuando quiera: se para el proceso que lo mantenía despierto
if (Test-Path $ficheroPid) {
    # solo si ese PID sigue siendo wsl.exe (Windows reutiliza los PID)
    Get-Process -Id (Get-Content $ficheroPid) -ErrorAction SilentlyContinue |
        Where-Object ProcessName -eq 'wsl' | Stop-Process
    Remove-Item $ficheroPid
}
Write-Host "Parado." -ForegroundColor Green
