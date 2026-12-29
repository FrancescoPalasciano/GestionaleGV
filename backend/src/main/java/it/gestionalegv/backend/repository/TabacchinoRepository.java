package it.gestionalegv.backend.repository;

import it.gestionalegv.backend.model.Tabacchino;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;

import java.util.Optional;

@Repository
public interface TabacchinoRepository extends JpaRepository<Tabacchino, Long> {

    Optional<Tabacchino> findByEmail(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Tabacchino t where t.id = :id")
    Optional<Tabacchino> findByIdForUpdate(@Param("id") Long id);

    boolean existsByEmail(String email);
}
