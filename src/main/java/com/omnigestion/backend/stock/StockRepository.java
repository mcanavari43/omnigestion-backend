package com.omnigestion.backend.stock;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface StockRepository extends JpaRepository<Stock, Long> {
    Optional<Stock> findByProductId(Long productId);

    List<Stock> findByCurrentQuantityLessThanEqual(Integer minimumQuantity);

    @Query
    ("SELECT s FROM Stock s WHERE s.currentQuantity <= s.minimumQuantity")
    List<Stock> findLowStock();

}
