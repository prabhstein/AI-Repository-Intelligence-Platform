# Architecture

```mermaid
flowchart LR
  UI["React Engineering Dashboard"] --> API["Spring Boot REST API"]
  API --> Repo["Repository Service"]
  API --> Index["Indexing Service"]
  API --> Search["Search Service"]
  API --> QA["Q&A Service"]
  Repo --> Git["Local Git Workspace"]
  Index --> Chunker["Semantic Chunker"]
  Index --> Arch["Architecture Analyzer"]
  Chunker --> Emb["Embedding Service"]
  Search --> Emb
  QA --> Search
  QA --> LLM["OpenAI Chat Completion"]
  Emb --> OpenAI["OpenAI Embeddings API"]
  Index --> PG["PostgreSQL + pgvector"]
  Search --> PG
  Arch --> PG
  API --> OTel["OpenTelemetry"]
```

## Service Boundaries

- Repository service validates GitHub URLs, owns clone/refresh lifecycle, and stores repository status.
- Indexing service scans supported files, ignores build/binary paths, chunks content, creates embeddings, stores chunks, and extracts architecture metadata.
- Embedding service isolates OpenAI API usage behind a small interface so later providers can be added without changing indexing/search/Q&A.
- Search service owns vector retrieval and repository-scoped top-k ranking.
- Q&A service constructs grounded prompts from retrieved chunks and returns citations.
- Architecture analyzer provides lightweight Spring-aware inventory for controllers, endpoints, services, repositories, and service dependencies.

## MVP Tradeoffs

- The backend is one deployable Spring Boot service with internal modules. This keeps local setup practical for Step 1 while preserving boundaries that can split into services later.
- Java parsing uses annotation-aware regex extraction for speed and low dependency weight. A future step should replace this with JavaParser or OpenRewrite for full AST fidelity.
- Embeddings are generated synchronously inside the indexing job. For larger repositories, move chunk embedding work to a queue and add resumable job checkpoints.
- pgvector uses IVFFlat. For large multi-tenant deployments, tune lists/probes per table size and consider partitioning chunks by repository or organization.
