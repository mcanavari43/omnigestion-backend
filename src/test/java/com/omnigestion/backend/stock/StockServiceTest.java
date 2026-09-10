package com.omnigestion.backend.stock;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StockServiceTest {

    @Mock
    private StockRepository stockRepository;

    @InjectMocks
    private StockService stockService;

    @Test
    void shouldReturnTrueWhenStockIsSufficient() {
        Stock stock = new Stock();
        stock.setCurrentQuantity(50);

        when(stockRepository.findByProductId(1L)).thenReturn(Optional.of(stock));

        boolean available = stockService.checkAvailability(1L, 30);

        assertTrue(available);
    }

    @Test
    void shouldReturnFalseWhenStockIsInsufficient() {
        Stock stock = new Stock();
        stock.setCurrentQuantity(10);

        when(stockRepository.findByProductId(1L)).thenReturn(Optional.of(stock));

        boolean available = stockService.checkAvailability(1L, 30);

        assertFalse(available);
    }

}