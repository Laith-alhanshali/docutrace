package com.laith.docutrace.web;

import com.laith.docutrace.agents.AgentGateway;
import com.laith.docutrace.agents.AgentNames;
import com.laith.docutrace.dto.ActorRequest;
import com.laith.docutrace.oncall.HumanAction;
import com.laith.docutrace.oncall.Incident;
import com.laith.docutrace.oncall.IncidentNotFoundException;
import com.laith.docutrace.oncall.IncidentStore;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

@RestController
@RequestMapping("/api/incidents")
public class IncidentController {

    private final IncidentStore store;
    private final AgentGateway agents;
    private final JsonMapper json;

    public IncidentController(IncidentStore store, AgentGateway agents, JsonMapper json) {
        this.store = store;
        this.agents = agents;
        this.json = json;
    }

    @GetMapping
    public List<Incident> all() {
        return store.all();
    }

    @GetMapping("/{id}")
    public Incident one(@PathVariable String id) {
        return store.get(id).orElseThrow(() -> new IncidentNotFoundException(id));
    }

    @PostMapping("/{id}/ack")
    public Incident ack(@PathVariable String id, @Valid @RequestBody ActorRequest request) {
        return act(new HumanAction(HumanAction.Type.ACK, id, null, request.by()));
    }

    @PostMapping("/{id}/resolve")
    public Incident resolve(@PathVariable String id, @Valid @RequestBody ActorRequest request) {
        return act(new HumanAction(HumanAction.Type.RESOLVE, id, null, request.by()));
    }

    @PostMapping("/{id}/steps/{step}/approve")
    public Incident approve(@PathVariable String id, @PathVariable int step, @Valid @RequestBody ActorRequest request) {
        return act(new HumanAction(HumanAction.Type.APPROVE, id, step, request.by()));
    }

    @PostMapping("/{id}/steps/{step}/reject")
    public Incident reject(@PathVariable String id, @PathVariable int step, @Valid @RequestBody ActorRequest request) {
        return act(new HumanAction(HumanAction.Type.REJECT, id, step, request.by()));
    }

    @PostMapping("/{id}/steps/{step}/done")
    public Incident done(@PathVariable String id, @PathVariable int step, @Valid @RequestBody ActorRequest request) {
        return act(new HumanAction(HumanAction.Type.DONE, id, step, request.by()));
    }

    /** Sends the action to the Approval agent, then returns the case as it is now. */
    private Incident act(HumanAction action) {
        one(action.incidentId());                                   // 404 first if the case doesn't exist
        agents.ask(AgentNames.APPROVAL, "REQUEST", json.writeValueAsString(action));
        return one(action.incidentId());                            // the updated case
    }
}
