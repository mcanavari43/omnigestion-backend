package com.omnigestion.backend.product;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private PriceHistoryRepository priceHistoryRepository;

    @InjectMocks
    private ProductService productService;

    @Test
    void shouldRejectDuplicateExternalCode() {
        // Arrange
        ProductDTO dto = new ProductDTO();
        dto.setExternalCode("BIS-003");
        dto.setName("Bisagra 3\"");
        when(productRepository.existsByExternalCode("BIS-003")).thenReturn(true);

        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> {
            productService.createProduct(dto);
        });
    }

    @Test
    void costPriceChangeShouldBeRecordedAsCostPrice() {
        // Arrange
        Product product = product(1L, 100.0, 60.0);
        ProductDTO dto = new ProductDTO();
        dto.setName("Bisagra");
        dto.setSalePrice(100.0);
        dto.setCostPrice(70.0);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productRepository.save(product)).thenReturn(product);

        // Act
        productService.updateProduct(1L, dto);

        // Assert
        ArgumentCaptor<PriceHistory> captor = ArgumentCaptor.forClass(PriceHistory.class);
        verify(priceHistoryRepository).save(captor.capture());
        assertEquals("cost_price", captor.getValue().getType());
        assertEquals(60.0, captor.getValue().getPreviousValue());
        assertEquals(70.0, captor.getValue().getNewValue());
    }

    @Test
    void deleteWithReasonShouldDeactivateProduct() {
        // Arrange
        Product product = product(1L, 100.0, 60.0);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        // Act
        productService.deleteProduct(1L, "Discontinuado");

        // Assert
        verify(productRepository).save(product);
        assertFalse(product.getActive());
        assertEquals("Discontinuado", product.getDeletionReason());
    }

    @Test
    void deleteWithBlankReasonShouldFail() {
        // Act
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> productService.deleteProduct(1L, "  "));

        // Assert
        assertEquals("Debe indicar el motivo de la eliminación", ex.getMessage());
        verify(productRepository, never()).save(any());
    }

    @Test
    void priceHistoryShouldHideCostPriceWhenNotAllowed() {
        // Arrange
        when(priceHistoryRepository.findByProductIdOrderByDateDesc(1L))
                .thenReturn(List.of(priceChange("cost_price", 60.0, 70.0), priceChange("sale_price", 100.0, 120.0)));

        // Act
        List<PriceHistoryDTO> result = productService.getPriceHistory(1L, false);

        // Assert
        assertEquals(1, result.size());
        assertEquals("sale_price", result.get(0).getType());
        assertEquals(100.0, result.get(0).getPreviousValue());
        assertEquals(120.0, result.get(0).getNewValue());
    }

    @Test
    void priceHistoryShouldIncludeCostPriceWhenAllowed() {
        // Arrange
        when(priceHistoryRepository.findByProductIdOrderByDateDesc(1L))
                .thenReturn(List.of(priceChange("cost_price", 60.0, 70.0), priceChange("sale_price", 100.0, 120.0)));

        // Act
        List<PriceHistoryDTO> result = productService.getPriceHistory(1L, true);

        // Assert
        assertEquals(List.of("cost_price", "sale_price"), result.stream().map(PriceHistoryDTO::getType).toList());
    }

    @Test
    void listShouldHideCostPriceWhenNotAllowed() {
        // Arrange
        when(productRepository.findAll()).thenReturn(List.of(product(1L, 100.0, 60.0)));

        // Act
        List<ProductDTO> result = productService.listActiveProducts(null, false);

        // Assert
        assertNull(result.get(0).getCostPrice());
        assertEquals(100.0, result.get(0).getSalePrice());
    }

    @Test
    void listShouldIncludeCostPriceWhenAllowed() {
        // Arrange
        when(productRepository.findAll()).thenReturn(List.of(product(1L, 100.0, 60.0)));

        // Act
        List<ProductDTO> result = productService.listActiveProducts(null, true);

        // Assert
        assertEquals(60.0, result.get(0).getCostPrice());
    }

    private PriceHistory priceChange(String type, Double previousValue, Double newValue) {
        PriceHistory history = new PriceHistory();
        history.setType(type);
        history.setPreviousValue(previousValue);
        history.setNewValue(newValue);
        return history;
    }

    private Product product(Long id, Double salePrice, Double costPrice) {
        Product product = new Product();
        product.setId(id);
        product.setName("bisagra");
        product.setSalePrice(salePrice);
        product.setCostPrice(costPrice);
        product.setActive(true);
        return product;
    }

}