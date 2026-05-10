# AI Repository Intelligence Platform

Production-grade Step 1 MVP for cloning GitHub repositories, indexing source files, generating embeddings, performing repository-scoped semantic search, answering grounded repository questions, and extracting lightweight Spring architecture insight.

The platform is designed to run with OpenAI embeddings and chat completions when a valid key is configured. For local development, it also includes a deterministic local embedding and Q&A fallback so repository indexing, semantic search, and UI workflows remain usable without a live OpenAI key.

## Stack

- Java 21, Spring Boot 3, Maven
- PostgreSQL 16 with pgvector
- OpenAI embeddings and chat APIs, with deterministic local fallback for development
- OpenTelemetry, Actuator metrics, structured JSON logging
- React, TypeScript, Vite, TailwindCSS
- Docker Compose

## Modules

```text
backend/
  src/main/java/com/prabhstein/airepo/
    repo/        repository metadata, URL validation, Git clone lifecycle, REST APIs
    indexing/    file scanning, chunking, embeddings persistence, architecture analysis
    embedding/   OpenAI embedding and completion client with retry
    search/      vector retrieval and search API
    qa/          grounded Q&A prompt orchestration
    config/      OpenAPI, tracing, HTTP, application settings
frontend/
  src/           engineering dashboard
docs/
  architecture.md
```

## Local Setup

### Prerequisites

- Java 21 or newer
- Maven
- Node.js 20 or newer
- Docker Desktop
- Git

### Environment

Do not commit API keys. Configure OpenAI through your shell or a local `.env` file only.

Use this placeholder when documenting or sharing configuration:

```bash
export OPENAI_API_KEY="<your-openai-api-key>"
```

For local environment files, copy `.env.example` to `.env` and replace only the placeholder values. The `.env` file is intentionally ignored by git.

If `OPENAI_API_KEY` is unset, set to a placeholder, invalid, or quota-limited, the backend falls back to local deterministic embeddings. That fallback is useful for local demos and development, but production deployments should use a valid OpenAI key.

### Run With Docker Compose

Start the full platform:

```bash
docker compose up --build
```

Open:

- Frontend: http://localhost:5173
- Backend Swagger UI: http://localhost:8080/swagger-ui.html
- Health: http://localhost:8080/actuator/health
- Metrics: http://localhost:8080/actuator/metrics

### Run From Source

Start infrastructure:

```bash
docker compose up -d postgres otel-collector
```

Start the backend:

```bash
cd backend
export OPENAI_API_KEY="<your-openai-api-key>"
mvn spring-boot:run
```

Start the frontend in another terminal:

```bash
cd frontend
npm install
npm run dev -- --port 5173
```

### First Indexing Flow

1. Open http://localhost:5173.
2. Add a GitHub repository URL.
3. Open the repository details page.
4. Click `Re-index`.
5. Watch the indexing progress panel until the repository reaches `INDEXED`.
6. Use `Search` or `Q&A` once chunks are available.

## API

Create repository:

```bash
curl -X POST http://localhost:8080/repositories \
  -H "Content-Type: application/json" \
  -d '{"remoteUrl":"https://github.com/spring-projects/spring-petclinic.git"}'
```

List repositories:

```bash
curl http://localhost:8080/repositories
```

Trigger indexing:

```bash
curl -X POST http://localhost:8080/repositories/{repositoryId}/index
```

Indexing status:

```bash
curl http://localhost:8080/repositories/{repositoryId}/indexing-status
```

Semantic search:

```bash
curl -X POST http://localhost:8080/search \
  -H "Content-Type: application/json" \
  -d '{"repositoryId":"...","query":"How does authentication work?","topK":8}'
```

Repository Q&A:

```bash
curl -X POST http://localhost:8080/qa \
  -H "Content-Type: application/json" \
  -d '{"repositoryId":"...","question":"What REST endpoints exist?"}'
```

Architecture inventory:

```bash
curl http://localhost:8080/repositories/{repositoryId}/architecture
```

## Observability

The backend emits:

- `repository.clone.duration`
- `repository.index.duration`
- `embedding.generation.latency`
- `search.latency`
- `llm.token.usage`
- `repository.size.bytes`
- `repository.chunk.count`

Logs are JSON structured through Logback. Traces are emitted via OpenTelemetry OTLP to the collector in Docker Compose.

## AI Provider Behavior

- Valid OpenAI key: indexing uses OpenAI embeddings and Q&A uses OpenAI chat completions.
- Missing or placeholder key: indexing uses local deterministic embeddings; Q&A returns a grounded citation summary from retrieved chunks.
- Invalid or quota-limited key: the backend logs the OpenAI failure and falls back locally so indexing does not fail hard during development.

The local fallback is intentionally deterministic and dependency-light. It is not a replacement for production-grade embeddings, but it keeps the developer workflow unblocked.

## Security Controls

- Only GitHub HTTPS and SSH repository URLs are accepted.
- Repository paths are UUID-based and normalized under `REPOSITORY_WORKSPACE_ROOT`.
- Indexing ignores `.git`, `target`, `build`, `node_modules`, `.gradle`, `dist`, and binary files.
- Per-file size limits prevent accidentally embedding huge artifacts.
- REST requests use Bean Validation and centralized exception handling.

## Development

Backend:

```bash
cd backend
mvn test
mvn spring-boot:run
```

Frontend:

```bash
cd frontend
npm install
npm run dev
```

Validation commands:

```bash
cd backend
mvn test

cd ../frontend
npm run build
```

## Scalability Notes

The MVP is intentionally one deployable backend with modular package boundaries. The next production step is to split indexing into a queue-backed worker with resumable jobs, add organization/project tenancy, and introduce AST-grade parsers for Java and framework-specific relationship extraction.
