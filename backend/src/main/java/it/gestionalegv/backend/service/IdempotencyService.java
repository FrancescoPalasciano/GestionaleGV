package it.gestionalegv.backend.service;

import it.gestionalegv.backend.exception.InvalidRequestException;
import it.gestionalegv.backend.model.GvProcessedRequest;
import it.gestionalegv.backend.repository.GvProcessedRequestRepository;
import it.gestionalegv.backend.repository.TabacchinoRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.function.Supplier;
import java.util.regex.Pattern;

/**
 * Esegue un'operazione una sola volta per chiave. La chiave viene salvata nella stessa transazione
 * dell'operazione: se questa fallisce sparisce anche la chiave e il client può riprovare.
 */
@Service
public class IdempotencyService {

    private static final Pattern KEY_FORMAT = Pattern.compile("^[A-Za-z0-9-]{8,64}$");
    private static final int RETENTION_DAYS = 7;

    public record Outcome<T>(boolean alreadyApplied, T result) {
    }

    private final GvProcessedRequestRepository processedRequests;
    private final TabacchinoRepository tabacchinoRepository;

    public IdempotencyService(GvProcessedRequestRepository processedRequests, TabacchinoRepository tabacchinoRepository) {
        this.processedRequests = processedRequests;
        this.tabacchinoRepository = tabacchinoRepository;
    }

    @Transactional
    public <T> Outcome<T> runOnce(Long tabacchinoId, String key, Supplier<T> operation) {
        if (key == null) {
            return new Outcome<>(false, operation.get());
        }
        if (!KEY_FORMAT.matcher(key).matches()) {
            throw new InvalidRequestException("Idempotency-Key non valida");
        }
        // Il blocco fa attendere un reinvio finché la prima richiesta, magari ancora in corso, non è conclusa
        tabacchinoRepository.findByIdForUpdate(tabacchinoId);
        if (processedRequests.existsByTabacchinoIdAndRequestKey(tabacchinoId, key)) {
            return new Outcome<>(true, null);
        }
        processedRequests.save(new GvProcessedRequest(tabacchinoId, key, LocalDateTime.now()));
        return new Outcome<>(false, operation.get());
    }

    @Scheduled(cron = "0 17 4 * * *")
    @Transactional
    public void deleteOldKeys() {
        processedRequests.deleteOlderThan(LocalDateTime.now().minusDays(RETENTION_DAYS));
    }
}
