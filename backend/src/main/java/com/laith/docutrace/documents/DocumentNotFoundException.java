package com.laith.docutrace.documents;

/** Thrown when a requested document has no stored chunks. */
public class DocumentNotFoundException extends RuntimeException {

    public DocumentNotFoundException(String sourceDoc) {
        super("Document '" + sourceDoc + "' not found.");
    }
}