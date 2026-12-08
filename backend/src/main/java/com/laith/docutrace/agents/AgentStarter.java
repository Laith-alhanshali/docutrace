package com.laith.docutrace.agents;

import com.laith.docutrace.chat.ChatService;
import com.laith.docutrace.llm.OllamaGateway;
import com.laith.docutrace.oncall.Alert;
import com.laith.docutrace.oncall.IncidentStore;
import com.laith.docutrace.oncall.OnCallClock;
import com.laith.docutrace.oncall.Severity;
import jade.wrapper.AgentContainer;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class AgentStarter implements ApplicationRunner {

    private final AgentContainer container;
    private final IncidentStore incidentStore;
    private final JsonMapper jsonMapper;
    private final OnCallClock clock;
    private final ChatService chatService;
    private final OllamaGateway ollamaGateway;

    public AgentStarter(AgentContainer container, IncidentStore incidentStore, JsonMapper jsonMapper, OnCallClock clock, ChatService chatService, OllamaGateway ollamaGateway) {
        this.container = container;
        this.incidentStore = incidentStore;
        this.jsonMapper = jsonMapper;
        this.clock = clock;
        this.chatService = chatService;
        this.ollamaGateway = ollamaGateway;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        container.createNewAgent("ping", PingAgent.class.getName(), null).start();
        container.createNewAgent(AgentNames.ALERT_WATCHER, AlertWatcher.class.getName(),
                new Object[]{ incidentStore, jsonMapper }).start();
        container.createNewAgent(AgentNames.TRIAGE, Triage.class.getName(),
                new Object[]{ incidentStore, clock }).start();
        container.createNewAgent(AgentNames.RESEARCHER, Researcher.class.getName(),
                new Object[]{ incidentStore, chatService }).start();
        container.createNewAgent(AgentNames.PLANNER, Planner.class.getName(),
                new Object[]{ incidentStore, ollamaGateway }).start();
        container.createNewAgent(AgentNames.APPROVAL, Approval.class.getName(),
                new Object[] { incidentStore, clock, jsonMapper}).start();
//        var a = new Alert("payments", "401 errors rising", "test", java.time.Instant.now());
//        var inc = incidentStore.open(a);
//        incidentStore.update(inc.id(), i -> i.withSeverity(Severity.SEV2).addLog("Triage", "SEV2 for now"));
//        System.out.println(incidentStore.get(inc.id()).orElseThrow());
    }
}