package com.laith.docutrace.llm;

/** One message in an Ollama chat: who said it, and what they said. */
public record ChatMessage(
        String role,      // "system", "user" or "assistant"
        String content
) {
    public static ChatMessage system(String content) {
        return new ChatMessage("system", content);
    }

    public static ChatMessage user(String content) {
        return new ChatMessage("user", content);
    }

    public static ChatMessage assistant(String content) {
        return new ChatMessage("assistant", content);
    }
}