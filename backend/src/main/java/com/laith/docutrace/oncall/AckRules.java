package com.laith.docutrace.oncall;

import java.util.OptionalLong;

/** Acknowledgement deadlines from the incident response policy [policy #1]. */
public final class AckRules {

    private AckRules() {}

    /** Minutes allowed before an unacknowledged incident is escalated; empty = no deadline. */
    public static OptionalLong deadlineMinutes(Severity severity) {
        return switch (severity) {
            case SEV1 -> OptionalLong.of(5);
            case SEV2 -> OptionalLong.of(15);
            case SEV3 -> OptionalLong.empty();
        };
    }
}