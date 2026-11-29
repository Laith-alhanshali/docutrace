package com.laith.docutrace.chat;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Conversation memory settings from application.properties (keys starting with docutrace.memory).
 */
@Validated
@ConfigurationProperties(prefix = "docutrace.memory")
public record MemoryProperties(

        /*
         * docutrace.memory.max-messages: how many recent messages per session are sent to the model.
         * One turn = 2 messages (question + answer).
         * Min 2: at least one full turn, or memory is useless.
         * Max 20: more history crowds out retrieved chunks in llama3.2's 4096-token context.
         */
        @NotNull
        @Min(2) @Max(20)
        Integer maxMessages
) {
}