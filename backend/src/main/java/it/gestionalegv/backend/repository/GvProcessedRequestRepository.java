package it.gestionalegv.backend.repository;

import it.gestionalegv.backend.model.GvProcessedRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
public interface GvProcessedRequestRepository extends JpaRepository<GvProcessedRequest, Long> {

    boolean existsByTabacchinoIdAndRequestKey(Long tabacchinoId, String requestKey);

    @Modifying
    @Query("delete from GvProcessedRequest r where r.createdAt < :limit")
    int deleteOlderThan(@Param("limit") LocalDateTime limit);
}
