$ErrorActionPreference = "Stop"

if (-not (Get-Command docker -ErrorAction SilentlyContinue)) {
    Write-Host "ERROR: 'docker' was not found on PATH." -ForegroundColor Red
    Write-Host ""
    Write-Host "Option 1 (Recommended): Install Docker Desktop for Windows:" -ForegroundColor Yellow
    Write-Host "  winget install Docker.DockerDesktop"
    Write-Host "  Then start Docker Desktop, open a new terminal, and run .\scripts\setup.ps1 again."
    Write-Host ""
    Write-Host "Option 2 (Without Docker): Install PostgreSQL 16 + pgvector, Ollama, and faster-whisper-server natively:" -ForegroundColor Yellow
    Write-Host "  winget install Ollama.Ollama"
    Write-Host "  ollama pull phi4-mini"
    Write-Host "  ollama pull nomic-embed-text"
    exit 1
}

Write-Host "Starting Lecture-to-Study-Pack local services..." -ForegroundColor Cyan
docker compose up -d

Write-Host "Waiting for PostgreSQL to be healthy..."
while ($true) {
    $result = docker compose exec -T postgres pg_isready -U studypack 2>$null
    if ($LASTEXITCODE -eq 0) { break }
    Start-Sleep -Seconds 2
}
Write-Host "PostgreSQL is ready." -ForegroundColor Green

Write-Host "Waiting for Ollama to be ready..."
while ($true) {
    try {
        Invoke-RestMethod -Uri "http://localhost:11434/api/tags" -Method Get | Out-Null
        break
    } catch {
        Start-Sleep -Seconds 2
    }
}
Write-Host "Ollama is ready." -ForegroundColor Green

Write-Host "Pulling default models (phi4-mini, nomic-embed-text)..."
docker compose exec -T ollama ollama pull phi4-mini
docker compose exec -T ollama ollama pull nomic-embed-text

Write-Host ""
Write-Host "Setup complete! Start the backend with: mvn spring-boot:run" -ForegroundColor Green
Write-Host "Start the React frontend with: cd frontend; npm install; npm run dev" -ForegroundColor Green
