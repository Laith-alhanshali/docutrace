package com.laith.docutrace.repository;

/** A chunk ready to store: its position, its text, and its vector. */
public record EmbeddedChunk(
        int index,
        String text,
        float[] embedding     // 768 numbers from OllamaGateway.embedDocument
) {
}