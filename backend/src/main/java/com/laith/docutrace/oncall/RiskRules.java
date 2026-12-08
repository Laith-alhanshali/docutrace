package com.laith.docutrace.oncall;

import java.util.regex.Pattern;

public final class RiskRules {

    /** A risky stem at the start of a word, with any ending: restart, restarts, restarting, deleted, ... */
    private static final Pattern RISKY = Pattern.compile(
            "\\b(?:restart|fail(?:s|ed|ing)? ?over|systemctl|delet|roll(?:s|ed|ing)? ?back|drop|kill)\\w*",
            Pattern.CASE_INSENSITIVE);

    private RiskRules() {}

    /** True if a step changes the system and therefore needs a human's approval. */
    public static boolean needsApproval(String stepText) {
        return RISKY.matcher(stepText).find();
    }
}