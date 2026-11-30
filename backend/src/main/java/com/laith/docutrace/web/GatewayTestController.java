package com.laith.docutrace.web;

import com.laith.docutrace.llm.GenerationResult;
import com.laith.docutrace.llm.OllamaGateway;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class GatewayTestController {

    private final OllamaGateway gateway;

    public GatewayTestController(OllamaGateway gateway) {
        this.gateway = gateway;
    }

    /** Embeds a question and reports the vector's size and first numbers. */
    @GetMapping("/api/dev/embed")
    public String embed(@RequestParam String text) {
        float[] vector = gateway.embedQuery(text);
        return "length=" + vector.length + ", first=" + vector[0] + ", " + vector[1] + ", " + vector[2];
    }

    /** Asks the chat model a question and returns the full result. */
//    @GetMapping("/api/dev/generate")
//    public GenerationResult generate(@RequestParam String question) {
//        return gateway.generate("You answer in one sentence.", question);
//    }
}