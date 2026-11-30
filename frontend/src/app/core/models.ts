// Shapes of the JSON exchanged with the Spring Boot backend.
// Field names must match the Java DTOs exactly.

// ---------- Ingest ----------

export interface IngestRequest {
  sourceDoc: string;
  content: string;
  chunkSize: number;
  chunkOverlap: number;
}

export interface IngestResponse {
  sourceDoc: string;
  chunksStored: number;
  chunksReplaced: number;
  chunkSize: number;
  chunkOverlap: number;
  durationMs: number;
}

// ---------- Chat ----------

export interface ChatRequest {
  question: string;
  sessionId: string;
  topK: number;
}

export interface ChatResponse {
  sessionId: string;
  answer: string;
  sources: RetrievedChunk[];
  trace: PipelineTrace;
}

// One search result, shown in the inspector
export interface RetrievedChunk {
  id: number;
  sourceDoc: string;
  chunkIndex: number;
  content: string;
  similarity: number;
}

// ---------- Trace ----------

export type StepStatus = 'SUCCESS' | 'FAILED';

// One step of the pipeline, e.g. retrieve or generate
export interface ExecutionStep {
  order: number;
  actor: string;
  action: string;
  durationMs: number;
  status: StepStatus;
  details: Record<string, unknown>;
}

// How one answer was produced, shown in the telemetry pane
export interface PipelineTrace {
  traceId: string;
  model: string;
  totalDurationMs: number;
  promptTokens: number;
  completionTokens: number;
  steps: ExecutionStep[];
}

// ---------- Errors ----------

// Spring's ProblemDetail; errors is only present for validation failures (400)
export interface ApiProblem {
  title: string;
  status: number;
  detail: string;
  errors?: Record<string, string>;
}

// ---------- Documents ----------

export interface DocumentSummary {
  sourceDoc: string;
  chunkCount: number;
  totalChars: number;
  ingestedAt: string;   // ISO date-time text, e.g. "2026-11-30T20:50:36.874682Z"
}

export interface StoredChunk {
  id: number;
  sourceDoc: string;
  chunkIndex: number;
  content: string;
}