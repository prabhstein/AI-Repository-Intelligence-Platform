# AI Repository Intelligence Platform

Production-grade Step 1 MVP for cloning GitHub repositories, indexing source files, generating embeddings, performing repository-scoped semantic search, answering grounded repository questions, and extracting lightweight Spring architecture insight.

## Stack

- Java 21, Spring Boot 3, Maven
- PostgreSQL 16 with pgvector
- OpenAI embeddings and chat APIs, with Spring AI dependency included for provider evolution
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

1. Set your OpenAI API key:

```bash
export OPENAI_API_KEY=sk-...
```

2. Start the platform:

```bash
docker compose up --build
```

3. Open:

- Frontend: http://localhost:5173
- Backend Swagger UI: http://localhost:8080/swagger-ui.html
- Health: http://localhost:8080/actuator/health
- Metrics: http://localhost:8080/actuator/metrics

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

## Scalability Notes

The MVP is intentionally one deployable backend with modular package boundaries. The next production step is to split indexing into a queue-backed worker with resumable jobs, add organization/project tenancy, and introduce AST-grade parsers for Java and framework-specific relationship extraction.
