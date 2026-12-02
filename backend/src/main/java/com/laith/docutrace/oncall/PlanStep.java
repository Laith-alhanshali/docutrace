package com.laith.docutrace.oncall;

import java.util.List;

public record PlanStep(int number, String text, List<String> citations,
                       boolean needsApproval, StepState state, String decidedBy) {

    public enum StepState { PENDING, APPROVED, REJECTED, DONE }

    public PlanStep {
        citations = List.copyOf(citations);
    }

    public PlanStep withState(StepState newState, String by) {
        return new PlanStep(number, text, citations, needsApproval, newState, by);
    }
}