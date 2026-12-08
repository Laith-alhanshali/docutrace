package com.laith.docutrace.agents;

import com.laith.docutrace.chat.ChatService;
import com.laith.docutrace.dto.ChatRequest;
import com.laith.docutrace.dto.ChatResponse;
import com.laith.docutrace.oncall.Citations;
import com.laith.docutrace.oncall.Finding;
import com.laith.docutrace.oncall.Incident;
import com.laith.docutrace.oncall.IncidentStore;
import jade.core.Agent;
import jade.core.AID;
import jade.core.behaviours.CyclicBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;

import java.util.List;
import java.util.UUID;

public class Researcher extends Agent {
    private IncidentStore incidentStore;
    private ChatService chatService;

    @Override
    protected void setup() {
        Object[] args = getArguments();
        if ( args == null || args.length < 2){
            System.err.println("Researcher needs [IncidentStore, ChatService] as arguments; shutting down.");
            doDelete();
            return;
        }
        incidentStore = (IncidentStore) args[0];
        chatService = (ChatService) args[1];

        addBehaviour(new ResearchNewCases());
    }

    private class ResearchNewCases extends CyclicBehaviour {
        private final MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.INFORM);

        @Override
        public void action() {
            ACLMessage msg = receive(mt);
            if (msg == null) {
                block();
                return;
            }
            incidentStore.get(msg.getContent()).ifPresent(incident -> research(incident));
        }
    }

    private void research(Incident incident) {
        String service = incident.service();
        String symptom = incident.alerts().get(0).symptom();
        List<String> questions = List.of(
                "What causes " + symptom + " on the " + service + " service?",
                "How do I fix \"" + symptom + "\" on the " + service + " service?");

        for (String question : questions) {
            try {
                ChatResponse response = chatService.ask(
                        new ChatRequest(question, UUID.randomUUID().toString(), 5));
                List<String> citations = Citations.extract(response.answer());
                Finding finding = new Finding(question, response.answer(), citations);
                incidentStore.update(incident.id(), i -> i.addFinding(finding));
            } catch (RuntimeException e) {
                incidentStore.update(incident.id(),
                        i -> i.addLog("Researcher", "question failed: " + e.getMessage()));
            }
        }
        incidentStore.update(incident.id(), i -> i.addLog("Researcher", i.findings().size() + " findings"));

        ACLMessage done = new ACLMessage(ACLMessage.INFORM);
        done.addReceiver(new AID(AgentNames.PLANNER, AID.ISLOCALNAME));
        done.setContent(incident.id());
        send(done);
    }
}

