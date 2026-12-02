package com.laith.docutrace.oncall;

import java.time.Instant;

public record Alert(String service, String check, String symptom, String source, Instant receivedAt) {}