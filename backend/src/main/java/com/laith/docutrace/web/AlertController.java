package com.laith.docutrace.web;

import com.laith.docutrace.agents.AgentGateway;
import com.laith.docutrace.agents.AgentNames;
import com.laith.docutrace.dto.AlertRequest;
import com.laith.docutrace.dto.AlertResponse;
import com.laith.docutrace.oncall.Alert;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;

@RestController
@RequestMapping("/api/alerts")
public class AlertController {
    private final JsonMapper json;
    private final AgentGateway agents;

    public AlertController(JsonMapper json, AgentGateway agents) {
        this.json = json;
        this.agents = agents;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public AlertResponse receive(@Valid @RequestBody AlertRequest request) {
        Alert alert = new Alert(request.service(), request.check(), request.symptom(),
                request.source() == null ? "manual" : request.source(), Instant.now());   // 1
        String incidentId = agents.ask(AgentNames.ALERT_WATCHER, "REQUEST",
                json.writeValueAsString(alert));                                             // 2
        return new AlertResponse(incidentId);                                                // 3
    }
}
