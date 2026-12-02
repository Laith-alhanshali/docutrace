package com.laith.docutrace.agents;

import java.util.concurrent.CompletableFuture;

/** A job handed from Spring into JADE: who should get it, what it says, and where to put the answer. */
public record GatewayRequest(String receiver, String performative, String content,
                             CompletableFuture<String> reply) {}