import { Injectable, computed, effect, inject, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { ApiService } from './api.service';
import { AlertRequest, Incident } from './incident-models';
import { describeError } from './errors';

const ACTOR_KEY = 'docutrace.actor';

/**
 * State of the Incidents view: the cases (refreshed by polling, because agents change them
 * in the background), which one is selected, the person acting, and the last action's result.
 */
@Injectable({ providedIn: 'root' })
export class IncidentsStore {
  private readonly api = inject(ApiService);

  private readonly _incidents = signal<Incident[]>([]);
  private readonly _selectedId = signal<string | null>(null);
  private readonly _toast = signal<{ text: string; error: boolean } | null>(null);
  private readonly _busy = signal(false);
  private toastTimer?: ReturnType<typeof setTimeout>;

  /** Who is acting: written into ackedBy, decidedBy and the log. Remembered in the browser. */
  readonly actor = signal(readActor());

  readonly incidents = this._incidents.asReadonly();
  readonly toast = this._toast.asReadonly();
  readonly busy = this._busy.asReadonly();

  /** The selected case, or the newest one if nothing is selected yet. */
  readonly selected = computed<Incident | null>(() => {
    const list = this._incidents();
    return list.find((i) => i.id === this._selectedId()) ?? list[0] ?? null;
  });

  readonly openCount = computed(() => this._incidents().filter((i) => i.status === 'OPEN').length);

  constructor() {
    effect(() => {
      try {
        localStorage.setItem(ACTOR_KEY, this.actor());
      } catch {
        // storage unavailable: the name just won't be remembered
      }
    });
  }

  refresh(): void {
    this.api.listIncidents().subscribe({
      next: (list) => this._incidents.set(list),
      error: () => { /* keep showing the last known state; the health chip reports outages */ },
    });
  }

  select(id: string): void {
    this._selectedId.set(id);
    this._toast.set(null);
  }

  raise(request: AlertRequest, onSent: () => void): void {
    this._busy.set(true);
    this.api.raiseAlert({ ...request, source: 'manual' }).subscribe({
      next: ({ incidentId }) => {
        this._busy.set(false);
        this._selectedId.set(incidentId);
        this.show(`Alert sent → ${incidentId}. The agents are working on it.`, false);
        this.refresh();
        onSent();
      },
      error: (err: HttpErrorResponse) => {
        this._busy.set(false);
        this.show(describeError(err), true);
      },
    });
  }

  // ---------- Human actions: every one goes through the Approval agent's rules ----------

  ack(id: string): void { this.act(`${id}/ack`, `${id} acknowledged.`); }
  resolve(id: string): void { this.act(`${id}/resolve`, `${id} resolved.`); }
  approve(id: string, step: number): void { this.act(`${id}/steps/${step}/approve`, `Step ${step} approved. Run it, then mark it done.`); }
  reject(id: string, step: number): void { this.act(`${id}/steps/${step}/reject`, `Step ${step} rejected.`); }
  done(id: string, step: number): void { this.act(`${id}/steps/${step}/done`, `Step ${step} done.`); }

  private act(path: string, success: string): void {
    const by = this.actor().trim();
    if (!by) {
      this.show('Enter your name in "Acting as" first.', true);
      return;
    }
    this._busy.set(true);
    this.api.incidentAction(path, by).subscribe({
      next: (updated) => {
        this._incidents.update((list) => list.map((i) => (i.id === updated.id ? updated : i)));
        this._busy.set(false);
        this.show(success, false);
      },
      error: (err: HttpErrorResponse) => {
        this._busy.set(false);
        this.show(describeError(err), true);   // a 409 shows the agent's reason, e.g. "step 2 needs approval…"
        this.refresh();
      },
    });
  }

  private show(text: string, error: boolean): void {
    this._toast.set({ text, error });
    clearTimeout(this.toastTimer);
    this.toastTimer = setTimeout(() => this._toast.set(null), 6000);
  }
}

function readActor(): string {
  try {
    return localStorage.getItem(ACTOR_KEY) ?? 'Laith';
  } catch {
    return 'Laith';
  }
}
