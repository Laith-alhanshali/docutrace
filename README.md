# DocuTrace

**Ask questions about your runbooks and architecture docs, see how every answer was made, and let a team of agents work an incident with you.**

DocuTrace is a local RAG workbench with an on-call assistant built on top of it. Everything runs on your machine: models on [Ollama](https://ollama.com), vectors in PostgreSQL with [pgvector](https://github.com/pgvector/pgvector). No API keys, no cloud, and no data leaves your computer.

<!-- Add screenshots here:
![Workbench](docs/workbench.png)
![Incidents](docs/incidents.png) -->

## Features

**Workbench**
- **Grounded answers** with clickable `[document #chunk]` citations. Chunks below a similarity threshold are never sent to the model.
- **Inspector and telemetry** show the retrieved chunks and their similarity, per-step timings, tokens, speed, and model load time.
- **Documents browser** to read or delete stored documents, and **tunable chunking** that always cuts at paragraph, sentence, or word borders.
- **Conversation memory** for follow-up questions.

**Incidents**
- **Alerts become cases**; repeat alerts for the same service and check merge into the open case.
- **Five [JADE](https://jade.tilab.com/) agents** set severity, research the case in your documents, and draft a cited fix plan.
- **People stay in charge:** risky steps need approval, every action is checked by rules in code, and unacknowledged cases escalate.
- **A full timeline** of every agent decision and human action.

## Architecture

```mermaid
%%{init: {"flowchart": {"wrappingWidth": 360, "nodeSpacing": 40, "rankSpacing": 60}}}%%
flowchart LR
    subgraph FE["Angular · :4200"]
        WB["<b>Workbench tab</b><br/>upload · documents<br/>chat · inspector · telemetry"]
        INC["<b>Incidents tab</b><br/>cases · plan<br/>timeline · findings"]
    end

    subgraph BE["Spring Boot · :8080"]
        API1["<b>RAG controllers</b><br/>/api/ingest · /api/chat<br/>/api/documents"]
        RAG["<b>RAG services</b><br/>chunk · embed · retrieve<br/>prompt · generate"]
        API2["<b>Incident controllers</b><br/>/api/alerts · /api/incidents"]
        GW["<b>AgentGateway</b><br/>Java call ⇄ ACL message"]
        AGENTS["<b>JADE agents · :1199</b><br/>AlertWatcher · Triage<br/>Researcher · Planner · Approval"]
        STORE[("<b>IncidentStore</b><br/>in memory")]
    end

    subgraph EXT["Local services"]
        DB[("<b>PostgreSQL 16 + pgvector</b><br/>chunks + vectors · :5433")]
        OL["<b>Ollama · :11434</b><br/>nomic-embed-text<br/>qwen3:8b"]
    end

    WB --> API1 --> RAG
    INC --> API2 --> GW --> AGENTS
    AGENTS <--> STORE
    AGENTS -- "Researcher asks" --> RAG
    RAG -- "vector search" --> DB
    RAG -- "embed · generate" --> OL
    AGENTS -- "Planner drafts" --> OL

    classDef fe fill:#e8f0fe,stroke:#4a6fb5,color:#1b2a4a
    classDef be fill:#fdf0ea,stroke:#d97757,color:#4a2414
    classDef ag fill:#f3ecfb,stroke:#7a55b5,color:#2e1a4a
    classDef ext fill:#eaf6ee,stroke:#3f8f5a,color:#173d24
    class WB,INC fe
    class API1,API2,RAG,GW,STORE be
    class AGENTS ag
    class DB,OL ext
    style FE fill:transparent,stroke:#4a6fb5,stroke-dasharray:4 3
    style BE fill:transparent,stroke:#d97757,stroke-dasharray:4 3
    style EXT fill:transparent,stroke:#3f8f5a,stroke-dasharray:4 3
```

The workbench calls the RAG pipeline directly. The incident side goes through `AgentGateway`, which turns a Java call into an agent message and waits for the reply. The Researcher agent then reuses the same RAG pipeline.

## How a question is answered

Documents are split into overlapping chunks, embedded with `nomic-embed-text` (768 dimensions), and stored in PostgreSQL. Re-uploading a document replaces its chunks in one transaction. Then:

```mermaid
sequenceDiagram
    autonumber
    actor U as You
    participant UI as Workbench
    participant C as ChatService
    participant R as RetrievalService
    participant O as Ollama
    participant DB as PostgreSQL + pgvector

    U->>UI: "How do I restart the payment service?"
    UI->>C: POST /api/chat {question, sessionId, topK}
    C->>R: retrieve(question, topK)
    R->>O: embed "search_query: …" (nomic-embed-text)
    O-->>R: 768-d vector
    R->>DB: nearest chunks by cosine distance (HNSW)
    DB-->>R: top-K chunks + similarity
    Note over R: drop chunks below<br/>min-similarity 0.5
    R-->>C: sources
    Note over C: prompt = rules<br/>+ labelled sources<br/>+ last 6 messages<br/>+ question
    C->>O: generate (qwen3:8b)
    O-->>C: answer, token counts, load time, speed
    C-->>UI: answer + sources + trace
    UI-->>U: answer with clickable citations,<br/>inspector and telemetry filled in
```

## How an incident is handled

| Agent | Job |
|---|---|
| **GatewayAgent** | Bridge between Spring and JADE: sends a request as an ACL message and returns the reply. |
| **AlertWatcher** | Opens a case, or merges the alert into the open case for the same service and check. |
| **Triage** | Sets severity, then re-checks open cases on a timer. |
| **Researcher** | Asks the RAG pipeline what causes the problem and how to fix it; keeps the cited answers. |
| **Planner** | Turns the findings into numbered, cited steps and marks risky ones as needing approval. |
| **Approval** | The only agent that applies human actions: answers `INFORM` if allowed, `REFUSE` with the reason if not. Also escalates unacknowledged cases. |

```mermaid
sequenceDiagram
    actor Op as On-call engineer
    participant API as REST API
    participant AW as AlertWatcher
    participant T as Triage
    participant RS as Researcher
    participant P as Planner
    participant AP as Approval

    Op->>API: POST /api/alerts (auth, health-check, symptom)
    API->>AW: REQUEST alert
    Note over AW: same service + check<br/>already open? merge it.<br/>Otherwise open INC-001.
    AW-->>API: INFORM INC-001
    API-->>Op: 202 {incidentId: "INC-001"}

    par
        AW->>T: INFORM new case
        Note over T: auth is customer-facing → SEV2
    and
        AW->>RS: INFORM new case
        Note over RS: asks the RAG pipeline<br/>2 questions
        RS->>P: INFORM findings ready
        Note over P: qwen3:8b drafts steps<br/>RiskRules marks risky ones<br/>"needs approval"
    end

    loop every on-call minute
        Note over T: open > 10 min → SEV1<br/>(severity only goes up)
        Note over AP: no ack by deadline<br/>→ escalate once
    end

    Op->>API: POST /api/incidents/INC-001/ack
    API->>AP: REQUEST ack
    AP-->>API: INFORM ok
    Op->>API: POST …/steps/2/done (step needs approval)
    API->>AP: REQUEST done
    AP-->>API: REFUSE (approve it first)
    API-->>Op: 409 Action refused
```

**The model drafts, code decides.** All rules are small, pure classes in `oncall/`:

| Rule | What it does |
|---|---|
| `SeverityRules` | `payments` and `auth` are customer-facing. Open > 10 min → **SEV1**; customer-facing → **SEV2**; else **SEV3**. Severity only goes up. |
| `AckRules` | Acknowledge within 5 min (SEV1) or 15 min (SEV2), or the case is escalated once. SEV3 has no deadline. |
| `RiskRules` | Steps with risky actions, such as restarting or deleting something, need approval. When unsure, it asks. |
| `Citations`, `PlanParser` | Keep only citations that match a real finding; at most 8 steps. |
| `ActionRules` | Decides which human actions are allowed. |

```mermaid
stateDiagram-v2
    direction LR
    [*] --> PENDING : Planner writes the step
    PENDING --> DONE : done<br/>(safe steps only)
    PENDING --> APPROVED : approve<br/>(risky steps only)
    PENDING --> REJECTED : reject<br/>(risky steps only)
    APPROVED --> DONE : done
    REJECTED --> [*]
    DONE --> [*]
```

All actions need the case to be open; anything else returns `409` with the reason.

> One "on-call minute" is 5 seconds by default (`docutrace.oncall.minute`), so escalation is quick to demo. Set it to `60s` for real time.

## Tech stack

| Layer | Technology |
|---|---|
| Frontend | Angular (standalone components, signals) |
| Backend | Java 25, Spring Boot 4 (Web MVC, JDBC, Validation, RestClient) |
| Agents | JADE 4.6.4, running inside the Spring app |
| Database | PostgreSQL 16 + pgvector (HNSW index) |
| Models | Ollama: `nomic-embed-text`, `qwen3:8b` |
| Tests | JUnit 5, MockMvc |

No AI framework: model calls, SQL, chunking, and agent messages are written directly, so every step is inspectable.

## Getting started

You need Docker Desktop, Ollama, JDK 25, and Node.js (LTS). A GPU is recommended; `qwen3:8b` runs well on a laptop RTX 4070.

```bash
ollama pull nomic-embed-text
ollama pull qwen3:8b

docker compose up -d                 # PostgreSQL + pgvector on port 5433

# terminal 1: API on :8080 (Windows: .\mvnw.cmd spring-boot:run)
cd backend && ./mvnw spring-boot:run

# terminal 2: UI on :4200
cd frontend && npm install && npm start
```

Open **http://localhost:4200**.

**Try the workbench:** upload `samples/payment-runbook.md` and ask *"How do I restart the payment service?"* Open the inspector and telemetry to see how the answer was made. The first question after an idle period is slower while Ollama loads the model.

**Try the incidents:** open the Incidents tab, type your name in *acting as*, and raise an alert: `auth` / `health-check` / *"auth /healthz timing out on the primary host"*. Triage sets SEV2 at once; findings and a plan follow in about 30–40 seconds. Approve, mark done, and resolve. Leave a second case unacknowledged to see it escalate.

**Run the tests:** `cd backend && ./mvnw test`. The rule classes are tested directly, including edge cases like 10 vs 11 minutes; the controllers with MockMvc.

## API

| Method | Path | Description |
|---|---|---|
| `POST` | `/api/ingest` | Chunk, embed, and store a document |
| `POST` | `/api/chat` | Ask a question; returns the answer, sources, and trace |
| `GET` | `/api/documents` | List stored documents |
| `GET` | `/api/documents/{name}/chunks` | The chunks of one document |
| `DELETE` | `/api/documents/{name}` | Delete a document and its chunks |
| `POST` | `/api/alerts` | Raise an alert; returns `202` with the case ID |
| `GET` | `/api/incidents` | List all cases |
| `GET` | `/api/incidents/{id}` | One case with alerts, findings, plan, and timeline |
| `POST` | `/api/incidents/{id}/ack` | Acknowledge a case |
| `POST` | `/api/incidents/{id}/resolve` | Resolve a case |
| `POST` | `/api/incidents/{id}/steps/{n}/approve` | Approve a risky step |
| `POST` | `/api/incidents/{id}/steps/{n}/reject` | Reject a risky step |
| `POST` | `/api/incidents/{id}/steps/{n}/done` | Mark a step done |
| `GET` | `/api/health` | Checks the database connection |

Request and response examples, field rules, and error codes are in [docs/API.md](docs/API.md).

## Configuration

Set in `backend/src/main/resources/application.properties`, or override with environment variables.

| Property | Default | Purpose |
|---|---|---|
| `spring.datasource.url` | `jdbc:postgresql://localhost:5433/docutrace_db` | Database connection |
| `docutrace.ollama.base-url` | `http://localhost:11434` | Ollama server |
| `docutrace.ollama.embed-model` | `nomic-embed-text` | Embedding model (must output 768 dimensions) |
| `docutrace.ollama.chat-model` | `qwen3:8b` | Model for answers and plans |
| `docutrace.ollama.timeout` | `120s` | Maximum wait for a model response |
| `docutrace.retrieval.min-similarity` | `0.5` | Chunks less similar than this are not sent to the model |
| `docutrace.memory.max-messages` | `6` | Messages of history kept per chat session |
| `docutrace.agents.gui` | `false` | Open the JADE RMA window to watch agents live |
| `docutrace.agents.port` | `1199` | Port of the JADE main container |
| `docutrace.agents.timeout` | `5s` | How long the REST API waits for an agent reply |
| `docutrace.oncall.minute` | `5s` | Length of one on-call minute for severity and deadlines |

> The database credentials in `docker-compose.yml` and `application.properties` are for local development only.

## Project structure

```
docutrace/
├── docker-compose.yml        PostgreSQL + pgvector
├── db/init.sql               schema and HNSW index
├── samples/                  example documents
├── frontend/src/app/
│   ├── core/                 API client, signal stores, models, formatting
│   └── panes/                upload, documents, chat, inspector, telemetry, incidents
└── backend/src/main/java/com/laith/docutrace/
    ├── dto/                  API contracts (records + validation)
    ├── llm/                  OllamaGateway and model configuration
    ├── ingest/               chunking and ingestion
    ├── repository/           chunk storage and vector search
    ├── chat/                 retrieval, prompting, conversation memory
    ├── oncall/               incident model, IncidentStore, and the rule classes
    ├── agents/               JADE setup, AgentGateway, and the agents
    └── web/                  controllers and error handling
```

## Design decisions

- **One gateway per outside service.** Only `OllamaGateway` talks to Ollama, only `ChunkRepository` writes SQL, and only `AgentGateway` talks to JADE.
- **The model drafts, code decides.** Severity, deadlines, risky steps, citations, and allowed actions are all deterministic Java.
- **Fail safe.** Unsure risk means approval; severity only goes up; escalation fires once.
- **One owner for changes.** Every change to a case goes through `IncidentStore.update`, which applies it atomically to immutable records.
- **Slow work before the transaction.** Documents are embedded before any database write, so a model failure never touches stored data.

## Limitations

- Cases and chat memory live in memory and reset when the backend restarts.
- Escalation is a flag on the case; no real notifications yet.
- Model output varies, so the same alert can get different plans.
- `RiskRules` is cautious: "do not restart the database" also needs approval.
- No sign-in; the *acting as* name is typed in.

## Author

**Laith Al-Hanshali**, Computer Science student at West University of Timișoara.
