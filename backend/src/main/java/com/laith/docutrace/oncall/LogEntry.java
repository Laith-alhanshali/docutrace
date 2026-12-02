package com.laith.docutrace.oncall;

import java.time.Instant;

public record LogEntry(Instant at, String agent, String message) {}