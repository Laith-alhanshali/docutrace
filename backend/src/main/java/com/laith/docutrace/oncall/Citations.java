package com.laith.docutrace.oncall;

import java.util.List;
import java.util.regex.Pattern;

/** The "[doc #n]" citation labels the model writes. One definition for every agent. */
public final class Citations {

    private static final Pattern LABEL = Pattern.compile("\\[([^\\]\\[]+? #\\d+)\\]");

    private Citations() {}

    /** Every distinct label in the text, in order: "architecture-overview.md #1", ... */
    public static List<String> extract(String text) {
        return LABEL.matcher(text).results()
                .map(match -> match.group(1))
                .distinct()
                .toList();
    }

    /** The text with all "[doc #n]" labels removed. */
    public static String strip(String text) {
        return LABEL.matcher(text).replaceAll("")
                .replaceAll("\\s+", " ")              // 1. squash double spaces into one
                .replaceAll("\\s+([.,;:])", "$1")      // 2. no space before punctuation
                .trim();                               // 3. no spaces at the ends
    }
}