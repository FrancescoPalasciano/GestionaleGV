package it.gestionalegv.backend.exception;

/** Troppi tentativi di accesso o registrazione: risposta 429 con Retry-After. */
public class TooManyAttemptsException extends RuntimeException {

    private final long retryAfterSeconds;

    public TooManyAttemptsException(long retryAfterSeconds) {
        super("Troppi tentativi. Riprova tra " + Math.max(1, (retryAfterSeconds + 59) / 60) + " minuti");
        this.retryAfterSeconds = retryAfterSeconds;
    }

    public long getRetryAfterSeconds() {
        return retryAfterSeconds;
    }
}
