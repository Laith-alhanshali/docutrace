package com.laith.docutrace.agents;

import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.lang.acl.ACLMessage;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public class GatewayAgent extends Agent {
    private final Map<String, CompletableFuture<String>> waiting = new ConcurrentHashMap<>();

    @Override
    protected void setup() {
        setEnabledO2ACommunication(true, 0);

        addBehaviour(new ForwardRequest());
        addBehaviour(new DeliverReplies());
    }

    private class ForwardRequest extends CyclicBehaviour {
        @Override
        public void action() {
            Object handedIn = getO2AObject();
            if (handedIn == null){
                block(); // flag set, but we keep going… / sleep until Spring hands in something new.
                return; // stop it from running the rest of action()
            }
            GatewayRequest request = (GatewayRequest) handedIn;

            String conversationId = UUID.randomUUID().toString();
            waiting.put(conversationId, request.reply());
            request.reply().whenComplete((result, error) -> waiting.remove(conversationId));

            int performative = ACLMessage.getInteger(request.performative());
            if (performative == -1) {
                request.reply().completeExceptionally(new IllegalArgumentException("Unknown performative: " + request.performative()));
                return;
            }
            ACLMessage msg = new ACLMessage(performative);

            msg.addReceiver(new AID(request.receiver(), AID.ISLOCALNAME));
            msg.setConversationId(conversationId);
            msg.setContent(request.content());

            send(msg);
        }
    }

    private class DeliverReplies extends CyclicBehaviour {
        @Override
        public void action() {
            ACLMessage reply = receive();
            if (reply == null){
                block();
                return;
            }

            CompletableFuture<String> ticket = waiting.get(reply.getConversationId());
            if (ticket == null) {
                return;                           // nobody is waiting any more (timed out): ignore it
            }

            if (reply.getPerformative() == ACLMessage.INFORM) {
                ticket.complete(reply.getContent());
            } else if (reply.getPerformative() == ACLMessage.REFUSE) {
                ticket.completeExceptionally(new AgentRefusedException(reply.getContent()));   // ← new
            } else {
                ticket.completeExceptionally(new IllegalStateException(
                        ACLMessage.getPerformative(reply.getPerformative()) + ": " + reply.getContent()));
            }
        }
    }
}