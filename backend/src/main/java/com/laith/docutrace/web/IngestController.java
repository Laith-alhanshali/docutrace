package com.laith.docutrace.web;

import com.laith.docutrace.dto.IngestRequest;
import com.laith.docutrace.dto.IngestResponse;
import com.laith.docutrace.ingest.IngestionService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class IngestController {
    private final IngestionService ingestionService;

    public IngestController(IngestionService ingestionService) {
        this.ingestionService = ingestionService;
    }

    @PostMapping("/api/ingest")
    public IngestResponse ingest(@Valid @RequestBody IngestRequest request) {
        return ingestionService.ingest(request);
    }
}
