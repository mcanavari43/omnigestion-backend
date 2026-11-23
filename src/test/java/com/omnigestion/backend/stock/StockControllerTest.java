package com.omnigestion.backend.stock;

import com.omnigestion.backend.ForbiddenException;
import com.omnigestion.backend.user.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StockControllerTest {

    @Mock
    private StockService stockService;

    @Mock
    private UserService userService;

    @InjectMocks
    private StockController stockController;

    @Test
    void listStockWithoutProductViewShouldBeForbidden() {
        // Arrange
        MockHttpServletRequest request = requestFrom(2L);
        when(userService.hasPermission(2L, "product.view")).thenReturn(false);

        // Act
        assertThrows(ForbiddenException.class, () -> stockController.getAllStock(request));

        // Assert
        verify(stockService, never()).listStock();
    }

    @Test
    void listStockWithProductViewShouldSucceed() {
        // Arrange
        MockHttpServletRequest request = requestFrom(2L);
        when(userService.hasPermission(2L, "product.view")).thenReturn(true);
        when(stockService.listStock()).thenReturn(List.of());

        // Act
        List<StockDTO> result = stockController.getAllStock(request);

        // Assert
        assertEquals(List.of(), result);
    }

    @Test
    void adjustStockWithoutStockAdjustShouldBeForbidden() {
        // Arrange
        MockHttpServletRequest request = requestFrom(2L);
        when(userService.hasPermission(2L, "stock.adjust")).thenReturn(false);

        // Act
        assertThrows(ForbiddenException.class,
                () -> stockController.adjustStock(1L, "IN", 5, "reason", request));

        // Assert
        verify(stockService, never()).adjustStock(anyLong(), anyString(), anyInt(), anyString());
    }

    @Test
    void setMinimumByEmployeeShouldBeForbidden() {
        // Arrange
        MockHttpServletRequest request = requestFrom(2L);
        when(userService.isOwner(2L)).thenReturn(false);

        // Act
        assertThrows(ForbiddenException.class, () -> stockController.setMinimumQuantity(1L, 3, request));

        // Assert
        verify(stockService, never()).setMinimumQuantity(anyLong(), anyInt());
    }

    @Test
    void employeeShouldBeAbleToReceiveGoods() {
        // Arrange
        MockHttpServletRequest request = requestFrom(2L);
        when(userService.hasPermission(2L, "stock.adjust")).thenReturn(true);
        StockDTO updated = new StockDTO();
        when(stockService.adjustStock(1L, "in", 10, "proveedor")).thenReturn(updated);

        // Act
        StockDTO result = stockController.adjustStock(1L, "in", 10, "proveedor", request);

        // Assert
        assertEquals(updated, result);
    }

    @Test
    void movementsWithoutProductViewShouldBeForbidden() {
        // Arrange
        MockHttpServletRequest request = requestFrom(2L);
        when(userService.hasPermission(2L, "product.view")).thenReturn(false);

        // Act
        assertThrows(ForbiddenException.class, () -> stockController.getMovements(1L, request));

        // Assert
        verify(stockService, never()).listMovements(anyLong());
    }

    @Test
    void employeeShouldNotDecreaseStockByHand() {
        // Arrange
        MockHttpServletRequest request = requestFrom(2L);
        when(userService.hasPermission(2L, "stock.adjust")).thenReturn(true);
        when(userService.isOwner(2L)).thenReturn(false);

        // Act
        ForbiddenException ex = assertThrows(ForbiddenException.class,
                () -> stockController.adjustStock(1L, "out", 2, "venta", request));

        // Assert
        assertEquals("Solo el Dueño puede registrar salidas de stock. Las ventas se registran en Facturación.", ex.getMessage());
        verify(stockService, never()).adjustStock(anyLong(), anyString(), anyInt(), anyString());
    }

    @Test
    void ownerShouldBeAbleToDecreaseStock() {
        // Arrange
        MockHttpServletRequest request = requestFrom(1L);
        when(userService.hasPermission(1L, "stock.adjust")).thenReturn(true);
        when(userService.isOwner(1L)).thenReturn(true);
        StockDTO updated = new StockDTO();
        when(stockService.adjustStock(1L, "out", 2, "rotura")).thenReturn(updated);

        // Act
        StockDTO result = stockController.adjustStock(1L, "out", 2, "rotura", request);

        // Assert
        assertEquals(updated, result);
    }

    @Test
    void employeeShouldNotBypassTheRuleWithAnotherCase() {
        // Arrange
        MockHttpServletRequest request = requestFrom(2L);
        when(userService.hasPermission(2L, "stock.adjust")).thenReturn(true);
        when(userService.isOwner(2L)).thenReturn(false);

        // Act
        assertThrows(ForbiddenException.class, () -> stockController.adjustStock(1L, "IN", 5, "proveedor", request));

        // Assert
        verify(stockService, never()).adjustStock(anyLong(), anyString(), anyInt(), anyString());
    }

    @Test
    void ownerShouldBeAbleToChangeTheMinimum() {
        // Arrange
        MockHttpServletRequest request = requestFrom(1L);
        when(userService.isOwner(1L)).thenReturn(true);
        StockDTO updated = new StockDTO();
        when(stockService.setMinimumQuantity(1L, 3)).thenReturn(updated);

        // Act
        StockDTO result = stockController.setMinimumQuantity(1L, 3, request);

        // Assert
        assertEquals(updated, result);
    }

    private MockHttpServletRequest requestFrom(Long userId) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute("userId", userId);
        return request;
    }

}
