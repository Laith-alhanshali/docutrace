package com.laith.docutrace.agents;

import com.laith.docutrace.oncall.Alert;
import com.laith.docutrace.oncall.Incident;
import com.laith.docutrace.oncall.IncidentStore;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.util.Optional;

public class AlertWatcher extends Agent {
    private IncidentStore store;
    private JsonMapper json;

    @Override
    protected void setup() {
        Object[] args = getArguments();
        store = (IncidentStore) args[0];
        json = (JsonMapper) args[1];

        addBehaviour(new HandleAlerts());
    }

    private class HandleAlerts extends CyclicBehaviour {

        @Override
        public void action() {
            ACLMessage msg = receive(MessageTemplate.MatchPerformative(ACLMessage.REQUEST));
            if (msg == null){
                block();
                return;
            }

            ACLMessage reply = msg.createReply();

            try {
                Alert alert = json.readValue(msg.getContent(), Alert.class);

                Optional<Incident> existing = store.findOpen(alert.service(), alert.check());
                String incidentId;
                if (existing.isPresent()) {
                    incidentId = existing.get().id();
                    store.update(incidentId, i -> i.addAlert(alert)
                            .addLog("AlertWatcher", "merged alert: " + alert.symptom()));
                } else {
                    incidentId = store.open(alert).id();
                    ACLMessage note = new ACLMessage(ACLMessage.INFORM);
                    note.addReceiver(new AID(AgentNames.TRIAGE, AID.ISLOCALNAME));
                    note.addReceiver(new AID(AgentNames.RESEARCHER, AID.ISLOCALNAME));
                    note.setContent(incidentId);
                    send(note);
                }

                reply.setPerformative(ACLMessage.INFORM);
                reply.setContent(incidentId);
            } catch (JacksonException e) {
                reply.setPerformative(ACLMessage.FAILURE);
                reply.setContent("Could not read alert: " + e.getOriginalMessage());
            } catch (RuntimeException e) {
                reply.setPerformative(ACLMessage.FAILURE);
                reply.setContent("AlertWatcher failed: " + e.getMessage());
            }
            send(reply);
        }
    }
}
