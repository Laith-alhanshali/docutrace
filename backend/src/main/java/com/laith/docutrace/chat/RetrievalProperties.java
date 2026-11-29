package com.laith.docutrace.chat;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Retrieval settings from application.properties (keys starting with docutrace.retrieval).
 */
@Validated
@ConfigurationProperties(prefix = "docutrace.retrieval")
public record RetrievalProperties(
        @NotNull
        @DecimalMin("0.0") @DecimalMax("1.0")
        Double minSimilarity      // docutrace.retrieval.min-similarity: chunks below this are ignored
) {
}