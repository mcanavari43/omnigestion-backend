package com.omnigestion.backend.pos;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SaleRepository extends JpaRepository<Sale, Long> {
    List<Sale> findByCashSessionId(Long cashSessionId);
}
