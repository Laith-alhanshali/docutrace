package com.laith.docutrace.dto;

/** Result of ingesting one document. */
public record IngestResponse(
        String sourceDoc,
        int chunksStored,       // new chunks saved
        int chunksReplaced,     // old chunks removed (0 on first ingest)
        int chunkSize,
        int chunkOverlap,
        long durationMs         // total time, mostly embedding
) {
}