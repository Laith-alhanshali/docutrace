package com.laith.docutrace.llm;

/**
 * Thrown when Ollama can't be reached, rejects a request, or sends an unusable reply.
 * Callers catch this one type instead of Spring's HTTP exceptions.
 */
public class OllamaException extends RuntimeException {

    public OllamaException(String message) {
        super(message);
    }

    public OllamaException(String message, Throwable cause) {
        super(message, cause);
    }
}