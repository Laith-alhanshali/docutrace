package com.laith.docutrace.web;

import com.laith.docutrace.documents.DocumentService;
import com.laith.docutrace.dto.ChunkDto;
import com.laith.docutrace.dto.DocumentSummaryDto;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @GetMapping
    public List<DocumentSummaryDto> list() {
        return documentService.list();
    }

    @GetMapping("/{name}/chunks")
    public List<ChunkDto> chunks(@PathVariable String name) {
        return documentService.chunks(name);
    }

    @DeleteMapping("/{name}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String name) {
        documentService.delete(name);
    }
}