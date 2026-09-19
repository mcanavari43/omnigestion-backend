package com.omnigestion.backend.stock;

import com.omnigestion.backend.product.Product;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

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

    public List<StockDTO> listStock() {
        return stockRepository.findAll().stream()
                .filter(stock -> stock.getProduct().getActive())
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public StockDTO adjustStock(Long productId, String type, Integer quantity, String reason) {
        Stock stock = stockRepository.findByProductId(productId)
            .orElseThrow(() -> new IllegalArgumentException("Stock no encontrado para ese producto"));

            if (type.equals("in")) {
                stock.setCurrentQuantity(stock.getCurrentQuantity() + quantity);
            } else if (type.equals("out")) {
                stock.setCurrentQuantity(stock.getCurrentQuantity() - quantity);
            }

            Stock saved = stockRepository.save(stock);

            StockMovement movement = new StockMovement();
            movement.setProduct(stock.getProduct());
            movement.setType(type);
            movement.setQuantity(quantity);
            movement.setReason(reason);
            stockMovementRepository.save(movement);

            return toDTO(saved);
        }

        public List<StockDTO> listLowStock() {
        return stockRepository.findLowStock().stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
        }

        public StockDTO setMinimumQuantity(Long productId, Integer minimumQuantity) {
            Stock stock = stockRepository.findByProductId(productId)
                    .orElseThrow(() -> new IllegalArgumentException("Stock no encontrado para ese producto"));

            stock.setMinimumQuantity(minimumQuantity);
            Stock saved = stockRepository.save(stock);

            return toDTO(saved);
        }

        public boolean checkAvailability(Long productId, Integer quantity) {
            Stock stock = stockRepository.findByProductId(productId)
                    .orElseThrow(() -> new IllegalArgumentException("Stock no encontrado para ese producto"));

            return stock.getCurrentQuantity() >= quantity;
        }

        public int getAvailableQuantity(Long productId) {
            return stockRepository.findByProductId(productId)
                .map(Stock::getCurrentQuantity)
                .orElse(0);
        }

        private StockDTO toDTO (Stock stock){

            StockDTO dto = new StockDTO();
            dto.setId(stock.getId());
            dto.setProductId(stock.getProduct().getId());
            dto.setProductName(stock.getProduct().getName());
            dto.setProductImage(stock.getProduct().getImage());
            dto.setCurrentQuantity(stock.getCurrentQuantity());
            dto.setMinimumQuantity(stock.getMinimumQuantity());

        return dto;
    }

    }



