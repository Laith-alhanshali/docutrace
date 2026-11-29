package com.laith.docutrace.web;

import com.laith.docutrace.chat.RetrievalService;
import com.laith.docutrace.dto.RetrievedChunkDto;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class RetrievalTestController {

    private final RetrievalService retrievalService;

    public RetrievalTestController(RetrievalService retrievalService) {
        this.retrievalService = retrievalService;
    }

    @GetMapping("/api/dev/search")
    public List<RetrievedChunkDto> search(@RequestParam String question,
                                          @RequestParam(defaultValue = "5") int topK) {
        return retrievalService.retrieve(question, topK);
    }
}