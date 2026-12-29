package it.gestionalegv.backend.service;

import it.gestionalegv.backend.exception.InvalidRequestException;
import it.gestionalegv.backend.repository.GvProcessedRequestRepository;
import it.gestionalegv.backend.repository.TabacchinoRepository;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class IdempotencyServiceTest {

    private final GvProcessedRequestRepository repository = mock(GvProcessedRequestRepository.class);
    private final IdempotencyService service = new IdempotencyService(repository, mock(TabacchinoRepository.class));

    @Test
    void aRepeatedKeyDoesNotRunTheOperationAgain() {
        AtomicInteger runs = new AtomicInteger();
        when(repository.existsByTabacchinoIdAndRequestKey(1L, "chiave-0001")).thenReturn(false, true);

        assertEquals(1, service.runOnce(1L, "chiave-0001", runs::incrementAndGet).result());
        assertTrue(service.runOnce(1L, "chiave-0001", runs::incrementAndGet).alreadyApplied());
        assertEquals(1, runs.get());
    }

    @Test
    void malformedKeysAreRejected() {
        assertThrows(InvalidRequestException.class, () -> service.runOnce(1L, "a b", () -> 1));
    }
}
