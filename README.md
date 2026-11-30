# Lecture-to-Study-Pack

> **Miss a class, or struggle to take notes, and still walk away with everything you need to study.**

**Lecture-to-Study-Pack** is a 100% local-first, open-source application that turns lecture recordings (audio/video) into complete study packs: timestamped captions, structured summaries, key terms with definitions, and interactive practice quizzes. No API keys, no cloud services, and no required GPU.

## Features

- **Audio & Video Upload**: Supports `.mp3`, `.wav`, `.m4a`, `.mp4`, `.webm` up to 500 MB with SHA-256 deduplication.
- **Local Speech-to-Text**: Extracts 16 kHz mono audio via FFmpeg, chunks long lectures with overlap, and transcribes locally via `faster-whisper-server` / `whisper.cpp` using Spring AI.
- **Map-Reduce Study Pack Generation**: Uses local LLMs via Ollama (`phi4-mini` default, `qwen2.5:1.5b` lite) with Spring AI structured outputs and automatic schema-repair retries.
- **Durable Background Jobs**: PostgreSQL-backed `SKIP LOCKED` job queue with step-level progress tracking, SSE live updates, cancellation, and retry-from-failed-step.
- **Accessible React + Vite Frontend**: Synced audio player with clickable captions & key terms, SRT/VTT/Markdown export, interactive quiz runner, adjustable text size, high-contrast mode, and dyslexia-friendly font toggle.

## Prerequisites

- **Java 21** & **Maven 3.9+**
- **Node.js 18+** & **npm** (for React + Vite frontend)
- **Docker & Docker Compose** (PostgreSQL + pgvector, Ollama, faster-whisper-server)
- **FFmpeg & ffprobe** on your `PATH` (for media preprocessing)

## Quick Start

1. **Start local AI & database services**:
   - Windows (PowerShell): `./scripts/setup.ps1`
   - Linux/macOS (Bash): `./scripts/setup.sh`
2. **Start the Spring Boot backend**:
   ```bash
   mvn spring-boot:run
   ```
   Use `--spring-boot.run.profiles=lite` for 8 GB RAM / CPU-only laptops, or `accelerated` for GPU.
3. **Start the React + Vite frontend**:
   ```bash
   cd frontend
   npm install
   npm run dev
   ```
4. Open `http://localhost:5173` in your browser.

## Hardware Profiles

| Profile | Hardware | Transcription | LLM |
| --- | --- | --- | --- |
| `lite` | CPU only, 8 GB RAM | Whisper base/small (int8) | `qwen2.5:1.5b` |
| `default` | CPU only, 16 GB RAM, 6+ cores | Whisper small (int8) | `phi4-mini` (4k ctx) |
| `accelerated` | 4 GB+ VRAM GPU | Whisper small/medium (CUDA) | `phi4-mini` (8k ctx) |

## REST API Endpoints

| Method | Endpoint | Purpose |
| --- | --- | --- |
| `POST` | `/api/lectures` | Upload audio/video file (`202 Accepted` with `{lectureId, jobId}`) |
| `GET` | `/api/lectures` | List lectures |
| `GET` | `/api/lectures/{id}` | Get lecture metadata & study pack status |
| `GET` | `/api/lectures/{id}/media` | Stream lecture audio/video |
| `GET` | `/api/lectures/{id}/transcript?format=json\|srt\|vtt` | Get transcript or download captions |
| `GET` | `/api/lectures/{id}/study-pack` | Get summary, key terms, and quiz |
| `DELETE` | `/api/lectures/{id}` | Delete lecture and derived assets |
| `GET` | `/api/jobs/{id}` | Poll job state, steps, and progress |
| `GET` | `/api/jobs/{id}/events` | SSE stream of job status updates |
| `POST` | `/api/jobs/{id}/cancel` | Cancel running job |
| `POST` | `/api/jobs/{id}/retry` | Retry from failed step |
| `POST` | `/api/study-packs/{id}/attempts` | Submit quiz answers & get scored feedback |

## License

MIT
