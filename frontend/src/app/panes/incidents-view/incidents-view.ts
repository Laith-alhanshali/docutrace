import { Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { timer } from 'rxjs';
import { IncidentsStore } from '../../core/incidents.store';
import { LayoutStore } from '../../core/layout.store';
import { Incident, PlanStep } from '../../core/incident-models';
import { splitCitations } from '../../core/citations';
import { clockTime, timeAgo } from '../../core/format';

const AGENTS = new Set(['AlertWatcher', 'Triage', 'Researcher', 'Planner', 'Approval']);

@Component({
  selector: 'app-incidents-view',
  templateUrl: './incidents-view.html',
  styleUrl: './incidents-view.css',
})
export class IncidentsView {
  protected readonly store = inject(IncidentsStore);
  protected readonly layout = inject(LayoutStore);
  protected readonly splitCitations = splitCitations;
  protected readonly clockTime = clockTime;
  protected readonly timeAgo = timeAgo;

  // Raise-alert form
  protected readonly service = signal('');
  protected readonly check = signal('');
  protected readonly symptom = signal('');
  protected readonly canRaise = computed(() =>
    !!this.service().trim() && !!this.check().trim() && !!this.symptom().trim() && !this.store.busy());

  protected readonly presets = [
    { label: 'auth down', service: 'auth', check: 'health-check', symptom: 'auth /healthz timing out on the primary host' },
    { label: 'auth redis', service: 'auth', check: 'redis-errors', symptom: 'Redis connection refused in auth logs' },
    { label: 'export job', service: 'report-generator', check: 'export-job', symptom: 'nightly export job failing' },
  ];

  constructor() {
    // Agents change cases in the background (severity, findings, plan, escalation), so poll while this view is open.
    timer(0, 2000).pipe(takeUntilDestroyed()).subscribe(() => this.store.refresh());
  }

  protected usePreset(p: { service: string; check: string; symptom: string }): void {
    this.service.set(p.service);
    this.check.set(p.check);
    this.symptom.set(p.symptom);
  }

  protected raise(): void {
    if (!this.canRaise()) {
      return;
    }
    this.store.raise(
      { service: this.service().trim(), check: this.check().trim(), symptom: this.symptom().trim() },
      () => { this.service.set(''); this.check.set(''); this.symptom.set(''); },
    );
  }

  // ---------- View helpers ----------

  protected isOpen(i: Incident): boolean {
    return i.status === 'OPEN';
  }

  protected ackText(i: Incident): string {
    if (i.ackedBy) return `acked by ${i.ackedBy}`;
    if (i.status !== 'OPEN') return 'never acked';
    return i.severity === 'SEV3' ? 'no ack deadline (SEV3)' : 'not acknowledged';
  }

  protected planSummary(i: Incident): string {
    if (i.plan.length === 0) return 'none yet';
    const done = i.plan.filter((s) => s.state === 'DONE').length;
    const waiting = i.plan.filter((s) => s.needsApproval && s.state === 'PENDING').length;
    return `${done}/${i.plan.length} done` + (waiting ? ` · ${waiting} awaiting approval` : '');
  }

  /** Planner has finished but produced nothing: the runbooks don't cover this case. */
  protected plannerGaveUp(i: Incident): boolean {
    return i.plan.length === 0 && i.log.some((l) => l.agent === 'Planner');
  }

  // The buttons mirror the backend's ActionRules, so the UI never offers a refused action.
  protected canDecide(i: Incident, s: PlanStep): boolean {
    return this.isOpen(i) && s.needsApproval && s.state === 'PENDING';
  }

  protected canFinish(i: Incident, s: PlanStep): boolean {
    return this.isOpen(i) && (s.state === 'APPROVED' || (s.state === 'PENDING' && !s.needsApproval));
  }

  protected stateText(s: PlanStep): string {
    switch (s.state) {
      case 'DONE': return `✓ done · ${s.decidedBy}`;
      case 'APPROVED': return `approved · ${s.decidedBy}`;
      case 'REJECTED': return `rejected · ${s.decidedBy}`;
      default: return 'pending';
    }
  }

  protected isAgent(who: string): boolean {
    return AGENTS.has(who);
  }
}
