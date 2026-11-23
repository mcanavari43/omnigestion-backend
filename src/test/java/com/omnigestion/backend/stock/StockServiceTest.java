package com.omnigestion.backend.stock;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import com.omnigestion.backend.product.Product;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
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
        // Arrange
        Stock stock = new Stock();
        stock.setCurrentQuantity(50);
        when(stockRepository.findByProductId(1L)).thenReturn(Optional.of(stock));

        // Act
        boolean available = stockService.checkAvailability(1L, 30);

        // Assert
        assertTrue(available);
    }

    @Test
    void shouldReturnFalseWhenStockIsInsufficient() {
        // Arrange
        Stock stock = new Stock();
        stock.setCurrentQuantity(10);
        when(stockRepository.findByProductId(1L)).thenReturn(Optional.of(stock));

        // Act
        boolean available = stockService.checkAvailability(1L, 30);

        // Assert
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
        // Act
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> stockService.adjustStock(1L, "xyz", 5, "ajuste"));

        // Assert
        assertEquals("Tipo de movimiento inválido", ex.getMessage());
        verifyNoInteractions(stockRepository, stockMovementRepository);
    }

    @Test
    void shouldRejectZeroQuantity() {
        // Act
        IllegalArgumentException zero = assertThrows(IllegalArgumentException.class,
                () -> stockService.adjustStock(1L, "in", 0, "ajuste"));

        // Assert
        assertEquals("La cantidad debe ser mayor a cero", zero.getMessage());
        verifyNoInteractions(stockRepository, stockMovementRepository);
    }

    @Test
    void shouldRejectNegativeQuantity() {
        // Act
        IllegalArgumentException negative = assertThrows(IllegalArgumentException.class,
                () -> stockService.adjustStock(1L, "out", -2, "ajuste"));

        // Assert
        assertEquals("La cantidad debe ser mayor a cero", negative.getMessage());
        verifyNoInteractions(stockRepository, stockMovementRepository);
    }

    @Test
    void shouldRejectOutBeyondCurrentStockAndSaveNothing() {
        // Arrange
        Stock stock = stockWith(3);
        when(stockRepository.findForUpdateByProductId(1L)).thenReturn(Optional.of(stock));

        // Act
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> stockService.adjustStock(1L, "out", 4, "ajuste"));

        // Assert
        assertEquals("Stock insuficiente para registrar la salida", ex.getMessage());
        assertEquals(3, stock.getCurrentQuantity());
        verify(stockRepository, never()).save(any());
        verify(stockMovementRepository, never()).save(any());
    }

    @Test
    void shouldIncreaseStockAndRecordMovementOnIn() {
        // Arrange
        Stock stock = stockWith(3);
        when(stockRepository.findForUpdateByProductId(1L)).thenReturn(Optional.of(stock));
        when(stockRepository.save(stock)).thenReturn(stock);

        // Act
        StockDTO result = stockService.adjustStock(1L, "in", 5, "compra");

        // Assert
        assertEquals(8, result.getCurrentQuantity());
        verify(stockMovementRepository).save(any(StockMovement.class));
    }

    @Test
    void shouldDecreaseStockAndRecordMovementOnOut() {
        // Arrange
        Stock stock = stockWith(3);
        when(stockRepository.findForUpdateByProductId(1L)).thenReturn(Optional.of(stock));
        when(stockRepository.save(stock)).thenReturn(stock);

        // Act
        StockDTO result = stockService.adjustStock(1L, "out", 3, "venta");

        // Assert
        assertEquals(0, result.getCurrentQuantity());
        verify(stockMovementRepository).save(any(StockMovement.class));
    }

    @Test
    void shouldRejectNegativeMinimum() {
        // Act
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> stockService.setMinimumQuantity(1L, -1));

        // Assert
        assertEquals("El stock mínimo debe ser un número entero mayor o igual a cero", ex.getMessage());
        verify(stockRepository, never()).save(any());
    }

    @Test
    void shouldAcceptZeroMinimum() {
        // Arrange
        Stock stock = stockWith(3);
        stock.setMinimumQuantity(5);
        when(stockRepository.findByProductId(1L)).thenReturn(Optional.of(stock));
        when(stockRepository.save(stock)).thenReturn(stock);

        // Act
        StockDTO result = stockService.setMinimumQuantity(1L, 0);

        // Assert
        assertEquals(0, result.getMinimumQuantity());
        verify(stockRepository).save(stock);
    }

    @Test
    void movementsShouldMapTheRepositoryOrder() {
        // Arrange
        StockMovement movement = new StockMovement();
        movement.setDate(LocalDateTime.of(2026, 9, 7, 10, 30));
        movement.setType("in");
        movement.setQuantity(12);
        movement.setReason("Compra a proveedor");
        when(stockMovementRepository.findByProductIdOrderByDateDesc(1L)).thenReturn(List.of(movement));

        // Act
        List<StockMovementDTO> result = stockService.listMovements(1L);

        // Assert
        assertEquals(1, result.size());
        assertEquals("2026-09-07T10:30", result.get(0).getDate());
        assertEquals("in", result.get(0).getType());
        assertEquals(12, result.get(0).getQuantity());
        assertEquals("Compra a proveedor", result.get(0).getReason());
    }

}
