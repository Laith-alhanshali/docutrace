package com.laith.docutrace.dto;

/** One stored chunk, as shown when browsing a document. */
public record ChunkDto(
        long id,
        String sourceDoc,
        int chunkIndex,
        String content
) {
}