package com.omnigestion.backend.product;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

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

}