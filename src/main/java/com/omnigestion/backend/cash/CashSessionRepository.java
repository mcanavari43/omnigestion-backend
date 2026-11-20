package com.omnigestion.backend.cash;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CashSessionRepository extends JpaRepository<CashSession, Long> {

    Optional<CashSession> findFirstByUserIdAndStatus(Long userId, String status);

    // Locks the open session row until the surrounding transaction ends, so a sale and the close
    // of the same register are serialized; use only in write paths.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM CashSession c WHERE c.user.id = :userId AND c.status = 'open'")
    Optional<CashSession> findOpenForUpdateByUserId(@Param("userId") Long userId);

    List<CashSession> findAllByOrderByOpenedAtDesc();
}
