# DocuTrace

**Ask questions about your runbooks and architecture docs, and see exactly how every answer was made.**

DocuTrace is a local retrieval-augmented generation (RAG) workbench. Upload a document, ask a question, and get an answer grounded in your own text, with citations back to the exact passages it used. Unlike a plain chatbot, it shows its work: which chunks were retrieved and how similar they were, how long each step took, and how many tokens the model read and wrote.

Everything runs on your machine. Models run on [Ollama](https://ollama.com), vectors live in PostgreSQL with [pgvector](https://github.com/pgvector/pgvector), and no data ever leaves your computer. No API keys, no cloud costs.

<!-- Add a screenshot of the workbench here: ![DocuTrace workbench](docs/screenshot.png) -->

---

## Features

- **Grounded answers with citations.** Every answer cites its sources as `[document #chunk]`, and the model is instructed to say so when the documents don't cover the question.
- **Inspector pane.** See the retrieved chunks for each answer, ranked by cosine similarity, with their full text.
- **Telemetry pane.** Per-step timings (embed, search, generate), prompt and completion tokens, generation speed, and model load time, so a slow cold start is never mistaken for a bug.
- **Tunable chunking.** Adjust chunk size and overlap with sliders, re-ingest, and compare how retrieval changes.
- **Smart chunk borders.** Documents are split at paragraph breaks, sentence ends, or spaces, never in the middle of a word.
- **Conversation memory.** Follow-up questions keep the context of the last few messages in each session.
- **Swappable models.** Change the chat model in one line of configuration and compare answers side by side in the telemetry.
- **Multi-agent mode.** The same pipeline can run as cooperating [JADE](https://jade.tilab.com/) agents, with each message between agents shown in the inspector.
- **Fully local and private.** Your documents and questions never leave your machine.

## How it works

```mermaid
flowchart LR
    subgraph Ingest
        A[Document] --> B[Chunk<br/>sliding window]
        B --> C[Embed<br/>nomic-embed-text]
        C --> D[(PostgreSQL<br/>pgvector)]
    end
    subgraph Ask
        Q[Question] --> E[Embed question]
        E --> F[Top-K<br/>cosine search]
        D --> F
        F --> G[Generate answer<br/>llama3.2:3b]
        G --> H[Answer + citations<br/>+ pipeline trace]
    end
```

**Ingesting a document**
1. The text is cut into overlapping chunks with a sliding window. Each cut moves back to the nearest paragraph break, sentence end, or space.
2. Each chunk is turned into a 768-dimension vector with `nomic-embed-text`, using the task prefixes the model was trained with.
3. Chunks and vectors are stored in PostgreSQL. Re-uploading a document replaces its old chunks in a single transaction, so a failed upload never loses data.

**Asking a question**
1. The question is embedded with the same model.
2. pgvector finds the K chunks closest to it by cosine similarity, using an HNSW index.
3. The chunks, the recent conversation, and the question go to the chat model, with instructions to answer only from the given context and cite each source.
4. The answer comes back with its sources and a full trace of the pipeline.

## Tech stack

| Layer | Technology |
|---|---|
| Frontend | Angular |
| Backend | Java 25, Spring Boot 4 (Web MVC, JDBC, Validation, RestClient) |
| Database | PostgreSQL 16 + pgvector, HNSW index |
| Models | Ollama: `nomic-embed-text` for embeddings, `llama3.2:3b` for answers |
| Agents | JADE (optional multi-agent mode) |
| Infrastructure | Docker Compose |
| Tests | JUnit 5, MockMvc |

The backend uses no AI framework: the model calls, SQL, and chunking are written directly, so every step of the RAG pipeline is explicit and inspectable.

## Getting started

### Prerequisites

- [Docker Desktop](https://www.docker.com/products/docker-desktop/)
- [Ollama](https://ollama.com/download)
- JDK 21 or newer
- [Node.js](https://nodejs.org/) (LTS)
- A GPU is optional but recommended. On a laptop RTX 4070, `llama3.2:3b` generates around 90 tokens per second.

### 1. Pull the models

```bash
ollama pull nomic-embed-text
ollama pull llama3.2:3b
```

### 2. Start the database

```bash
docker compose up -d
```

PostgreSQL with pgvector starts on port **5433**, and the schema is created on first start.

### 3. Start the backend

```bash
cd backend
./mvnw spring-boot:run          # Windows: .\mvnw.cmd spring-boot:run
```

The API runs on `http://localhost:8080`.

### 4. Start the frontend

```bash
cd frontend
npm install
npm start
```

Open **http://localhost:4200**.

### 5. Try it

1. Upload `samples/payment-runbook.md` in the upload pane.
2. Ask: *"How do I restart the payment service?"*
3. Open the inspector to see which chunks were used, and the telemetry pane to see where the time went.

> The first question after a few idle minutes takes longer while Ollama loads the model into memory. The telemetry pane shows this as model load time.

## API

| Method | Path | Description |
|---|---|---|
| `POST` | `/api/ingest` | Chunk, embed, and store a document |
| `POST` | `/api/chat` | Ask a question; returns the answer, sources, and trace |
| `GET` | `/api/health` | Checks the database connection |

### Ingest a document

```http
POST /api/ingest
Content-Type: application/json

{
  "sourceDoc": "payment-runbook.md",
  "content": "# Payment Service Runbook ...",
  "chunkSize": 600,
  "chunkOverlap": 100
}
```

| Field | Rules |
|---|---|
| `sourceDoc` | required, at most 255 characters |
| `content` | required, at most 1,000,000 characters |
| `chunkSize` | 100 to 4000 |
| `chunkOverlap` | 0 to 1000, and smaller than `chunkSize` |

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

### Ask a question

```http
POST /api/chat
Content-Type: application/json

{
  "question": "How do I restart the payment service?",
  "sessionId": "3f2a9c1e-5b7d-4e8a-9c21-7d4e5f6a8b90",
  "topK": 5
}
```

| Field | Rules |
|---|---|
| `question` | required, at most 2000 characters |
| `sessionId` | required; a UUID created by the client for each conversation |
| `topK` | 1 to 10 |

```json
{
  "sessionId": "3f2a9c1e-5b7d-4e8a-9c21-7d4e5f6a8b90",
  "answer": "SSH into the affected host and run sudo systemctl restart payment-svc, then confirm it is healthy after two minutes [payment-runbook.md #1].",
  "sources": [
    {
      "id": 42,
      "sourceDoc": "payment-runbook.md",
      "chunkIndex": 1,
      "content": "Restart the payment service only when health checks fail...",
      "similarity": 0.82
    }
  ],
  "trace": {
    "traceId": "a81c4f02",
    "model": "llama3.2:3b",
    "totalDurationMs": 640,
    "promptTokens": 512,
    "completionTokens": 41,
    "steps": [
      { "order": 1, "actor": "OllamaGateway", "action": "embed-query", "durationMs": 28, "status": "SUCCESS", "details": {} },
      { "order": 2, "actor": "ChunkRepository", "action": "vector-search", "durationMs": 6, "status": "SUCCESS", "details": { "topK": 5 } },
      { "order": 3, "actor": "OllamaGateway", "action": "generate", "durationMs": 590, "status": "SUCCESS", "details": { "tokensPerSecond": 89.4 } }
    ]
  }
}
```

### Errors

Errors use the standard [Problem Details](https://www.rfc-editor.org/rfc/rfc9457) format.

| Status | When | Example `detail` |
|---|---|---|
| 400 | Invalid request; `errors` lists each invalid field | `"chunkSize": "must be greater than or equal to 100"` |
| 503 | Ollama is down, a model is missing, or a request timed out | `Model 'llama9:99b' is not available in Ollama. Run: ollama pull llama9:99b` |

## Configuration

Set in `backend/src/main/resources/application.properties`, or override with environment variables.

| Property | Default | Purpose |
|---|---|---|
| `spring.datasource.url` | `jdbc:postgresql://localhost:5433/docutrace_db` | Database connection |
| `docutrace.ollama.base-url` | `http://localhost:11434` | Ollama server |
| `docutrace.ollama.embed-model` | `nomic-embed-text` | Embedding model (must output 768 dimensions) |
| `docutrace.ollama.chat-model` | `llama3.2:3b` | Model used for answers |
| `docutrace.ollama.timeout` | `120s` | Maximum wait for a model response |

Settings are validated at startup: the app refuses to start if a required one is missing, instead of failing on the first request.

**Trying another chat model:**

```bash
ollama pull qwen3:8b
```

Set `docutrace.ollama.chat-model=qwen3:8b`, restart, and ask the same questions. The telemetry pane shows the speed and token differences.

> The database credentials in `docker-compose.yml` and `application.properties` are for local development only.

## Project structure

```
docutrace/
├── docker-compose.yml        PostgreSQL + pgvector
├── db/init.sql               schema and HNSW index
├── samples/                  example documents
├── frontend/                 Angular workbench
└── backend/src/main/java/com/laith/docutrace/
    ├── dto/                  API contracts (records + validation)
    ├── llm/                  OllamaGateway and model configuration
    ├── ingest/               chunking and ingestion
    ├── repository/           chunk storage and vector search
    ├── chat/                 retrieval, prompting, conversation memory
    ├── agents/               JADE multi-agent mode
    └── web/                  controllers and error handling
```

## Design decisions

- **One gateway per outside service.** Only `OllamaGateway` talks to Ollama, and only `ChunkRepository` writes SQL. The rest of the app calls plain Java methods and never deals with HTTP, JSON formats, or vector encodings, so switching models or providers touches one class.
- **Slow work first, then one short transaction.** Documents are chunked and embedded before any database work, so a model failure never touches stored data. The delete and insert of a re-upload run in one transaction, so a failed upload keeps the previous version.
- **Chunks follow natural borders.** The chunker prefers paragraph breaks, then sentence ends, then spaces, and only cuts in the second half of each window to avoid tiny, meaningless chunks. Line endings are normalized first, so documents from any OS chunk the same way.
- **Task prefixes for embeddings.** Documents and questions are embedded as `search_document:` and `search_query:`, matching how `nomic-embed-text` was trained, which improves retrieval.
- **A generic pipeline trace.** Each step is recorded as an actor, action, duration, status, and free-form details. The same format describes a Java service call and a JADE agent message, so the inspector works for both modes unchanged.
- **Clear failures.** Invalid requests return a 400 naming each bad field; an unavailable model returns a 503 that says what to do; missing configuration stops startup.

## Running the tests

```bash
cd backend
./mvnw test
```

The chat pipeline is tested with a fake gateway, so tests run without Ollama. Since model answers vary between runs, tests check the shape of a response (non-empty answer, citations present, token counts recorded) rather than exact wording.

## Limitations

- Ingestion runs synchronously: very large documents keep the upload request open until every chunk is embedded.
- Each document keeps one chunking at a time; re-uploading with new settings replaces the previous chunks.
- Conversation memory is kept in memory and resets when the backend restarts.
- `llama3.2:3b` is small and fast but sometimes skips citations; larger models follow the instructions more reliably.

## Author

**Laith Al-Hanshali**, Computer Science student at West University of Timișoara.
