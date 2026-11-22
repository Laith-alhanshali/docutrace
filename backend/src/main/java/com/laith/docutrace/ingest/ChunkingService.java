package com.laith.docutrace.ingest;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Cuts text into overlapping pieces with a sliding window.
 */
@Service
public class ChunkingService {

    public List<Chunk> split(String text, int chunkSize, int chunkOverlap) {
        if (chunkSize <= 0 || chunkOverlap < 0 || chunkOverlap >= chunkSize) {
            throw new IllegalArgumentException(
                    "Invalid chunking: size=" + chunkSize + ", overlap=" + chunkOverlap);
        }

        text = text.replace("\r\n", "\n").replace('\r', '\n');

        List<Chunk> chunks = new ArrayList<>();
        int n = text.length();
        int start = 0;
        int index = 0;

        while (true) {
            int end = Math.min(start + chunkSize, n);          // never past the end of the text
            if (end < n) {
                end = findBreak(text, start, end);             // move the cut back to a natural border
            }

            String piece = text.substring(start, end).trim();  // drop spaces/newlines at the edges
            if (!piece.isEmpty()) {
                chunks.add(new Chunk(index, piece));
                index++;
            }

            if (end == n) {                                     // this chunk reached the end: done
                break;
            }
            int nextStart = Math.max(end - chunkOverlap, start + 1);
            start = alignToWordStart(text, nextStart, end);    // overlap from the real end, always move forward
        }

        return chunks;
    }

    /**
     * Moves a cut position back to the nearest natural border, so words and sentences stay whole.
     * Tries, in order: paragraph break, sentence end, line break, space.
     * Only accepts borders in the second half of the window, to avoid tiny chunks.
     * Returns end unchanged if no border is found.
     */
    private int findBreak(String text, int start, int end) {
        int earliest = start + (end - start) / 2;   // don't cut before the middle of the window

        // 1. Paragraph break: cut just before the blank line
        int paragraph = text.lastIndexOf("\n\n", end - 2);
        if (paragraph >= earliest) {
            return paragraph;
        }

        // 2. Sentence end: cut just after the punctuation mark
        int sentence = Math.max(
                text.lastIndexOf(". ", end - 2),
                Math.max(text.lastIndexOf("! ", end - 2), text.lastIndexOf("? ", end - 2)));
        if (sentence >= earliest) {
            return sentence + 1;
        }

        // 3. Line break: lists and headings often end lines without a period
        int newline = text.lastIndexOf('\n', end - 1);
        if (newline >= earliest) {
            return newline;
        }

        // 4. Space: at least don't cut a word in half
        int space = text.lastIndexOf(' ', end - 1);
        if (space >= earliest) {
            return space;
        }

        // 5. Nothing found (e.g. one very long URL): cut where we were going to anyway
        return end;
    }

    /**
     * Moves a start position forward to the beginning of the next word,
     * so a chunk never starts in the middle of one. Never moves past limit.
     */
    private int alignToWordStart(String text, int pos, int limit) {
        while (pos < limit && pos > 0 && !Character.isWhitespace(text.charAt(pos - 1))) {
            pos++;
        }
        return pos;
    }

    public static void main(String[] args) {
        String text = """
                Restart the payment service. Then check the logs in /var/log/payment.

                If the service does not come back within 2 minutes, page the on-call engineer.
                Do not restart the database without approval from the DBA team.
                """;

        List<Chunk> chunks = new ChunkingService().split(text, 100, 20);
        for (Chunk chunk : chunks) {
            System.out.println("#" + chunk.index() + " (" + chunk.text().length() + " chars): " + chunk.text());
            System.out.println("---");
        }
    }
}