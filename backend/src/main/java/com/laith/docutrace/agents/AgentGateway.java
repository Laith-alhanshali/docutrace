package com.laith.docutrace.agents;

import jade.wrapper.AgentContainer;
import jade.wrapper.AgentController;
import jade.wrapper.StaleProxyException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Component
public class AgentGateway {
    private final AgentController gateway;
    private final Duration timeout;

    public AgentGateway(AgentContainer container,
                        @Value("${docutrace.agents.timeout}") Duration timeout) throws StaleProxyException {
        this.gateway = container.createNewAgent(AgentNames.GATEWAY, GatewayAgent.class.getName(), null);
        this.gateway.start();
        this.timeout = timeout;
    }

    public String ask(String receiver, String performative, String content) {
        CompletableFuture<String> ticket = new CompletableFuture<>();
        GatewayRequest request = new GatewayRequest(receiver, performative, content, ticket);
        try {
            gateway.putO2AObject(request, AgentController.ASYNC);
            return ticket.get(timeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch ( StaleProxyException e) {
            throw new AgentException("Gateway agent is not running", e);
        } catch (TimeoutException e) {
            ticket.completeExceptionally(e);   // mark it failed → triggers the cleanup in GatewayAgent
            throw new AgentException(receiver + " did not answer within " + timeout.toSeconds() + " s", e);
        } catch (ExecutionException e) {
            if (e.getCause() instanceof AgentRefusedException refused) {
                throw refused;                                    // keep it specific → 409
            }
            throw new AgentException(e.getCause().getMessage(), e.getCause());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AgentException("Interrupted while waiting for " + receiver, e);
        }
    }
}
