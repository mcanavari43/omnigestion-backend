package com.omnigestion.backend.stock;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import com.omnigestion.backend.product.Product;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StockServiceTest {

    @Mock
    private StockRepository stockRepository;

    @Mock
    private StockMovementRepository stockMovementRepository;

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

    private Stock stockWith(int quantity) {
        Product product = new Product();
        product.setId(1L);
        Stock stock = new Stock();
        stock.setProduct(product);
        stock.setCurrentQuantity(quantity);
        return stock;
    }

    @Test
    void shouldRejectInvalidMovementType() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> stockService.adjustStock(1L, "xyz", 5, "ajuste"));

        assertEquals("Tipo de movimiento inválido", ex.getMessage());
        verifyNoInteractions(stockRepository, stockMovementRepository);
    }

    @Test
    void shouldRejectZeroOrNegativeQuantity() {
        IllegalArgumentException zero = assertThrows(IllegalArgumentException.class,
                () -> stockService.adjustStock(1L, "in", 0, "ajuste"));
        IllegalArgumentException negative = assertThrows(IllegalArgumentException.class,
                () -> stockService.adjustStock(1L, "out", -2, "ajuste"));

        assertEquals("La cantidad debe ser mayor a cero", zero.getMessage());
        assertEquals("La cantidad debe ser mayor a cero", negative.getMessage());
        verifyNoInteractions(stockRepository, stockMovementRepository);
    }

    @Test
    void shouldRejectOutBeyondCurrentStockAndSaveNothing() {
        Stock stock = stockWith(3);
        when(stockRepository.findForUpdateByProductId(1L)).thenReturn(Optional.of(stock));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> stockService.adjustStock(1L, "out", 4, "ajuste"));

        assertEquals("Stock insuficiente para registrar la salida", ex.getMessage());
        assertEquals(3, stock.getCurrentQuantity());
        verify(stockRepository, never()).save(any());
        verify(stockMovementRepository, never()).save(any());
    }

    @Test
    void shouldIncreaseStockAndRecordMovementOnIn() {
        Stock stock = stockWith(3);
        when(stockRepository.findForUpdateByProductId(1L)).thenReturn(Optional.of(stock));
        when(stockRepository.save(stock)).thenReturn(stock);

        StockDTO result = stockService.adjustStock(1L, "in", 5, "compra");

        assertEquals(8, result.getCurrentQuantity());
        verify(stockMovementRepository).save(any(StockMovement.class));
    }

    @Test
    void shouldDecreaseStockAndRecordMovementOnOut() {
        Stock stock = stockWith(3);
        when(stockRepository.findForUpdateByProductId(1L)).thenReturn(Optional.of(stock));
        when(stockRepository.save(stock)).thenReturn(stock);

        StockDTO result = stockService.adjustStock(1L, "out", 3, "venta");

        assertEquals(0, result.getCurrentQuantity());
        verify(stockMovementRepository).save(any(StockMovement.class));
    }

}
