package com.itdesk.logic;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * A clock whose time can be set. Used by the tests (to check SLA and reopen windows at exact
 * boundary times) and by the demo-data seeder (to create tokens "in the past").
 */
public class MutableClock extends Clock {
    private final ZoneId zone;
    private Instant instant;

    public MutableClock(LocalDateTime start) {
        this.zone = ZoneId.systemDefault();
        set(start);
    }

    public void set(LocalDateTime time) { this.instant = time.atZone(zone).toInstant(); }

    public void advanceHours(long hours) { this.instant = instant.plusSeconds(hours * 3600); }

    @Override
    public ZoneId getZone() { return zone; }

    @Override
    public Clock withZone(ZoneId zone) { return this; }

    @Override
    public Instant instant() { return instant; }
}
