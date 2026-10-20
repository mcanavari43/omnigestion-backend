package com.omnigestion.backend.stock;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface StockRepository extends JpaRepository<Stock, Long> {
    Optional<Stock> findByProductId(Long productId);

    // Locks the stock row until the surrounding transaction ends; use only in write paths.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Stock> findForUpdateByProductId(Long productId);

    List<Stock> findByCurrentQuantityLessThanEqual(Integer minimumQuantity);

    @Query
    ("SELECT s FROM Stock s WHERE s.currentQuantity <= s.minimumQuantity")
    List<Stock> findLowStock();

}
