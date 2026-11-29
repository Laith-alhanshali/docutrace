package com.laith.docutrace.chat;

import com.laith.docutrace.dto.RetrievedChunkDto;
import com.laith.docutrace.llm.OllamaGateway;
import com.laith.docutrace.repository.ChunkRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Finds the chunks most relevant to a question.
 */
@Service
public class RetrievalService {

    private final OllamaGateway ollamaGateway;
    private final ChunkRepository chunkRepository;
    private final RetrievalProperties properties;

    public RetrievalService(OllamaGateway ollamaGateway,
                            ChunkRepository chunkRepository,
                            RetrievalProperties properties) {
        this.ollamaGateway = ollamaGateway;
        this.chunkRepository = chunkRepository;
        this.properties = properties;
    }

    /**
     * Returns up to topK chunks for the question, most similar first,
     * leaving out any below the configured minimum similarity. May be empty.
     */
    public List<RetrievedChunkDto> retrieve(String question, int topK) {
        float[] questionVector = ollamaGateway.embedQuery(question);

        List<RetrievedChunkDto> candidates = chunkRepository.searchSimilar(questionVector, topK);

        List<RetrievedChunkDto> relevant = new ArrayList<>();
        for (RetrievedChunkDto chunk : candidates) {
            if (chunk.similarity() >= properties.minSimilarity()) {
                relevant.add(chunk);
            }
        }
        return relevant;
    }
}