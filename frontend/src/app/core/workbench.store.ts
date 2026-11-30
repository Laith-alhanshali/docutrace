import { Injectable, computed, inject, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { ApiService } from './api.service';
import { ChatResponse, DocumentSummary, StoredChunk } from './models';
import { describeError } from './errors';

/** One line in the conversation shown in the chat pane. */
export interface ChatEntry {
  role: 'user' | 'assistant' | 'error';
  text: string;
  response?: ChatResponse;   // assistant entries keep their sources and trace
}

/**
 * Shared state of the workbench: the conversation, the latest answer,
 * the stored documents and what the inspector is showing.
 * Components read the public signals and change state only through the methods.
 */
@Injectable({ providedIn: 'root' })
export class WorkbenchStore {
  private readonly api = inject(ApiService);

  // ---------- Conversation ----------
  private readonly _sessionId = signal(crypto.randomUUID());
  private readonly _entries = signal<ChatEntry[]>([]);
  private readonly _latest = signal<ChatResponse | null>(null);
  private readonly _sending = signal(false);
  private readonly _model = signal<string | null>(null);      // last model that actually answered

  // ---------- Inspector ----------
  private readonly _selected = signal<string | null>(null);   // label like "payment-runbook.md #1"
  private readonly _browsing = signal<{ name: string; chunks: StoredChunk[] } | null>(null);
  private readonly _focused = signal<ChatResponse | null>(null);  // an older answer being inspected
  private readonly _hovered = signal<string | null>(null);        // citation/source under the mouse
  private readonly _hoveredStep = signal<string | null>(null);    // trace step under the mouse

  // ---------- Documents ----------
  private readonly _documents = signal<DocumentSummary[]>([]);

  // Read-only views for components
  readonly sessionId = this._sessionId.asReadonly();
  readonly entries = this._entries.asReadonly();
  readonly latest = this._latest.asReadonly();
  readonly sending = this._sending.asReadonly();
  readonly model = this._model.asReadonly();
  readonly selected = this._selected.asReadonly();
  readonly browsing = this._browsing.asReadonly();
  readonly documents = this._documents.asReadonly();
  readonly hovered = this._hovered.asReadonly();
  readonly hoveredStep = this._hoveredStep.asReadonly();

  /** The answer the inspector and telemetry show: a focused older one, else the latest. */
  readonly shown = computed(() => this._focused() ?? this._latest());
  readonly showingLatest = computed(() => this._focused() === null);

  /** Documents cited by the shown answer, to mark them in the list. */
  readonly citedDocs = computed(() => new Set(this.shown()?.sources.map((s) => s.sourceDoc) ?? []));

  constructor() {
    this.refreshDocuments();
  }

  // ---------- Conversation ----------

  ask(question: string, topK: number): void {
    this.add({ role: 'user', text: question });
    this._sending.set(true);

    this.api.chat({ question, sessionId: this._sessionId(), topK }).subscribe({
      next: (response) => {
        this.add({ role: 'assistant', text: response.answer, response });
        this._latest.set(response);
        this._focused.set(null);     // jump back to the newest answer
        this._selected.set(null);    // old selection pointed at the previous answer's chunks
        this._browsing.set(null);    // show this answer's sources, not a browsed document
        if (response.trace.model !== 'none') {
          this._model.set(response.trace.model);   // "none" means no model was called
        }
        this._sending.set(false);
      },
      error: (err: HttpErrorResponse) => {
        this.add({ role: 'error', text: describeError(err) });
        this._sending.set(false);
      },
    });
  }

  newChat(): void {
    this._sessionId.set(crypto.randomUUID());
    this._entries.set([]);
    this._latest.set(null);
    this._focused.set(null);
    this._selected.set(null);
    // _model is kept: it describes the backend, not the conversation
    // _browsing is kept: browsing a document doesn't belong to a conversation
  }

  // ---------- Inspector ----------

  select(label: string): void {
    this._selected.set(label);
  }

  /** Show an answer's sources and trace; optionally select one of its citations. */
  focus(response: ChatResponse, label: string | null = null): void {
    this._focused.set(response === this._latest() ? null : response);
    this._selected.set(label);
    this._browsing.set(null);
  }

  backToLatest(): void {
    this._focused.set(null);
    this._selected.set(null);
  }

  hover(label: string | null): void {
    this._hovered.set(label);
  }

  hoverStep(action: string | null): void {
    this._hoveredStep.set(action);
  }

  browse(name: string): void {
    this.api.documentChunks(name).subscribe({
      next: (chunks) => {
        this._browsing.set({ name, chunks });
        this._selected.set(null);
      },
      error: (err: HttpErrorResponse) => this.add({ role: 'error', text: describeError(err) }),
    });
  }

  closeBrowsing(): void {
    this._browsing.set(null);
  }

  // ---------- Documents ----------

  refreshDocuments(): void {
    this.api.listDocuments().subscribe({
      next: (docs) => this._documents.set(docs),
      error: () => this._documents.set([]),
    });
  }

  deleteDocument(name: string): void {
    this.api.deleteDocument(name).subscribe({
      next: () => {
        if (this._browsing()?.name === name) {
          this._browsing.set(null);   // don't keep showing a document that no longer exists
        }
        this.refreshDocuments();
      },
      error: (err: HttpErrorResponse) => this.add({ role: 'error', text: describeError(err) }),
    });
  }

  // ---------- Helpers ----------

  private add(entry: ChatEntry): void {
    this._entries.update((list) => [...list, entry]);
  }
}