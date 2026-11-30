package com.laith.docutrace.documents;

import com.laith.docutrace.dto.ChunkDto;
import com.laith.docutrace.dto.DocumentSummaryDto;
import com.laith.docutrace.repository.ChunkRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/** Browsing and deleting stored documents. */
@Service
public class DocumentService {

    private final ChunkRepository chunkRepository;

    public DocumentService(ChunkRepository chunkRepository) {
        this.chunkRepository = chunkRepository;
    }

    public List<DocumentSummaryDto> list() {
        return chunkRepository.listDocuments();
    }

    public List<ChunkDto> chunks(String sourceDoc) {
        List<ChunkDto> chunks = chunkRepository.findChunks(sourceDoc);
        if (chunks.isEmpty()) {
            throw new DocumentNotFoundException(sourceDoc);
        }
        return chunks;
    }

    /** Deletes the document and returns how many chunks were removed. */
    public int delete(String sourceDoc) {
        int removed = chunkRepository.deleteBySourceDoc(sourceDoc);
        if (removed == 0) {
            throw new DocumentNotFoundException(sourceDoc);
        }
        return removed;
    }
}