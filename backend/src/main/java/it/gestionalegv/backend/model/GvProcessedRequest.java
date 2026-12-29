package it.gestionalegv.backend.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Operazione già registrata, identificata dalla chiave generata dal client.
 * Permette di reinviare una richiesta dopo un errore di rete senza duplicare vendite, vincite o forniture.
 */
@Entity
@Table(name = "gv_processed_request", uniqueConstraints = {
    @UniqueConstraint(name = "uk_tabacchino_request_key", columnNames = {"tabacchino_id", "request_key"})
})
public class GvProcessedRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tabacchino_id", nullable = false)
    private Long tabacchinoId;

    @Column(name = "request_key", nullable = false, length = 64)
    private String requestKey;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected GvProcessedRequest() {
    }

    public GvProcessedRequest(Long tabacchinoId, String requestKey, LocalDateTime createdAt) {
        this.tabacchinoId = tabacchinoId;
        this.requestKey = requestKey;
        this.createdAt = createdAt;
    }

    public String getRequestKey() {
        return requestKey;
    }
}
