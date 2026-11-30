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
}