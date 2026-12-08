package com.laith.docutrace.agents;

/** The names agents are registered under. Use these constants, never retype the text. */
public final class AgentNames {
    public static final String GATEWAY = "gateway";
    public static final String ALERT_WATCHER = "alert-watcher";
    public static final String TRIAGE = "triage";
    public static final String RESEARCHER = "researcher";
    public static final String PLANNER = "planner";
    public static final String APPROVAL = "approval";

    private AgentNames() {}   // just a holder for constants: nobody should create one
}