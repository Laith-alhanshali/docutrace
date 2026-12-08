package com.laith.docutrace.agents;

import com.laith.docutrace.llm.GenerationResult;
import com.laith.docutrace.llm.OllamaException;
import com.laith.docutrace.llm.OllamaGateway;
import com.laith.docutrace.oncall.*;
import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class Planner extends Agent {
    private IncidentStore incidentStore;
    private OllamaGateway ollamaGateway;

    @Override
    protected void setup() {
        Object[] args = getArguments();
        if ( args == null || args.length < 2){
            System.err.println("Planner needs [IncidentStore, OllamaGateway] as arguments; shutting down.");
            doDelete();
            return;
        }
        incidentStore = (IncidentStore) args[0];
        ollamaGateway = (OllamaGateway) args[1];

        addBehaviour(new PlanNewResearch());
    }

    private class PlanNewResearch extends CyclicBehaviour {
        MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.INFORM);

        @Override
        public void action() {
            ACLMessage msg = receive(mt);
            if (msg == null) {
                block();
                return;
            }

            incidentStore.get(msg.getContent()).ifPresent(incident -> plan(incident));
        }
    }

    private static final String SYSTEM_PROMPT = """
        You turn incident research into a short checklist for an on-call engineer.
        Use only the findings given. Do not add steps the findings do not support.
        Write 3 to 6 steps, most important first.
        Put each step on its own line, numbered "1.", "2.", ...
        Each step is one short sentence and ends with the citation of the finding it comes from, copied exactly, e.g. [auth-service-runbook.md #1].
        Include exact commands when the findings give them.
        Output only the numbered steps.
        """;

    private void plan(Incident incident) {
        List<Finding> usable = incident.findings().stream()
                .filter(f -> !f.citations().isEmpty())
                .toList();
        if (usable.isEmpty()) {
            incidentStore.update(incident.id(), i -> i.addLog("Planner", "no sourced findings: nothing to plan"));
            return;
        }

        Set<String> knownSources = usable.stream()
                .flatMap(f -> f.citations().stream())
                .collect(Collectors.toSet());

        StringBuilder prompt = new StringBuilder()
                .append("Incident: ").append(incident.service()).append(" / ").append(incident.check())
                .append(" (").append(incident.severity()).append(")\n")
                .append("Alert: ").append(incident.alerts().get(0).symptom()).append("\n\nFindings:\n");
        for (Finding f : usable) {
            prompt.append("Q: ").append(f.question()).append("\nA: ").append(f.answer()).append("\n\n");
        }

        try {
            GenerationResult result = ollamaGateway.generate(SYSTEM_PROMPT, List.of(), prompt.toString());
            List<PlanStep> steps = PlanParser.parse(result.answer(), knownSources);
            long risky = steps.stream().filter(PlanStep::needsApproval).count();
            long unsourced = steps.stream().filter(s -> s.citations().isEmpty()).count();
            incidentStore.update(incident.id(), i -> i.withPlan(steps).addLog("Planner",
                    "plan ready: " + steps.size() + " steps, " + risky + " need approval"
                            + (unsourced > 0 ? ", " + unsourced + " unsourced" : "")));
        } catch (OllamaException e) {
            incidentStore.update(incident.id(), i -> i.addLog("Planner", "planning failed: " + e.getMessage()));
        }
    }
}
