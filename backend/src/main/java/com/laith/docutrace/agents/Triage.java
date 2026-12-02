package com.laith.docutrace.agents;

import com.laith.docutrace.oncall.*;
import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.core.behaviours.TickerBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;

public class Triage extends Agent {

    private IncidentStore store;
    private OnCallClock clock;

    @Override
    protected void setup(){
        Object[] args = getArguments();

        if (args == null || args.length < 2) {
            System.err.println("Triage needs [IncidentStore, OnCallClock] as arguments; shutting down.");
            doDelete();
            return;
        }

        store = (IncidentStore) args[0];
        clock = (OnCallClock) args[1];

        addBehaviour(new ReassessAll(this, clock.minute().toMillis()));
        addBehaviour(new NewCases());
    }

    private void reassess(String incidentId) {
        store.update(incidentId, incident -> {
            long minutes = clock.minutesSince(incident.openedAt());
            Severity target = SeverityRules.assess(incident.service(), minutes);

            if (target.ordinal() >= incident.severity().ordinal()) {
                return incident;                                    // same or milder: leave it
            }
            return incident.withSeverity(target)
                    .addLog("Triage", incident.severity() + " → " + target + " (open " + minutes + " min)");
        });
    }

    private class ReassessAll extends TickerBehaviour {
        ReassessAll(Agent agent, long periodMs) {
            super(agent, periodMs);
        }

        @Override
        protected void onTick() {
            for (Incident incident : store.all()){
                if (incident.status() == Incident.Status.OPEN) {
                    reassess(incident.id());
                }
            }
        }
    }

    private class NewCases extends CyclicBehaviour {
        private MessageTemplate mt =
                MessageTemplate.MatchPerformative(ACLMessage.INFORM);

        @Override
        public void action() {
            ACLMessage msg = receive(mt);
            if (msg == null){
                block();
                return;
            }

            reassess(msg.getContent());
        }
    }
}
