package com.laith.docutrace.agents;

import jade.core.Agent;

public class PingAgent extends Agent {
    @Override
    public void setup() {
        System.out.println("PingAgent " + getLocalName() + " is alive");
    }
}
