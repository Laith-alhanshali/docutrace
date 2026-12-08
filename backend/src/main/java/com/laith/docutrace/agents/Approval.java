package com.laith.docutrace.agents;

import com.laith.docutrace.oncall.*;
import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.core.behaviours.TickerBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.util.Optional;
import java.util.OptionalLong;
import java.util.concurrent.atomic.AtomicReference;

public class Approval extends Agent {
    private IncidentStore store;
    private OnCallClock clock;
    private JsonMapper json;

    @Override
    protected void setup() {
        Object[] args = getArguments();

        if (args == null || args.length < 3) {
            System.err.println("Approval needs [IncidentStore, OnCallClock, JsonMapper] as arguments; shutting down.");
            doDelete();
            return;
        }

        store = (IncidentStore) args[0];
        clock = (OnCallClock) args[1];
        json = (JsonMapper) args[2];

        addBehaviour(new Watchdog(this, clock.minute().toMillis()));
        addBehaviour(new HandleActions());
    }

    private void checkDeadline(String incidentId) {
        store.update(incidentId, incident -> {
            if (incident.status() != Incident.Status.OPEN || incident.isAcked() || incident.escalated()) {
                return incident;                                       // rules 1–3: nothing to do
            }
            OptionalLong deadline = AckRules.deadlineMinutes(incident.severity());
            if (deadline.isEmpty()) {
                return incident;                                       // rule 4: SEV3 has no deadline
            }
            long minutes = clock.minutesSince(incident.openedAt());
            if (minutes <= deadline.getAsLong()) {
                return incident;                                       // rule 5: still within the deadline
            }
            return incident.markEscalated().addLog("Approval",
                    "no ack within " + deadline.getAsLong() + " min (" + incident.severity()
                            + ") -> escalated to backup on-call [policy #1]");
        });
    }

    private class Watchdog extends TickerBehaviour{

        /**
         * Construct a <code>TickerBehaviour</code> that call its
         * <code>onTick()</code> method every <code>period</code> ms.
         *
         * @param a      is the pointer to the agent
         * @param period the tick period in ms
         */
        public Watchdog(Agent a, long period) {
            super(a, period);
        }

        @Override
        protected void onTick() {
            for (Incident incident : store.all()) {
                checkDeadline(incident.id());
            }
        }
    }

    private class HandleActions extends CyclicBehaviour {
        private final MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.REQUEST);

        @Override
        public void action() {
            ACLMessage msg = receive(mt);
            if (msg == null) {
                block();
                return;
            }
            ACLMessage reply = msg.createReply();
            try {
                HumanAction action = json.readValue(msg.getContent(), HumanAction.class);

                AtomicReference<String> refusal = new AtomicReference<>();
                Optional<Incident> updated = store.update(action.incidentId(), incident -> {
                    Optional<String> why = ActionRules.whyRefused(incident, action);
                    if (why.isPresent()) {
                        refusal.set(why.get());          // remember why, change nothing
                        return incident;
                    }
                    return ActionRules.apply(incident, action);
                });

                if (updated.isEmpty()) {
                    reply.setPerformative(ACLMessage.REFUSE);
                    reply.setContent("no incident " + action.incidentId());
                } else if (refusal.get() != null) {
                    reply.setPerformative(ACLMessage.REFUSE);
                    reply.setContent(refusal.get());
                } else {
                    reply.setPerformative(ACLMessage.INFORM);
                    reply.setContent("ok");
                }
            } catch (JacksonException e) {
                reply.setPerformative(ACLMessage.NOT_UNDERSTOOD);
                reply.setContent("Could not read action: " + e.getOriginalMessage());
            } catch (RuntimeException e) {
                reply.setPerformative(ACLMessage.FAILURE);
                reply.setContent("Approval failed: " + e.getMessage());
            }
            send(reply);
        }
    }
}
