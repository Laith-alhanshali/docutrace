package com.laith.docutrace.oncall;

import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.UnaryOperator;

@Component
public class IncidentStore {

    private final Map<String, Incident> incidents = new ConcurrentHashMap<>();
    private final AtomicInteger counter = new AtomicInteger();   // thread-safe "next number"

    /** Opens a new case file: INC-001, INC-002, ... */
    public Incident open(Alert first) {
        String id = "INC-%03d".formatted(counter.incrementAndGet());
        Incident incident = Incident.open(id, first).addLog("AlertWatcher", "opened for " + first.service() + " / " + first.check());
        incidents.put(id, incident);
        return incident;
    }

    /** The open case file for a service, if one exists. */
    public Optional<Incident> findOpen(String service, String check) {
        return incidents.values().stream()
                .filter(i -> i.status() == Incident.Status.OPEN
                        && i.service().equalsIgnoreCase(service)
                        && i.check().equalsIgnoreCase(check))
                .findFirst();
    }

    /** Applies a change safely: only one update per incident runs at a time. */
    public Optional<Incident> update(String id, UnaryOperator<Incident> change) {
        return Optional.ofNullable(incidents.computeIfPresent(id, (key, current) -> change.apply(current)));
    }

    public Optional<Incident> get(String id) {
        return Optional.ofNullable(incidents.get(id));
    }

    /** Newest first, for the UI list. */
    public List<Incident> all() {
        return incidents.values().stream()
                .sorted(Comparator.comparing(Incident::openedAt).reversed())
                .toList();
    }
}