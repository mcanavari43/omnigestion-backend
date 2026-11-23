package com.omnigestion.backend.stock;

import com.omnigestion.backend.product.Product;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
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

    @Transactional
    public StockDTO adjustStock(Long productId, String type, Integer quantity, String reason) {
        if (!"in".equals(type) && !"out".equals(type)) {
            throw new IllegalArgumentException("Tipo de movimiento inválido");
        }
        if (quantity == null || quantity <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor a cero");
        }

        Stock stock = stockRepository.findForUpdateByProductId(productId)
            .orElseThrow(() -> new IllegalArgumentException("Stock no encontrado para ese producto"));

            if ("in".equals(type)) {
                stock.setCurrentQuantity(stock.getCurrentQuantity() + quantity);
            } else {
                if (stock.getCurrentQuantity() < quantity) {
                    throw new IllegalArgumentException("Stock insuficiente para registrar la salida");
                }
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
            if (minimumQuantity == null || minimumQuantity < 0) {
                throw new IllegalArgumentException("El stock mínimo debe ser un número entero mayor o igual a cero");
            }

            Stock stock = stockRepository.findByProductId(productId)
                    .orElseThrow(() -> new IllegalArgumentException("Stock no encontrado para ese producto"));

            stock.setMinimumQuantity(minimumQuantity);
            Stock saved = stockRepository.save(stock);

            return toDTO(saved);
        }

        // Movement history of a product, newest first (RF-13).
        public List<StockMovementDTO> listMovements(Long productId) {
            return stockMovementRepository.findByProductIdOrderByDateDesc(productId).stream()
                    .map(this::toMovementDTO)
                    .collect(Collectors.toList());
        }

        public boolean checkAvailability(Long productId, Integer quantity) {
            Stock stock = stockRepository.findByProductId(productId)
                    .orElseThrow(() -> new IllegalArgumentException("Stock no encontrado para ese producto"));

            return stock.getCurrentQuantity() >= quantity;
        }

        // Locks the stock rows in the given order; callers pass ids sorted ascending.
        @Transactional
        public void lockStock(Collection<Long> productIds) {
            for (Long productId : productIds) {
                stockRepository.findForUpdateByProductId(productId);
            }
        }

        // Locks the stock row: call only inside a write transaction (createSale, markAsDelivered).
        public int getAvailableQuantity(Long productId) {
            return stockRepository.findForUpdateByProductId(productId)
                .map(Stock::getCurrentQuantity)
                .orElse(0);
        }

        private StockMovementDTO toMovementDTO(StockMovement movement) {
            StockMovementDTO dto = new StockMovementDTO();
            dto.setDate(movement.getDate().toString());
            dto.setType(movement.getType());
            dto.setQuantity(movement.getQuantity());
            dto.setReason(movement.getReason());
            return dto;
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



