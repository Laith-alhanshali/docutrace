package com.laith.docutrace.llm;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Reply from Ollama's POST /api/embed. Only the fields the gateway uses are declared;
 * Jackson ignores the rest.
 */
public record EmbedResponse(
        List<float[]> embeddings,                               // one vector (768 numbers) per input text, same order as the input
        @JsonProperty("total_duration") long totalDuration,     // whole request, in nanoseconds
        @JsonProperty("load_duration") long loadDuration,       // part of it spent loading the model, in nanoseconds
        @JsonProperty("prompt_eval_count") int promptEvalCount  // tokens read
) {
    public EmbedResponse {
        embeddings = embeddings == null ? List.of() : List.copyOf(embeddings);
    }

    /** Total request time in milliseconds, for the telemetry pane. */
    public long totalDurationMs() {
        return totalDuration / 1_000_000;
    }
}