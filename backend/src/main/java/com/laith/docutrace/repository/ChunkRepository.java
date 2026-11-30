package com.laith.docutrace.repository;

import com.laith.docutrace.dto.ChunkDto;
import com.laith.docutrace.dto.DocumentSummaryDto;
import com.laith.docutrace.dto.RetrievedChunkDto;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Repository
public class ChunkRepository {
    private final JdbcTemplate jdbcTemplate;

    public ChunkRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public int deleteBySourceDoc(String sourceDoc) {
        return jdbcTemplate.update("DELETE FROM document_chunks WHERE source_doc = ?", sourceDoc);
    }

    /** Formats a vector as pgvector's text form, e.g. "[0.0178,-0.0058,...]". */
    private static String toVectorLiteral(float[] vector) {
        StringBuilder sb = new StringBuilder(vector.length * 10);
        sb.append('[');
        for (int i = 0; i < vector.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(vector[i]);   // always uses '.' as the decimal point
        }
        sb.append(']');
        return sb.toString();
    }

    /** Saves all chunks of one document in a single batch. */
    public void insertAll(String sourceDoc, List<EmbeddedChunk> chunks) {
        List<Object[]> rows = new ArrayList<>();
        for (EmbeddedChunk chunk : chunks) {
            rows.add(new Object[]{
                    sourceDoc,
                    chunk.index(),
                    chunk.text(),
                    toVectorLiteral(chunk.embedding())
            });
        }

        jdbcTemplate.batchUpdate(
                "INSERT INTO document_chunks (source_doc, chunk_index, content, embedding) VALUES (?, ?, ?, ?::vector)",
                rows);
    }

    /**
     * Replaces all chunks of a document: deletes the old ones and inserts the new ones
     * in one transaction, so a failure leaves the old chunks untouched.
     * Returns how many old chunks were removed.
     */
    @Transactional
    public int replaceDocument(String sourceDoc, List<EmbeddedChunk> chunks) {
        int removed = deleteBySourceDoc(sourceDoc);
        insertAll(sourceDoc, chunks);
        return removed;
    }

    public List<RetrievedChunkDto> searchSimilar(float[] queryVector, int topK){
        String vector = toVectorLiteral(queryVector);

        return jdbcTemplate.query("""
                        SELECT id, source_doc, chunk_index, content,
                               1 - (embedding <=> ?::vector) AS similarity
                        FROM document_chunks
                        ORDER BY embedding <=> ?::vector
                        LIMIT ?
                        """,
                (rs, rowNum) -> new RetrievedChunkDto(
                        rs.getLong("id"),
                        rs.getString("source_doc"),
                        rs.getInt("chunk_index"),
                        rs.getString("content"),
                        rs.getDouble("similarity")),
                vector, vector, topK);
    }

    /** One summary per stored document, most recently uploaded first. */
    public List<DocumentSummaryDto> listDocuments() {
        return jdbcTemplate.query("""
                        SELECT source_doc,
                               count(*)             AS chunk_count,
                               sum(length(content)) AS total_chars,
                               max(created_at)      AS ingested_at
                        FROM document_chunks
                        GROUP BY source_doc
                        ORDER BY ingested_at DESC
                        """,
                (rs, rowNum) -> new DocumentSummaryDto(
                        rs.getString("source_doc"),
                        rs.getInt("chunk_count"),
                        rs.getLong("total_chars"),
                        rs.getObject("ingested_at", OffsetDateTime.class)));
    }

    /** All chunks of one document, in order. Empty if the document doesn't exist. */
    public List<ChunkDto> findChunks(String sourceDoc) {
        return jdbcTemplate.query("""
                        SELECT id, source_doc, chunk_index, content
                        FROM document_chunks
                        WHERE source_doc = ?
                        ORDER BY chunk_index
                        """,
                (rs, rowNum) -> new ChunkDto(
                        rs.getLong("id"),
                        rs.getString("source_doc"),
                        rs.getInt("chunk_index"),
                        rs.getString("content")),
                sourceDoc);
    }
}
