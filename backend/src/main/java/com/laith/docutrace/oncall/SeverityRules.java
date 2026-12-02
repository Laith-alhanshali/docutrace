package com.laith.docutrace.oncall;


import java.util.Set;

/** Severity rules from the incident response policy. Plain logic: no agents, no clock. */
public final class SeverityRules {

    private static final Set<String> CUSTOMER_FACING = Set.of("payments", "auth");

    private SeverityRules() {}   // only static methods: nobody creates one

    public static Severity assess(String service, long minutesOpen) {
        boolean customerFacing = CUSTOMER_FACING.contains(service.toLowerCase());

        if (!customerFacing) {
            return Severity.SEV3;           // internal: customers never notice
        }
        if (minutesOpen > 10) {
            return Severity.SEV1;           // customers affected > 10 min [policy #0]
        }
        return Severity.SEV2;               // customers affected, not yet > 10 min
    }
}