package com.laith.docutrace.oncall;

import java.util.List;
import java.util.Optional;

/** Which human actions are allowed on a case. Plain logic, no agents. */
public final class ActionRules {

    private ActionRules() {}

    /** Why the action must be refused, or empty if it is allowed. */
    public static Optional<String> whyRefused(Incident incident, HumanAction action) {
        // Rule for every action: a finished case can't be changed any more
        if (incident.status() == Incident.Status.RESOLVED) {
            return Optional.of(incident.id() + " is already resolved");
        }

        return switch (action.type()) {
            case ACK -> incident.isAcked()
                    ? Optional.of("already acknowledged by " + incident.ackedBy())
                    : Optional.empty();

            case RESOLVE -> Optional.empty();

            case APPROVE, REJECT -> {
                if (action.step() == null) {
                    yield Optional.of("a step number is required");
                }
                Optional<PlanStep> found = findStep(incident, action.step());
                if (found.isEmpty()) {
                    yield Optional.of(incident.id() + " has no step " + action.step());
                }
                PlanStep step = found.get();
                if (!step.needsApproval()) {
                    yield Optional.of("step " + step.number() + " does not need approval");
                }
                if (step.state() != PlanStep.StepState.PENDING) {
                    yield Optional.of("step " + step.number() + " is already " + step.state());
                }
                yield Optional.empty();
            }

            case DONE -> {
                if (action.step() == null) {
                    yield Optional.of("a step number is required");
                }
                Optional<PlanStep> found = findStep(incident, action.step());
                if (found.isEmpty()) {
                    yield Optional.of(incident.id() + " has no step " + action.step());
                }
                PlanStep step = found.get();
                if (step.state() == PlanStep.StepState.DONE || step.state() == PlanStep.StepState.REJECTED) {
                    yield Optional.of("step " + step.number() + " is already " + step.state());
                }
                if (step.needsApproval() && step.state() != PlanStep.StepState.APPROVED) {
                    yield Optional.of("step " + step.number() + " needs approval before it can be done");
                }
                yield Optional.empty();
            }
        };
    }

    private static Optional<PlanStep> findStep(Incident incident, int number) {
        return incident.plan().stream()
                .filter(s -> s.number() == number)
                .findFirst();
    }

    /** The case after an allowed action. Only call this when whyRefused(...) is empty. */
    public static Incident apply(Incident incident, HumanAction action) {
        return switch (action.type()) {
            case ACK -> incident.acknowledged(action.by())
                    .addLog(action.by(), "acknowledged");
            case RESOLVE -> incident.resolved()
                    .addLog(action.by(), "resolved the incident");
            case APPROVE -> changeStep(incident, action, PlanStep.StepState.APPROVED, "approved");
            case REJECT -> changeStep(incident, action, PlanStep.StepState.REJECTED, "rejected");
            case DONE -> changeStep(incident, action, PlanStep.StepState.DONE, "marked done");
        };
    }

    private static Incident changeStep(Incident incident, HumanAction action,
                                       PlanStep.StepState newState, String verb) {
        List<PlanStep> newPlan = incident.plan().stream()
                .map(s -> s.number() == action.step() ? s.withState(newState, action.by()) : s)
                .toList();
        return incident.withPlan(newPlan)
                .addLog(action.by(), verb + " step " + action.step());
    }
}