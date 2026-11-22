package com.laith.docutrace.llm;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Reply from Ollama's POST /api/chat (with stream: false).
 * Only the fields the gateway uses are declared; Jackson ignores the rest.
 */
public record OllamaChatResponse(
        ChatMessage message,                                     // the model's reply; role is "assistant"
        @JsonProperty("done_reason") String doneReason,          // "stop" = finished, "length" = cut off
        @JsonProperty("total_duration") long totalDuration,      // whole request, in nanoseconds
        @JsonProperty("load_duration") long loadDuration,        // time loading the model, in nanoseconds
        @JsonProperty("eval_duration") long evalDuration,        // time spent writing the answer, in nanoseconds
        @JsonProperty("prompt_eval_count") int promptEvalCount,  // input tokens
        @JsonProperty("eval_count") int evalCount                // output tokens
) {

    /** The answer text, or "" if Ollama sent no message. */
    public String answer() {
        return message == null ? "" : message.content();
    }

    /** True if the model hit its token limit and the answer was cut off mid-way. */
    public boolean truncated() {
        return "length".equals(doneReason);
    }

    /** Total request time in milliseconds, for the telemetry pane. */
    public long totalDurationMs() {
        return totalDuration / 1_000_000;
    }

    /** Output speed; tells you whether the GPU is doing the work (~88 tok/s on your 4070). */
    public double tokensPerSecond() {
        return evalDuration == 0 ? 0 : evalCount / (evalDuration / 1_000_000_000.0);
    }
}