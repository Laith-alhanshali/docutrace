package com.laith.docutrace.oncall;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

@Component
public class OnCallClock {

    private final Duration minute;   // how long one on-call minute lasts

    public OnCallClock(@Value("${docutrace.oncall.minute}") Duration minute) {
        this.minute = minute;
    }

    public Duration minute() {
        return minute;
    }

    /** How many on-call minutes have passed since the given moment. */
    public long minutesSince(Instant start) {
        Duration elapsed = Duration.between(start, Instant.now());
        return elapsed.toMillis() / minute.toMillis();
    }
}