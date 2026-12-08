import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  ChatRequest,
  ChatResponse,
  DocumentSummary,
  IngestRequest,
  IngestResponse,
  StoredChunk,
} from './models';
import { AlertRequest, AlertResponse, Incident } from './incident-models';

/**
 * The only class that talks to the DocuTrace backend.
 * Paths start with /api; the dev proxy forwards them to Spring on port 8080.
 */
@Injectable({ providedIn: 'root' })
export class ApiService {

  private readonly http = inject(HttpClient);

  health(): Observable<string> {
    return this.http.get('/api/health', { responseType: 'text' });
  }

  // ---------- Ingest and chat ----------

  ingest(request: IngestRequest): Observable<IngestResponse> {
    return this.http.post<IngestResponse>('/api/ingest', request);
  }

  chat(request: ChatRequest): Observable<ChatResponse> {
    return this.http.post<ChatResponse>('/api/chat', request);
  }

  // ---------- Documents ----------

  listDocuments(): Observable<DocumentSummary[]> {
    return this.http.get<DocumentSummary[]>('/api/documents');
  }

  documentChunks(name: string): Observable<StoredChunk[]> {
    return this.http.get<StoredChunk[]>(`/api/documents/${encodeURIComponent(name)}/chunks`);
  }

  deleteDocument(name: string): Observable<void> {
    return this.http.delete<void>(`/api/documents/${encodeURIComponent(name)}`);
  }

  // ---------- Incidents (on-call agents) ----------

  listIncidents(): Observable<Incident[]> {
    return this.http.get<Incident[]>('/api/incidents');
  }

  raiseAlert(request: AlertRequest): Observable<AlertResponse> {
    return this.http.post<AlertResponse>('/api/alerts', request);
  }

  /** A human action, e.g. path "INC-001/ack" or "INC-001/steps/2/approve". Returns the updated case. */
  incidentAction(path: string, by: string): Observable<Incident> {
    return this.http.post<Incident>(`/api/incidents/${path}`, { by });
  }
}
