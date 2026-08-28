package com.omnigestion.backend.stock;

import com.omnigestion.backend.product.Product;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class StockService {
    @Autowired
    private StockRepository stockRepository;

    @Autowired
    private StockMovementRepository stockMovementRepository;

    public void createInitialStock(Product product, Integer initialQuantity) {
        Stock stock = new Stock();
        stock.setProduct(product);
        stock.setCurrentQuantity(initialQuantity != null ? initialQuantity : 0);
        stock.setMinimumQuantity(0);
        stockRepository.save(stock);
    }
}
