package com.badmintonhub.config;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;

class InMemoryLoginAttemptStoreTest {

    private static final Duration WINDOW = Duration.ofMinutes(15);

    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-03T10:00:00Z"));
    private final InMemoryLoginAttemptStore store = new InMemoryLoginAttemptStore(clock);

    @Test
    void countsFailuresPerKey() {
        store.recordFailure("username:admin", WINDOW);
        store.recordFailure("username:admin", WINDOW);
        store.recordFailure("username:other", WINDOW);

        assertEquals(2, store.failureCount("username:admin"));
        assertEquals(1, store.failureCount("username:other"));
        assertEquals(0, store.failureCount("username:nobody"));
    }

    @Test
    void windowStartsAtFirstFailureAndIsNotExtended() {
        store.recordFailure("ip:1.2.3.4", WINDOW);
        clock.advance(Duration.ofMinutes(10));
        store.recordFailure("ip:1.2.3.4", WINDOW);

        assertEquals(Duration.ofMinutes(5), store.timeUntilReset("ip:1.2.3.4"));
    }

    @Test
    void failuresAreForgottenWhenWindowEnds() {
        store.recordFailure("username:admin", WINDOW);
        clock.advance(WINDOW);

        assertEquals(0, store.failureCount("username:admin"));
        assertEquals(Duration.ZERO, store.timeUntilReset("username:admin"));
        assertEquals(1, store.recordFailure("username:admin", WINDOW));
    }

    @Test
    void resetForgetsFailures() {
        store.recordFailure("username:admin", WINDOW);

        store.reset("username:admin");

        assertEquals(0, store.failureCount("username:admin"));
    }

    private static final class MutableClock extends Clock {

        private Instant now;

        private MutableClock(final Instant start) {
            this.now = start;
        }

        void advance(final Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(final ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
