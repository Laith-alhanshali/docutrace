import { Component, effect, inject, signal } from '@angular/core';
import { timer, switchMap, map, catchError, of } from 'rxjs';
import { ApiService } from './core/api.service';
import { WorkbenchStore } from './core/workbench.store';
import { UploadPane } from './panes/upload-pane/upload-pane';
import { ChatPane } from './panes/chat-pane/chat-pane';
import { InspectorPane } from './panes/inspector-pane/inspector-pane';
import { TelemetryPane } from './panes/telemetry-pane/telemetry-pane';
import { DocumentList } from './panes/document-list/document-list';
import { IncidentsView } from './panes/incidents-view/incidents-view';
import { IncidentsStore } from './core/incidents.store';
import { LayoutStore } from './core/layout.store';

const VIEW_KEY = 'docutrace.view';

type View = 'workbench' | 'incidents';

@Component({
  selector: 'app-root',
  imports: [UploadPane, DocumentList, ChatPane, InspectorPane, TelemetryPane, IncidentsView],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  private readonly api = inject(ApiService);
  protected readonly store = inject(WorkbenchStore);
  protected readonly backendUp = signal<boolean | null>(null);
  protected readonly layout = inject(LayoutStore);
  protected readonly incidents = inject(IncidentsStore);
  protected readonly view = signal<View>(readView());

  constructor() {
    timer(0, 10_000).pipe(
      switchMap(() => this.api.health().pipe(
        map(() => true),
        catchError(() => of(false)),
      )),
    ).subscribe((up) => this.backendUp.set(up));


    // Remember which screen was open
    effect(() => {
      try {
        localStorage.setItem(VIEW_KEY, this.view());
      } catch {
        // not remembered, that's all
      }
    });
  }

}


function readView(): View {
  try {
    return localStorage.getItem(VIEW_KEY) === 'incidents' ? 'incidents' : 'workbench';
  } catch {
    return 'workbench';
  }
}
