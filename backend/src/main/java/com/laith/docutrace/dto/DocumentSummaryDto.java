package com.laith.docutrace.dto;

import java.time.OffsetDateTime;

/** One stored document, as shown in the Documents tab. */
public record DocumentSummaryDto(
        String sourceDoc,
        int chunkCount,
        long totalChars,             // sum of all chunk lengths (includes overlaps)
        OffsetDateTime ingestedAt    // when its chunks were saved
) {
}