package com.laith.docutrace.llm;

/**
 * An answer from the chat model, in plain terms the rest of the app understands.
 * Nothing here is Ollama-specific: no nanoseconds, no "done_reason" text.
 */
public record GenerationResult(
        String answer,
        String model,            // which model produced it, for the telemetry pane
        int promptTokens,
        int completionTokens,
        long durationMs,
        long loadDurationMs,     // part of durationMs spent loading the model
        double tokensPerSecond,
        boolean truncated        // true if the answer was cut off at the token limit
) {
}