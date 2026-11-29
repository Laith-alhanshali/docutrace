package com.laith.docutrace.chat;

import com.laith.docutrace.llm.ChatMessage;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Remembers the most recent messages of each chat session, in memory.
 * Safe to use from many requests at once. History is lost when the app restarts.
 */
@Component
public class ConversationMemory {

    private final MemoryProperties properties;

    public ConversationMemory(MemoryProperties properties) {
        this.properties = properties;
    }

    // sessionId → that session's recent messages (each list is unmodifiable)
    private final ConcurrentHashMap<String, List<ChatMessage>> sessions = new ConcurrentHashMap<>();

    /** The session's recent messages, oldest first. Empty for a new or unknown session. */
    public List<ChatMessage> history(String sessionId) {
        return sessions.getOrDefault(sessionId, List.of());
    }

    /**
     * Records one completed turn: the user's question and the model's answer.
     * Call this only after the answer succeeded, so the history never holds an unanswered question.
     */
    public void addTurn(String sessionId, String question, String answer) {
        int max = properties.maxMessages();

        sessions.compute(sessionId, (id, oldHistory) -> {
            List<ChatMessage> updated = new ArrayList<>();
            if (oldHistory != null) {
                updated.addAll(oldHistory);
            }
            updated.add(ChatMessage.user(question));
            updated.add(ChatMessage.assistant(answer));

            if (updated.size() > max) {
                updated = updated.subList(updated.size() - max, updated.size());
            }
            return List.copyOf(updated);
        });
    }
}