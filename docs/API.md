# DocuTrace API

All endpoints are under `http://localhost:8080/api`. Requests and responses are JSON.

## Endpoints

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

## Ingest a document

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

## Ask a question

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
  "answer": "SSH into the affected host and run: sudo systemctl restart payment-svc. Wait two minutes, then confirm the service is healthy [payment-runbook.md #2].",
  "sources": [
    {
      "id": 28,
      "sourceDoc": "payment-runbook.md",
      "chunkIndex": 1,
      "content": "## Restarting the service\n\nRestart the payment service only when health checks fail...",
      "similarity": 0.77
    }
  ],
  "trace": {
    "traceId": "3b33b6c9-b645-45be-9c22-9f56bdf47dfa",
    "model": "qwen3:8b",
    "totalDurationMs": 3422,
    "promptTokens": 478,
    "completionTokens": 50,
    "steps": [
      { "order": 1, "actor": "RetrievalService", "action": "retrieve", "durationMs": 1346, "status": "SUCCESS", "details": { "topK": 5, "found": 5 } },
      { "order": 2, "actor": "OllamaGateway", "action": "generate", "durationMs": 2074, "status": "SUCCESS", "details": { "model": "qwen3:8b", "loadDurationMs": 12, "tokensPerSecond": 41.3, "truncated": false } }
    ]
  }
}
```

Citation labels count chunks from 1, while `chunkIndex` counts from 0, so `[payment-runbook.md #2]` points to the chunk with `chunkIndex` 1.

## Raise an alert

```http
POST /api/alerts
Content-Type: application/json

{
  "service": "auth",
  "check": "health-check",
  "symptom": "auth /healthz timing out on the primary host",
  "source": "manual"
}
```

| Field | Rules |
|---|---|
| `service` | required, at most 100 characters |
| `check` | required, at most 100 characters |
| `symptom` | required, at most 500 characters |
| `source` | optional, at most 100 characters |

```json
{ "incidentId": "INC-001" }
```

The response is `202 Accepted`: the case exists, and the agents keep working on it in the background. Poll `GET /api/incidents/INC-001` to watch it fill in.

## Act on a case

Every action takes the name of the person doing it:

```http
POST /api/incidents/INC-001/steps/2/approve
Content-Type: application/json

{ "by": "Laith" }
```

On success it returns the updated case. A case looks like this (shortened):

```json
{
  "id": "INC-001",
  "service": "auth",
  "check": "health-check",
  "severity": "SEV2",
  "status": "OPEN",
  "ackedBy": "Laith",
  "escalated": false,
  "alerts":   [ { "service": "auth", "check": "health-check", "symptom": "...", "source": "manual", "receivedAt": "..." } ],
  "findings": [ { "question": "...", "answer": "... [architecture-overview.md #1]", "citations": ["architecture-overview.md #1"] } ],
  "plan": [
    { "number": 1, "text": "Check whether the auth service is reachable.", "citations": ["..."], "needsApproval": false, "state": "DONE", "decidedBy": "Laith" },
    { "number": 2, "text": "Restart the auth service on the primary host.", "citations": ["..."], "needsApproval": true, "state": "APPROVED", "decidedBy": "Laith" }
  ],
  "log": [
    { "at": "...", "agent": "AlertWatcher", "message": "opened for auth / health-check" },
    { "at": "...", "agent": "Triage", "message": "SEV3 -> SEV2 (open 0 min)" },
    { "at": "...", "agent": "Researcher", "message": "2 findings" },
    { "at": "...", "agent": "Planner", "message": "plan ready: 2 steps, 1 need approval" }
  ]
}
```

## Errors

Errors use the standard [Problem Details](https://www.rfc-editor.org/rfc/rfc9457) format.

| Status | When | Example |
|---|---|---|
| 400 | Invalid request; `errors` lists each invalid field | `"chunkSize": "must be greater than or equal to 100"` |
| 404 | The case does not exist | `INC-999` |
| 409 | The action breaks a rule; `detail` says which | marking a risky step done before it is approved |
| 503 | Ollama is down, a model is missing, a request timed out, or the agents did not answer in time | `Model 'llama9:99b' is not available in Ollama. Run: ollama pull llama9:99b` |

