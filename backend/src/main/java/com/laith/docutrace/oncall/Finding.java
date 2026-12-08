package com.laith.docutrace.oncall;

import java.util.List;

public record Finding(String question, String answer, List<String> citations) {
    public Finding {
        citations = List.copyOf(citations);
    }
}