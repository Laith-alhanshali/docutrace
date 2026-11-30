import { Component, effect, inject, signal } from '@angular/core';
import { timer, switchMap, map, catchError, of } from 'rxjs';
import { ApiService } from './core/api.service';
import { WorkbenchStore } from './core/workbench.store';
import { UploadPane } from './panes/upload-pane/upload-pane';
import { ChatPane } from './panes/chat-pane/chat-pane';
import { InspectorPane } from './panes/inspector-pane/inspector-pane';
import { TelemetryPane } from './panes/telemetry-pane/telemetry-pane';
import { DocumentList } from './panes/document-list/document-list';

const UPLOAD_OPEN_KEY = 'docutrace.uploadOpen';

@Component({
  selector: 'app-root',
  imports: [UploadPane, DocumentList, ChatPane, InspectorPane, TelemetryPane],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  private readonly api = inject(ApiService);
  protected readonly store = inject(WorkbenchStore);
  protected readonly backendUp = signal<boolean | null>(null);
  protected readonly uploadOpen = signal(readUploadOpen());

  constructor() {
    timer(0, 10_000).pipe(
      switchMap(() => this.api.health().pipe(
        map(() => true),
        catchError(() => of(false)),
      )),
    ).subscribe((up) => this.backendUp.set(up));

    // Remember the panel state between visits
    effect(() => {
      try {
        localStorage.setItem(UPLOAD_OPEN_KEY, String(this.uploadOpen()));
      } catch {
        // storage unavailable (e.g. private mode): the panel just won't be remembered
      }
    });
  }

  protected toggleUpload(): void {
    this.uploadOpen.update((open) => !open);
  }
}

function readUploadOpen(): boolean {
  try {
    return localStorage.getItem(UPLOAD_OPEN_KEY) !== 'false';   // open by default
  } catch {
    return true;
  }
}