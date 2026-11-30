$ErrorActionPreference = "Stop"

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
