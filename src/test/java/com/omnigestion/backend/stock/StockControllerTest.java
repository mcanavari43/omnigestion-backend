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
        MockHttpServletRequest request = requestFrom(2L);
        when(userService.hasPermission(2L, "product.view")).thenReturn(false);

        assertThrows(ForbiddenException.class, () -> stockController.getAllStock(request));
        verify(stockService, never()).listStock();
    }

    @Test
    void listStockWithProductViewShouldSucceed() {
        MockHttpServletRequest request = requestFrom(2L);
        when(userService.hasPermission(2L, "product.view")).thenReturn(true);
        when(stockService.listStock()).thenReturn(List.of());

        assertEquals(List.of(), stockController.getAllStock(request));
    }

    @Test
    void adjustStockWithoutStockAdjustShouldBeForbidden() {
        MockHttpServletRequest request = requestFrom(2L);
        when(userService.hasPermission(2L, "stock.adjust")).thenReturn(false);

        assertThrows(ForbiddenException.class,
                () -> stockController.adjustStock(1L, "IN", 5, "reason", request));
        verify(stockService, never()).adjustStock(anyLong(), anyString(), anyInt(), anyString());
    }

    @Test
    void setMinimumWithoutStockAdjustShouldBeForbidden() {
        MockHttpServletRequest request = requestFrom(2L);
        when(userService.hasPermission(2L, "stock.adjust")).thenReturn(false);

        assertThrows(ForbiddenException.class, () -> stockController.setMinimumQuantity(1L, 3, request));
        verify(stockService, never()).setMinimumQuantity(anyLong(), anyInt());
    }

    private MockHttpServletRequest requestFrom(Long userId) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute("userId", userId);
        return request;
    }

}
