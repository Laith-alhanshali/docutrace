package com.laith.docutrace.oncall;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public record Incident(String id, String service, String check, Severity severity, Status status,
                       Instant openedAt, List<Alert> alerts, List<PlanStep> plan,
                       List<LogEntry> log) {

    public enum Status { OPEN, RESOLVED }

    public Incident {
        alerts = List.copyOf(alerts);
        plan = List.copyOf(plan);
        log = List.copyOf(log);
    }

    /** A brand-new case file for the first alert. Severity starts at SEV3 until Triage decides. */
    public static Incident open(String id, Alert first) {
        return new Incident(id, first.service(), first.check(), Severity.SEV3, Status.OPEN, first.receivedAt(),
                List.of(first), List.of(), List.of());
    }

    public Incident addAlert(Alert alert) {
        return new Incident(id, service, check, severity, status, openedAt, append(alerts, alert), plan, log);
    }

    public Incident withSeverity(Severity newSeverity) {
        return new Incident(id, service, check, newSeverity, status, openedAt, alerts, plan, log);
    }

    public Incident withPlan(List<PlanStep> newPlan) {
        return new Incident(id, service, check, severity, status, openedAt, alerts, newPlan, log);
    }

    public Incident resolved() {
        return new Incident(id, service, check, severity, Status.RESOLVED, openedAt, alerts, plan, log);
    }

    public Incident addLog(String agent, String message) {
        return new Incident(id, service, check, severity, status, openedAt, alerts, plan,
                append(log, new LogEntry(Instant.now(), agent, message)));
    }

    private static <T> List<T> append(List<T> list, T item) {
        List<T> copy = new ArrayList<>(list);
        copy.add(item);
        return copy;
    }
}