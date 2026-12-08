package com.laith.docutrace.oncall;

/** Something a human does to a case. "step" is only used by APPROVE, REJECT and DONE. */
public record HumanAction(Type type, String incidentId, Integer step, String by) {
    public enum Type { ACK, APPROVE, REJECT, DONE, RESOLVE }
}