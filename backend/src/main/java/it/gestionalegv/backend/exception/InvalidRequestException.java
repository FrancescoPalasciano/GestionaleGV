package it.gestionalegv.backend.exception;

/** Richiesta con valori non accettabili: risposta 400 con il messaggio indicato. */
public class InvalidRequestException extends RuntimeException {

    public InvalidRequestException(String message) {
        super(message);
    }
}
