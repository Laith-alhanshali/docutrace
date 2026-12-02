package com.laith.docutrace.web;

import com.laith.docutrace.oncall.Incident;
import com.laith.docutrace.oncall.IncidentStore;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/incidents")
public class IncidentController {

    private final IncidentStore store;

    public IncidentController(IncidentStore store) {
        this.store = store;
    }

    @GetMapping
    public List<Incident> all() {
        return store.all();
    }
}
