package com.laith.docutrace.oncall;

/** Thrown when an incident ID doesn't exist in the store. Mapped to HTTP 404. */
public class IncidentNotFoundException extends RuntimeException {

    public IncidentNotFoundException(String id) {
        super("No incident " + id);
    }
}