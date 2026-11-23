package com.omnigestion.backend.expense;

import com.omnigestion.backend.ForbiddenException;
import com.omnigestion.backend.user.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExpenseControllerTest {

    @Mock
    private ExpenseService expenseService;

    @Mock
    private UserService userService;

    @InjectMocks
    private ExpenseController expenseController;

    @Test
    void deleteExpenseByNonOwnerShouldBeForbidden() {
        // Arrange
        MockHttpServletRequest request = new MockHttpServletRequest("DELETE", "/api/expenses/1");
        request.setAttribute("userId", 5L);
        when(userService.isOwner(5L)).thenReturn(false);

        // Act
        assertThrows(ForbiddenException.class, () -> expenseController.deleteExpense(1L, "Carga duplicada", request));

        // Assert
        verify(expenseService, never()).deleteExpense(anyLong(), anyString());
    }

    @Test
    void deleteExpenseByOwnerShouldDelegateToService() {
        // Arrange
        MockHttpServletRequest request = new MockHttpServletRequest("DELETE", "/api/expenses/1");
        request.setAttribute("userId", 1L);
        when(userService.isOwner(1L)).thenReturn(true);

        // Act
        expenseController.deleteExpense(1L, "Carga duplicada", request);

        // Assert
        verify(expenseService).deleteExpense(1L, "Carga duplicada");
    }

    @Test
    void summaryWithoutExpenseViewShouldBeForbidden() {
        // Arrange
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/expenses/summary");
        request.setAttribute("userId", 5L);
        when(userService.hasPermission(5L, "expense.view")).thenReturn(false);

        // Act
        assertThrows(ForbiddenException.class, () -> expenseController.getSummary(null, null, request));

        // Assert
        verify(expenseService, never()).getTotalsByCategory(any(), any());
    }

    @Test
    void summaryWithExpenseViewShouldReturnTotals() {
        // Arrange
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/expenses/summary");
        request.setAttribute("userId", 1L);
        when(userService.hasPermission(1L, "expense.view")).thenReturn(true);
        when(expenseService.getTotalsByCategory("2026-09-01", "2026-09-30")).thenReturn(Map.of("nafta", 8000.0));

        // Act
        Map<String, Double> result = expenseController.getSummary("2026-09-01", "2026-09-30", request);

        // Assert
        assertEquals(Map.of("nafta", 8000.0), result);
    }

}
