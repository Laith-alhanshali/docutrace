package com.laith.docutrace.agents;

/** An agent understood the request but refused it under its rules (FIPA REFUSE). */
public class AgentRefusedException extends AgentException {
    public AgentRefusedException(String reason) {
        super(reason);
    }
}