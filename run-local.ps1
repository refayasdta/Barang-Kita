$ErrorActionPreference = "Stop"
Set-Location -Path $PSScriptRoot

$localProps = "src\main\resources\application-local.properties"
$exampleProps = "src\main\resources\application-local.properties.example"

if (-not (Test-Path $localProps)) {
    Write-Host "Creating $localProps from template..." -ForegroundColor Cyan
    Copy-Item $exampleProps $localProps
}

$propsContent = Get-Content $localProps -Raw
$usesLocalDockerDb = $propsContent -match "(?m)^\s*spring\.datasource\.url=.*localhost:5433"

if ($usesLocalDockerDb) {
    Write-Host "Checking local Docker PostgreSQL database (port 5433)..." -ForegroundColor Cyan
    docker info *> $null
    if ($LASTEXITCODE -ne 0) {
        Write-Host ""
        Write-Host "Docker Desktop is not running yet!" -ForegroundColor Yellow
        Write-Host "Please either:" -ForegroundColor Yellow
        Write-Host "  1. Open Docker Desktop, wait until it starts, and run .\run-local.ps1 again; OR"
        Write-Host "  2. Edit $localProps to uncomment Option B (Supabase) if you don't want to use Docker."
        exit 1
    }

    docker compose up -d --wait
    if ($LASTEXITCODE -ne 0) {
        Write-Host "Failed to start local PostgreSQL container." -ForegroundColor Red
        exit 1
    }
    Write-Host "Local database is ready!" -ForegroundColor Green
}

Write-Host "Starting Barang Kita locally at http://localhost:8080 (Press Ctrl+C to stop)..." -ForegroundColor Green
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
