# DocuTrace
 
**A local RAG workbench for runbooks and architecture docs.** Upload a document, ask a question, and get an answer grounded in your own text, with every step of the pipeline visible: which chunks were retrieved, how similar they were, how long each step took, and how many tokens the model used.
 
Everything runs locally: the language models run on [Ollama](https://ollama.com), and vectors are stored in PostgreSQL with [pgvector](https://github.com/pgvector/pgvector). No cloud APIs, no API keys, and no AI framework: the HTTP calls, SQL, and chunking are written by hand to show how retrieval-augmented generation (RAG) works under the hood.
 
> **Status:** work in progress. Ingestion (upload → chunk → embed → store) is complete. Retrieval, answer generation, and the Angular UI are next. See the [roadmap](#roadmap).
 
---
 
## How it works
 
```mermaid
flowchart LR
    subgraph Ingest["Ingest (done)"]
        A[Document] --> B[ChunkingService<br/>sliding window]
        B --> C[OllamaGateway<br/>embedDocument]
        C --> D[(PostgreSQL<br/>pgvector)]
    end
    subgraph Ask["Ask (in progress)"]
        Q[Question] --> E[OllamaGateway<br/>embedQuery]
        E --> F[Vector search<br/>top-K cosine]
        D --> F
        F --> G[OllamaGateway<br/>generate]
        G --> H[Answer + citations<br/>+ pipeline trace]
    end
```
 
1. **Chunking.** A document is cut into overlapping pieces with a sliding window. Cuts move back to the nearest paragraph break, sentence end, or space, so words and sentences stay whole.
2. **Embedding.** Each chunk becomes a 768-number vector using `nomic-embed-text`, with the task prefixes the model was trained on (`search_document:` / `search_query:`).
3. **Storage.** Chunks and vectors go into a `vector(768)` column with an HNSW index. Re-uploading a document replaces its chunks in a single transaction.
4. **Retrieval and generation** *(next)*: the question is embedded, the closest chunks are found by cosine similarity, and `llama3.2:3b` answers using only those chunks, citing them as `[document #chunk]`.
## Tech stack
 
| Layer | Technology |
|---|---|
| Backend | Java 25, Spring Boot 4.1 (Web MVC, JDBC, Validation, RestClient) |
| Database | PostgreSQL 16 + pgvector 0.8, HNSW index, cosine distance |
| Models | Ollama: `nomic-embed-text` (embeddings), `llama3.2:3b` (chat) |
| Infrastructure | Docker Compose |
| Frontend *(planned)* | Angular |
 
## Getting started
 
### Prerequisites
 
- [Docker Desktop](https://www.docker.com/products/docker-desktop/)
- [Ollama](https://ollama.com/download)
- JDK 21 or newer (developed on 25)
- A GPU is optional but recommended. On an RTX 4070 Laptop GPU, `llama3.2:3b` generates about 90 tokens per second.
### 1. Pull the models
 
```bash
ollama pull nomic-embed-text
ollama pull llama3.2:3b
```
 
### 2. Start the database
 
```bash
docker compose up -d
```
 
This starts PostgreSQL 16 with pgvector on **port 5433** and runs `db/init.sql` on first start to create the `document_chunks` table and its HNSW index.
 
> `init.sql` only runs when the data volume is empty. After changing the schema, recreate it with `docker compose down -v` (this deletes all data).
 
### 3. Run the backend
 
```bash
cd backend
./mvnw spring-boot:run        # Windows: .\mvnw.cmd spring-boot:run
```
 
Check that it can reach the database:
 
```bash
curl http://localhost:8080/api/health
# PostgreSQL 16.x ...
```
 
### 4. Ingest the sample runbook
 
PowerShell:
 
```powershell
$content = [System.IO.File]::ReadAllText((Resolve-Path .\samples\payment-runbook.md))
$body = @{ sourceDoc = "payment-runbook.md"; content = $content; chunkSize = 600; chunkOverlap = 100 } | ConvertTo-Json
 
Invoke-RestMethod -Uri http://localhost:8080/api/ingest -Method Post `
    -ContentType 'application/json; charset=utf-8' `
    -Body ([System.Text.Encoding]::UTF8.GetBytes($body))
```
 
Response:
 
```json
{
  "sourceDoc": "payment-runbook.md",
  "chunksStored": 3,
  "chunksReplaced": 0,
  "chunkSize": 600,
  "chunkOverlap": 100,
  "durationMs": 97
}
```
 
The first request after a pause is slower (several seconds) while Ollama loads the model into memory.
 
## API
 
| Method | Path | Description |
|---|---|---|
| `GET` | `/api/health` | Database version; fails cleanly if the database is down |
| `GET` | `/api/health/chunks` | Number of stored chunks |
| `POST` | `/api/ingest` | Chunk, embed, and store a document (replaces earlier chunks of the same document) |
 
### `POST /api/ingest`
 
| Field | Type | Rules |
|---|---|---|
| `sourceDoc` | string | required, at most 255 characters |
| `content` | string | required, at most 1,000,000 characters |
| `chunkSize` | integer | 100 to 4000 |
| `chunkOverlap` | integer | 0 to 1000, and smaller than `chunkSize` |
 
### Errors
 
Errors use the standard [`ProblemDetail`](https://www.rfc-editor.org/rfc/rfc9457) JSON format.
 
**400**: invalid request, with one message per field:
 
```json
{
  "title": "Validation failed",
  "status": 400,
  "errors": {
    "chunkSize": "must be greater than or equal to 100",
    "overlapSmallerThanSize": "chunkOverlap must be smaller than chunkSize"
  }
}
```
 
**503**: Ollama is down, a model is missing, or a request timed out:
 
```json
{
  "title": "Language model unavailable",
  "status": 503,
  "detail": "Model 'llama9:99b' is not available in Ollama. Run: ollama pull llama9:99b"
}
```
 
## Configuration
 
`backend/src/main/resources/application.properties`:
 
| Property | Default | Purpose |
|---|---|---|
| `spring.datasource.url` | `jdbc:postgresql://localhost:5433/docutrace_db` | Database connection |
| `docutrace.ollama.base-url` | `http://localhost:11434` | Ollama server |
| `docutrace.ollama.embed-model` | `nomic-embed-text` | Must output 768 dimensions to match `vector(768)` |
| `docutrace.ollama.chat-model` | `llama3.2:3b` | Model used for answers |
| `docutrace.ollama.timeout` | `120s` | Read timeout for Ollama calls (cold starts can take ~50 s) |
 
The Ollama settings are validated at startup: the app refuses to start if one is missing.
 
> The database credentials in `docker-compose.yml` and `application.properties` are for local development only.
 
## Project structure
 
```
docutrace/
├── docker-compose.yml          Postgres + pgvector
├── db/init.sql                 schema and HNSW index
├── samples/                    documents for testing
└── backend/src/main/java/com/laith/docutrace/
    ├── dto/                    API contracts (records, validation)
    ├── llm/                    OllamaGateway, Ollama's JSON records, config
    ├── ingest/                 ChunkingService, IngestionService
    ├── repository/             ChunkRepository (JdbcTemplate, pgvector)
    └── web/                    controllers, ApiExceptionHandler
```
 
## Design decisions
 
- **One gateway per outside service.** `OllamaGateway` is the only class that talks to Ollama, and `ChunkRepository` the only one that writes SQL. Services call plain Java methods and never see HTTP, JSON shapes, or vector formats.
- **No AI framework.** Embedding and chat calls use Spring's `RestClient` directly, so every request and response field is visible and understood.
- **Embed first, then one short transaction.** Slow embedding happens before any database work, so an Ollama failure never touches stored data. Delete and insert run in one transaction, so a failed re-upload keeps the old chunks.
- **Chunks follow natural borders.** The chunker prefers paragraph breaks, then sentence ends, then spaces, and only within the second half of each window to avoid tiny chunks. Line endings are normalized first, so Windows files chunk the same way.
- **Validation at the border, guards inside.** Requests are validated with Bean Validation, and the chunker also checks its own inputs, because services can have other callers.
- **Clear failures.** Missing configuration stops startup; Ollama failures and timeouts become a 503 with a message that says what to do.
## Known limitations
 
- Ingestion is synchronous: the request waits until every chunk is embedded. Large documents should move to a background job.
- One chunking per document: re-uploading with different settings replaces the previous chunks rather than keeping versions.
- Chunk overlaps start on a whole word, but can begin mid-sentence.
- The first request after about 5 idle minutes is slow while Ollama reloads the model.
## Roadmap
 
- [x] **Stage 1:** Infrastructure: Docker, PostgreSQL + pgvector schema, Ollama models
- [x] **Stage 2:** Spring Boot skeleton, health endpoint, API contracts with validation
- [x] **Stage 3:** Ollama gateway: embeddings and chat, error handling, timeouts
- [x] **Stage 4:** Ingestion pipeline: chunking, batch insert, transactional replace
- [ ] **Stage 5:** Retrieval: top-K cosine search, per-session conversation memory
- [ ] **Stage 6:** Orchestration: grounded prompts with citations, pipeline trace and telemetry
- [ ] **Stage 7:** Angular workbench: upload, chat, inspector, and telemetry panes
- [ ] **Stage 8:** Tests: JUnit 5 and MockMvc
- [ ] **Stage 9:** Multi-agent version with JADE *(stretch goal)*
## Author
 
Laith Al-Hanshali, Computer Science student at West University of Timișoara.
 
