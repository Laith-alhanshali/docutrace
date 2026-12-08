package com.laith.docutrace.oncall;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public record Incident(String id, String service, String check, Severity severity, Status status,
                       String ackedBy, boolean escalated,                                   // ← new
                       Instant openedAt, List<Alert> alerts, List<Finding> findings,
                       List<PlanStep> plan, List<LogEntry> log) {

    public enum Status { OPEN, RESOLVED }

    public Incident {
        alerts = List.copyOf(alerts);
        findings = List.copyOf(findings);
        plan = List.copyOf(plan);
        log = List.copyOf(log);
    }

    public static Incident open(String id, Alert first) {
        return new Incident(id, first.service(), first.check(), Severity.SEV3, Status.OPEN,
                null, false,                                                                 // ← nobody acked, not escalated
                first.receivedAt(), List.of(first), List.of(), List.of(), List.of());
    }

    public boolean isAcked() {                                                               // ← new
        return ackedBy != null;
    }

    public Incident addAlert(Alert alert) {
        return new Incident(id, service, check, severity, status, ackedBy, escalated,
                openedAt, append(alerts, alert), findings, plan, log);
    }

    public Incident addFinding(Finding finding) {
        return new Incident(id, service, check, severity, status, ackedBy, escalated,
                openedAt, alerts, append(findings, finding), plan, log);
    }

    public Incident withSeverity(Severity newSeverity) {
        return new Incident(id, service, check, newSeverity, status, ackedBy, escalated,
                openedAt, alerts, findings, plan, log);
    }

    public Incident withPlan(List<PlanStep> newPlan) {
        return new Incident(id, service, check, severity, status, ackedBy, escalated,
                openedAt, alerts, findings, newPlan, log);
    }

    public Incident acknowledged(String by) {                                                // ← new
        return new Incident(id, service, check, severity, status, by, escalated,
                openedAt, alerts, findings, plan, log);
    }

    public Incident markEscalated() {                                                        // ← new (not "escalated()": that's the field's accessor)
        return new Incident(id, service, check, severity, status, ackedBy, true,
                openedAt, alerts, findings, plan, log);
    }

    public Incident resolved() {
        return new Incident(id, service, check, severity, Status.RESOLVED, ackedBy, escalated,
                openedAt, alerts, findings, plan, log);
    }

    public Incident addLog(String agent, String message) {
        return new Incident(id, service, check, severity, status, ackedBy, escalated,
                openedAt, alerts, findings, plan, append(log, new LogEntry(Instant.now(), agent, message)));
    }

    private static <T> List<T> append(List<T> list, T item) {
        List<T> copy = new ArrayList<>(list);
        copy.add(item);
        return copy;
    }
}