# Pasa TODOS los tests del proyecto con un solo comando, uno detrás de otro (así no se llena la memoria):
#   .\probar.ps1            → la librería, los 4 proyectos de Java y el frontend
#   .\probar.ps1 frontend   → solo ese (auditoria, monolito, cliente-service, cita-service, api-gateway o frontend)
# Necesita Docker en marcha: los tests usan PostgreSQL y Kafka de verdad (Testcontainers)
param([string]$Solo)

# con la unidad en mayúscula: Vitest falla si se entra por "c:"
$raiz = $PSScriptRoot.Substring(0, 1).ToUpper() + $PSScriptRoot.Substring(1)
$mvnw = Join-Path $raiz 'mvnw.cmd'

# la librería va primero y se instala: los demás proyectos la usan
$proyectos = [ordered]@{
    'auditoria'       = 'libs\auditoria'
    'monolito'        = '.'
    'cliente-service' = 'microservicios\cliente-service'
    'cita-service'    = 'microservicios\cita-service'
    'api-gateway'     = 'microservicios\api-gateway'
    'frontend'        = 'frontend'
}
if ($Solo -and -not $proyectos.Contains($Solo)) {
    Write-Host "No existe '$Solo'. Elige uno: $($proyectos.Keys -join ', ')" -ForegroundColor Red
    exit 1
}

$resultado = [ordered]@{}
foreach ($nombre in $proyectos.Keys) {
    if ($Solo -and $nombre -ne $Solo) { continue }
    Write-Host "`n=== $nombre ===" -ForegroundColor Cyan
    if ($nombre -eq 'frontend') {
        Push-Location (Join-Path $raiz 'frontend')
        npx ng test --watch=false
        $codigo = $LASTEXITCODE
        Pop-Location
    } else {
        $fase = if ($nombre -eq 'auditoria') { 'install' } else { 'test' }
        & $mvnw -q -B -f (Join-Path $raiz "$($proyectos[$nombre])\pom.xml") $fase
        $codigo = $LASTEXITCODE
    }
    $resultado[$nombre] = $codigo
}

# resumen
Write-Host "`n=== Resumen ===" -ForegroundColor Cyan
foreach ($nombre in $resultado.Keys) {
    if ($resultado[$nombre] -eq 0) { Write-Host "  OK     $nombre" -ForegroundColor Green }
    else { Write-Host "  FALLA  $nombre" -ForegroundColor Red }
}
if (@($resultado.Values | Where-Object { $_ -ne 0 }).Count -gt 0) { exit 1 }
