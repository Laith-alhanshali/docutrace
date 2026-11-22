package com.laith.docutrace.llm;

import java.util.List;

/** Body sent to Ollama's POST /api/embed. */
public record EmbedRequest(
        String model,         // which model Ollama should use: "nomic-embed-text"
        List<String> input    // one or more texts; one vector comes back per text
) {
}