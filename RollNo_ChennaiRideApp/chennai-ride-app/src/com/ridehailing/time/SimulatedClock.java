package com.ridehailing.time;

import java.time.LocalDateTime;

public final class SimulatedClock {
    private LocalDateTime now = LocalDateTime.of(2026, 6, 1, 8, 30);
    public LocalDateTime now() {
        return now;
    }
    public void advance(long minutes) {
        until(now.plusMinutes(minutes));
    }
    public void until(LocalDateTime t) {
        if (t.isBefore(now))
            throw new IllegalArgumentException("Cannot reverse time");
        now = t;
    }
}
