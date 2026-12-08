// Shapes of the on-call JSON from the backend. Field names match the Java records exactly.

export type Severity = 'SEV1' | 'SEV2' | 'SEV3';
export type IncidentStatus = 'OPEN' | 'RESOLVED';
export type StepState = 'PENDING' | 'APPROVED' | 'REJECTED' | 'DONE';

export interface Alert {
  service: string;
  check: string;
  symptom: string;
  source: string;
  receivedAt: string;          // ISO instant
}

export interface Finding {
  question: string;
  answer: string;
  citations: string[];
}

export interface PlanStep {
  number: number;
  text: string;
  citations: string[];
  needsApproval: boolean;
  state: StepState;
  decidedBy: string | null;
}

export interface LogEntry {
  at: string;                  // ISO instant
  agent: string;               // an agent's name, or the person who acted
  message: string;
}

export interface Incident {
  id: string;
  service: string;
  check: string;
  severity: Severity;
  status: IncidentStatus;
  ackedBy: string | null;
  escalated: boolean;
  openedAt: string;
  alerts: Alert[];
  findings: Finding[];
  plan: PlanStep[];
  log: LogEntry[];
}

export interface AlertRequest {
  service: string;
  check: string;
  symptom: string;
  source?: string;
}

export interface AlertResponse {
  incidentId: string;
}
