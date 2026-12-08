package com.laith.docutrace.llm;

import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.http.HttpTimeoutException;
import java.util.ArrayList;
import java.util.List;

/**
 * The only class that talks to Ollama. Callers get vectors and answers
 * without knowing about HTTP, JSON, model names or prefixes.
 * Every failure is reported as an OllamaException.
 */
@Service
public class OllamaGateway {

    // nomic-embed-text was trained with these task prefixes; without them retrieval gets worse
    private static final String DOCUMENT_PREFIX = "search_document: ";
    private static final String QUERY_PREFIX = "search_query: ";

    private final RestClient ollamaRestClient;
    private final OllamaProperties properties;

    public OllamaGateway(RestClient ollamaRestClient, OllamaProperties properties) {
        this.ollamaRestClient = ollamaRestClient;
        this.properties = properties;
    }

    /** Embeds a chunk of a document, for storing. */
    public float[] embedDocument(String text) {
        return embed(DOCUMENT_PREFIX + text);
    }

    /** Embeds a user's question, for searching. */
    public float[] embedQuery(String text) {
        return embed(QUERY_PREFIX + text);
    }

    /** The actual call to POST /api/embed. Private, so callers can't skip the prefix. */
    private float[] embed(String text) {
        EmbedRequest request = new EmbedRequest(properties.embedModel(), List.of(text));

        EmbedResponse response = post("/api/embed", request, EmbedResponse.class, properties.embedModel());

        if (response == null || response.embeddings().isEmpty()) {
            throw new OllamaException("Ollama returned no embedding for model " + properties.embedModel());
        }
        return response.embeddings().get(0);
    }

    /** Sends a system prompt and a user message to the chat model and returns its answer. */
    public GenerationResult generate(String system, List<ChatMessage> history, String user) {
        List<ChatMessage> messages = new ArrayList<>();
        messages.add(ChatMessage.system(system));    // 1. the rules
        messages.addAll(history);                    // 2. earlier turns, oldest first
        messages.add(ChatMessage.user(user));        // 3. the new question (with its context)

        OllamaChatRequest request = OllamaChatRequest.of(properties.chatModel(), messages);

        OllamaChatResponse response = post("/api/chat", request, OllamaChatResponse.class, properties.chatModel());

        if (response == null || response.message() == null) {
            throw new OllamaException("Ollama returned no answer from model " + properties.chatModel());
        }

        return new GenerationResult(
                response.answer(),
                properties.chatModel(),
                response.promptEvalCount(),
                response.evalCount(),
                response.totalDurationMs(),
                response.loadDuration() / 1_000_000,
                response.tokensPerSecond(),
                response.truncated());
    }

    /** Sends one POST to Ollama and translates any failure into an OllamaException. */
    private <T> T post(String path, Object body, Class<T> responseType, String model) {
        try {
            return ollamaRestClient.post()
                    .uri(path)
                    .body(body)
                    .retrieve()
                    .body(responseType);
        } catch (HttpClientErrorException.NotFound e) {
            throw new OllamaException(
                    "Model '" + model + "' is not available in Ollama. Run: ollama pull " + model, e);
        } catch (ResourceAccessException e) {
            if (e.getCause() instanceof HttpTimeoutException) {
                throw new OllamaException(
                        "Ollama did not answer within " + properties.timeout().toSeconds() + " s", e);
            }
            throw new OllamaException(
                    "Cannot reach Ollama at " + properties.baseUrl() + ". Is it running?", e);
        } catch (RestClientException e) {
            throw new OllamaException("Ollama request to " + path + " failed: " + e.getMessage(), e);
        }
    }
}