import { Component, computed, inject } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { WorkbenchStore } from '../../core/workbench.store';

@Component({
  selector: 'app-telemetry-pane',
  imports: [DecimalPipe],
  templateUrl: './telemetry-pane.html',
  styleUrl: './telemetry-pane.css',
})
export class TelemetryPane {
  protected readonly store = inject(WorkbenchStore);

  /** The trace of the shown answer, or null before the first question. */
  protected readonly trace = computed(() => this.store.shown()?.trace ?? null);

  /** Each step with where its bar starts and how wide it is, as % of the whole run. */
  protected readonly waterfall = computed(() => {
    const t = this.trace();
    if (!t) {
      return [];
    }
    const total = Math.max(1, t.totalDurationMs, t.steps.reduce((sum, s) => sum + s.durationMs, 0));
    let start = 0;
    return [...t.steps]
      .sort((a, b) => a.order - b.order)
      .map((step) => {
        const row = { ...step, startPct: (start / total) * 100, widthPct: (step.durationMs / total) * 100 };
        start += step.durationMs;
        return row;
      });
  });

  /** The details map as a list of key/value pairs, for the template's @for. */
  protected detailsOf(details: Record<string, unknown>): { key: string; value: unknown }[] {
    return Object.entries(details).map(([key, value]) => ({ key, value }));
  }
}
