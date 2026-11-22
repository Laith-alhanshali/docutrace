package com.laith.docutrace.ingest;

import com.laith.docutrace.dto.IngestRequest;
import com.laith.docutrace.dto.IngestResponse;
import com.laith.docutrace.llm.OllamaGateway;
import com.laith.docutrace.repository.ChunkRepository;
import com.laith.docutrace.repository.EmbeddedChunk;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class IngestionService {
    private final ChunkingService chunkingService;
    private final ChunkRepository chunkRepository;
    private final OllamaGateway ollamaGateway;

    public IngestionService(ChunkingService chunkingService, ChunkRepository chunkRepository, OllamaGateway ollamaGateway) {
        this.chunkingService = chunkingService;
        this.chunkRepository = chunkRepository;
        this.ollamaGateway = ollamaGateway;
    }

    public IngestResponse ingest(IngestRequest request) {
        long startedAt = System.currentTimeMillis();
        List<Chunk> chunks = chunkingService.split(request.content(), request.chunkSize(), request.chunkOverlap());
        List<EmbeddedChunk> embeddedChunks = new ArrayList<>();

        for (Chunk chunk : chunks) {
            float[] vector = ollamaGateway.embedDocument(chunk.text());
            embeddedChunks.add(new EmbeddedChunk(chunk.index(), chunk.text(), vector));
        }

        int chunksReplaced = chunkRepository.replaceDocument(request.sourceDoc(), embeddedChunks);

        return new IngestResponse(
                request.sourceDoc(),
                embeddedChunks.size(),
                chunksReplaced,
                request.chunkSize(),
                request.chunkOverlap(),
                System.currentTimeMillis() - startedAt);
    }
}
