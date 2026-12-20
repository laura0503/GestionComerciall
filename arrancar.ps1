# Arranca TODO el proyecto en Docker (WSL) con un solo comando:
#   .\arrancar.ps1            → construye las imágenes y arranca los 5 contenedores
#   .\arrancar.ps1 -SoloBD    → solo PostgreSQL y Kafka (para lanzar los servicios desde el IDE)
# Para pararlo todo: .\parar.ps1
param([switch]$SoloBD)

$proyecto = $PSScriptRoot
$ficheroPid = Join-Path $env:TEMP 'gestioncomercial-wsl.pid'

# 0. sin .env no hay contraseñas ni JWT_SECRETO
if (-not (Test-Path (Join-Path $proyecto '.env'))) {
    Write-Host "Falta el archivo .env. Copia .env.example a .env y rellénalo." -ForegroundColor Red
    exit 1
}

# 1. mantener WSL despierto: si no hay ninguna terminal de WSL abierta, Windows lo apaga
#    al rato y se paran los contenedores. Un proceso oculto que duerme lo evita
$vivo = $false
if (Test-Path $ficheroPid) {
    # Windows reutiliza los PID: comprobar también que sigue siendo wsl.exe
    $proceso = Get-Process -Id (Get-Content $ficheroPid) -ErrorAction SilentlyContinue
    $vivo = [bool]$proceso -and $proceso.ProcessName -eq 'wsl'
}
if (-not $vivo) {
    $proceso = Start-Process wsl.exe -ArgumentList '-e', 'sh', '-c', 'while true; do sleep 60; done' `
        -WindowStyle Hidden -PassThru
    $proceso.Id | Set-Content $ficheroPid
    Write-Host "WSL se mantendrá despierto (proceso $($proceso.Id))" -ForegroundColor DarkGray
}

# 2. arrancar con Docker Compose (dentro de WSL, en la carpeta del proyecto).
#    --wait: no termina hasta que todos los healthchecks están en verde
if ($SoloBD) {
    # los servicios se lanzan desde el IDE: necesitan la librería en el .m2 de Windows
    Write-Host "Instalando la librería de auditoría..." -ForegroundColor Cyan
    & (Join-Path $proyecto 'mvnw.cmd') -q -f (Join-Path $proyecto 'libs\auditoria\pom.xml') install "-Dmaven.test.skip=true"
    if ($LASTEXITCODE -ne 0) { Write-Host "No se pudo instalar la librería" -ForegroundColor Red; exit 1 }

    Write-Host "Arrancando solo PostgreSQL y Kafka..." -ForegroundColor Cyan
    wsl.exe --cd $proyecto -e docker compose up -d --wait
} else {
    Write-Host "Construyendo y arrancando todos los servicios (la primera vez tarda unos minutos)..." -ForegroundColor Cyan
    wsl.exe --cd $proyecto -e docker compose --profile app up -d --build --wait
}
if ($LASTEXITCODE -ne 0) {
    Write-Host "Algo ha fallado. Mira los logs con: wsl -e docker compose --profile app logs" -ForegroundColor Red
    exit $LASTEXITCODE
}

# 3. resumen
wsl.exe --cd $proyecto -e docker compose --profile app ps --format 'table {{.Name}}\t{{.Status}}'
Write-Host ""
if ($SoloBD) {
    Write-Host "PostgreSQL listo en localhost:5433 y Kafka en localhost:9092" -ForegroundColor Green
    Write-Host "  Kafka UI:       http://localhost:8090"
} else {
    Write-Host "Todo listo:" -ForegroundColor Green
    Write-Host "  API (gateway):  http://localhost:8000"
    Write-Host "  Swagger:        http://localhost:8000/swagger-ui.html"
    Write-Host "  PostgreSQL:     localhost:5433"
    Write-Host "  Kafka:          localhost:9092"
    Write-Host "  Kafka UI:       http://localhost:8090"
}
