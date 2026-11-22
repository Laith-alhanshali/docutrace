package com.laith.docutrace.llm;

import java.util.List;

/** Body sent to Ollama's POST /api/chat. */
public record OllamaChatRequest(
        String model,
        List<ChatMessage> messages,
        boolean stream            // must be sent: Ollama streams by default
) {
    public OllamaChatRequest {
        messages = messages == null ? List.of() : List.copyOf(messages);
    }

    /** A request for one complete answer, not a stream of pieces. */
    public static OllamaChatRequest of(String model, List<ChatMessage> messages) {
        return new OllamaChatRequest(model, messages, false);
    }
}