#!/bin/bash
set -e

echo "Starting Lecture-to-Study-Pack local services..."
docker compose up -d

echo "Waiting for PostgreSQL to be healthy..."
until docker compose exec -T postgres pg_isready -U studypack > /dev/null 2>&1; do
  sleep 2
done
echo "PostgreSQL is ready."

echo "Waiting for Ollama to be ready..."
until curl -s http://localhost:11434/api/tags > /dev/null 2>&1; do
  sleep 2
done
echo "Ollama is ready."

echo "Pulling default models (phi4-mini, nomic-embed-text)..."
docker compose exec -T ollama ollama pull phi4-mini
docker compose exec -T ollama ollama pull nomic-embed-text

echo ""
echo "Setup complete! Start the backend with: mvn spring-boot:run"
echo "Start the React frontend with: cd frontend && npm install && npm run dev"
