package com.omnigestion.backend.product;

import com.omnigestion.backend.ForbiddenException;
import com.omnigestion.backend.user.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductControllerTest {

    @Mock
    private ProductService productService;

    @Mock
    private UserService userService;

    @InjectMocks
    private ProductController productController;

    @Test
    void priceHistoryWithoutProductViewShouldBeForbidden() {
        // Arrange
        MockHttpServletRequest request = requestFrom(2L);
        when(userService.hasPermission(2L, "product.view")).thenReturn(false);

        // Act
        assertThrows(ForbiddenException.class, () -> productController.getPriceHistory(1L, request));

        // Assert
        verify(productService, never()).getPriceHistory(anyLong(), anyBoolean());
    }

    @Test
    void priceHistoryWithoutProductEditShouldExcludeCostPrice() {
        // Arrange
        MockHttpServletRequest request = requestFrom(2L);
        when(userService.hasPermission(2L, "product.view")).thenReturn(true);
        when(userService.hasPermission(2L, "product.edit")).thenReturn(false);
        when(productService.getPriceHistory(1L, false)).thenReturn(List.of());

        // Act
        productController.getPriceHistory(1L, request);

        // Assert
        verify(productService).getPriceHistory(1L, false);
    }

    @Test
    void listWithoutProductEditShouldExcludeCostPrice() {
        // Arrange
        MockHttpServletRequest request = requestFrom(2L);
        when(userService.hasPermission(2L, "product.view")).thenReturn(true);
        when(userService.hasPermission(2L, "product.edit")).thenReturn(false);
        when(productService.listActiveProducts(null, false)).thenReturn(List.of());

        // Act
        productController.getAllProducts(null, request);

        // Assert
        verify(productService).listActiveProducts(null, false);
    }

    @Test
    void listWithProductEditShouldIncludeCostPrice() {
        // Arrange
        MockHttpServletRequest request = requestFrom(1L);
        when(userService.hasPermission(1L, "product.view")).thenReturn(true);
        when(userService.hasPermission(1L, "product.edit")).thenReturn(true);
        when(productService.listActiveProducts(null, true)).thenReturn(List.of());

        // Act
        productController.getAllProducts(null, request);

        // Assert
        verify(productService).listActiveProducts(null, true);
    }

    private MockHttpServletRequest requestFrom(Long userId) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/products/1/price-history");
        request.setAttribute("userId", userId);
        return request;
    }
}
