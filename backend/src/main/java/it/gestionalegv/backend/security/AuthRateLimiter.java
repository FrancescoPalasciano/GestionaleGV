package it.gestionalegv.backend.security;

import it.gestionalegv.backend.exception.TooManyAttemptsException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Limita i tentativi di accesso (indovinare le password) e le registrazioni in serie.
 * Contatori in memoria: valgono per la singola istanza del backend e si azzerano al riavvio.
 */
@Component
public class AuthRateLimiter {

    static final int MAX_PER_EMAIL_AND_IP = 8;
    // Soglie più alte: fermano gli attacchi da molti IP o su molti account senza bloccare facilmente il titolare
    static final int MAX_PER_EMAIL = 50;
    static final int MAX_PER_IP = 50;
    static final int MAX_REGISTRATIONS_PER_IP = 10;
    private static final Duration LOGIN_WINDOW = Duration.ofMinutes(15);
    private static final Duration REGISTRATION_WINDOW = Duration.ofHours(1);

    private record Window(int count, long expiresAt) {
    }

    private final Map<String, Window> windows = new ConcurrentHashMap<>();
    private final Clock clock;

    @Autowired
    public AuthRateLimiter() {
        this(Clock.systemUTC());
    }

    AuthRateLimiter(Clock clock) {
        this.clock = clock;
    }

    /** Da chiamare prima di verificare la password: conta subito il tentativo, così valgono anche quelli in parallelo. */
    public void beforeLogin(String email, String ip) {
        acquire(pairKey(email, ip), MAX_PER_EMAIL_AND_IP, LOGIN_WINDOW);
        acquire(ipKey(ip), MAX_PER_IP, LOGIN_WINDOW);
        acquire(emailKey(email), MAX_PER_EMAIL, LOGIN_WINDOW);
    }

    /** Un accesso riuscito non deve consumare tentativi. */
    public void loginSucceeded(String email, String ip) {
        windows.remove(pairKey(email, ip));
        for (String key : List.of(ipKey(ip), emailKey(email))) {
            windows.computeIfPresent(key, (k, w) -> w.count() <= 1 ? null : new Window(w.count() - 1, w.expiresAt()));
        }
    }

    public void beforeRegistration(String ip) {
        acquire("register|" + ip, MAX_REGISTRATIONS_PER_IP, REGISTRATION_WINDOW);
    }

    private void acquire(String key, int max, Duration duration) {
        long now = clock.millis();
        Window updated = windows.compute(key, (k, w) -> w == null || w.expiresAt() <= now
                ? new Window(1, now + duration.toMillis())
                : new Window(Math.min(w.count() + 1, max + 1), w.expiresAt()));
        if (updated.count() > max) {
            throw new TooManyAttemptsException(Math.max(1, (updated.expiresAt() - now) / 1000));
        }
    }

    @Scheduled(fixedDelay = 600_000)
    void removeExpired() {
        long now = clock.millis();
        windows.values().removeIf(w -> w.expiresAt() <= now);
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static String pairKey(String email, String ip) {
        return "pair|" + ip + "|" + normalize(email);
    }

    private static String ipKey(String ip) {
        return "ip|" + ip;
    }

    private static String emailKey(String email) {
        return "email|" + normalize(email);
    }
}
