package com.laith.docutrace.llm;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * Ollama settings from application.properties (keys starting with docutrace.ollama).
 */
@Validated
@ConfigurationProperties(prefix = "docutrace.ollama")
public record OllamaProperties(
        @NotBlank String baseUrl,      // docutrace.ollama.base-url
        @NotBlank String embedModel,   // docutrace.ollama.embed-model
        @NotBlank String chatModel,     // docutrace.ollama.chat-model
        @NotNull Duration timeout       // docutrace.ollama.timeout, e.g. 120s
) {
}