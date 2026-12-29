package it.gestionalegv.backend.security;

import it.gestionalegv.backend.exception.TooManyAttemptsException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthRateLimiterTest {

    private static final Instant START = Instant.parse("2026-12-01T10:00:00Z");
    private final Clock clock = mock(Clock.class);
    private final AuthRateLimiter limiter = new AuthRateLimiter(clock);

    AuthRateLimiterTest() {
        when(clock.getZone()).thenReturn(ZoneOffset.UTC);
        when(clock.millis()).thenReturn(START.toEpochMilli());
    }

    @Test
    void blocksRepeatedFailuresAndUnlocksAfterTheWindow() {
        for (int i = 0; i < AuthRateLimiter.MAX_PER_EMAIL_AND_IP; i++) limiter.beforeLogin("a@example.test", "1.1.1.1");
        assertThrows(TooManyAttemptsException.class, () -> limiter.beforeLogin(" A@example.test", "1.1.1.1"));
        // Il titolare da un'altra rete continua a entrare
        assertDoesNotThrow(() -> limiter.beforeLogin("a@example.test", "2.2.2.2"));

        when(clock.millis()).thenReturn(START.plus(Duration.ofMinutes(16)).toEpochMilli());
        assertDoesNotThrow(() -> limiter.beforeLogin("a@example.test", "1.1.1.1"));
    }

    @Test
    void successfulLoginsNeverConsumeAttempts() {
        for (int i = 0; i < 200; i++) {
            limiter.beforeLogin("a@example.test", "1.1.1.1");
            limiter.loginSucceeded("a@example.test", "1.1.1.1");
        }
    }

    @Test
    void blocksOneAddressTryingManyAccounts() {
        for (int i = 0; i < AuthRateLimiter.MAX_PER_IP; i++) limiter.beforeLogin("user" + i + "@example.test", "1.1.1.1");
        assertThrows(TooManyAttemptsException.class, () -> limiter.beforeLogin("altro@example.test", "1.1.1.1"));
    }
}
