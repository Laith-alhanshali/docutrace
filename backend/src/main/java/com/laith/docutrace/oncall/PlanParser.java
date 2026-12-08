package com.laith.docutrace.oncall;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Turns the model's numbered plan into PlanSteps, enforcing our rules on top of what the model wrote. */
public final class PlanParser {

    private static final Pattern NUMBERED = Pattern.compile("^\\s*\\d+[.)]\\s+(.+)$");
    private static final int MAX_STEPS = 8;

    private PlanParser() {}

    public static List<PlanStep> parse(String modelText, Set<String> knownSources) {
        List<PlanStep> steps = new ArrayList<>();
        for (String line : modelText.split("\\R")) {
            Matcher numbered = NUMBERED.matcher(line);
            if (!numbered.matches()) {
                continue;                                   // intro text, blank line: not a step
            }
            String raw = numbered.group(1);
            List<String> citations = Citations.extract(raw).stream()
                    .filter(knownSources::contains)         // only sources the findings really used
                    .toList();
            String text = Citations.strip(raw);
            if (text.isBlank()) {
                continue;
            }
            steps.add(new PlanStep(steps.size() + 1, text, citations,
                    RiskRules.needsApproval(text), PlanStep.StepState.PENDING, null));
            if (steps.size() == MAX_STEPS) {
                break;
            }
        }
        return steps;
    }
}